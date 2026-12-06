# PetCare — Ứng Dụng Chăm Sóc & Quản Lý Thú Cưng (NT118)

- **Môn học:** Phát triển ứng dụng trên thiết bị di động (NT118)
- **Nhóm thực hiện:** Nhóm 17 (`Đặng Nguyễn Hoàng Thạch` • `Huỳnh Quang Minh Quân` • `Lê Anh Tuấn`)
- **Nền tảng:** Android Native (Java 17, MVVM, Material 3) & Back-end Node.js 22 / Express 5 / PostgreSQL 16 (Docker Compose)

----

## 1. Giới thiệu & Kiến trúc Hệ thống

**PetCare** là hệ thống di động kết nối 3 vai trò (**Chủ nuôi thú cưng**, **Đối tác phòng khám thú y** và **Quản trị viên**) với back-end REST API và WebSocket tự phát triển:

```text
┌────────────────────── Android App (Java 17, MVVM) ──────────────────────┐
│  Activity / Fragment (ViewBinding, Material 3)                          │
│     └── ViewModel + LiveData ──► Repository ──► Retrofit 2 + OkHttp JWT │
└────────────────────────────────────┬────────────────────────────────────┘
                                     │ HTTPS REST + Socket.IO
┌────────────────────────────────────▼────────────────────────────────────┐
│  Back-end Node.js 22 + Express 5 (Docker Compose)                       │
│   • Auth (JWT + bcryptjs, RBAC) • Validation (zod) • Upload (multer)    │
│   • Smart Booking Engine (intervals, slotGenerator, stateMachine)       │
│   • Socket.IO Chat Realtime • Cron Job tự hủy lịch quá hạn (node-cron)  │
├─────────────────────────────────────────────────────────────────────────┤
│  PostgreSQL 16 (btree_gist, tstzrange, EXCLUDE USING gist)              │
└─────────────────────────────────────────────────────────────────────────┘
```

### Các vai trò & Tính năng chính
Phần dưới mô tả phạm vi của cả hệ thống (API đã có đủ). Những gì đã có màn hình trên ứng dụng Android xem ở bảng "Tình trạng hiện thực" ngay bên dưới.

- **Chủ nuôi (`user`):** Đăng ký/đăng nhập (JWT), quản lý hồ sơ thú cưng, theo dõi cân nặng & lịch tiêm phòng, tìm kiếm phòng khám gần nhất theo khoảng cách (Haversine), đặt lịch khám theo khung giờ trống, hủy/theo dõi trạng thái lịch hẹn, chẩn đoán sơ bộ triệu chứng ngay trên máy (offline).
- **Đối tác phòng khám (`clinic`):** Quản lý hồ sơ phòng khám, bác sĩ, dịch vụ, ca làm việc hằng tuần, tiếp nhận và chuyển trạng thái lịch hẹn (`PENDING` → `CONFIRMED` / `REJECTED` → `COMPLETED`).
- **Quản trị viên (`admin`):** Kiểm duyệt phòng khám đối tác, khóa/mở khóa tài khoản và theo dõi thống kê toàn hệ thống.

### Tình trạng hiện thực trên ứng dụng Android (cập nhật 06/12/2026)

| Nhóm chức năng | Back-end API | Màn hình Android |
|---|---|---|
| Đăng ký, đăng nhập, đăng xuất | Có | Có |
| Quên / đổi mật khẩu (OTP) | Có | Chưa có |
| Trang chủ "Hôm nay" | Có | Có |
| Hồ sơ thú cưng (thêm, sửa, xóa) | Có | Có |
| Ghi cân nặng, sổ tiêm phòng, nhật ký sức khỏe | Có | Chưa có (trang chủ chỉ hiển thị mũi tiêm sắp đến hạn) |
| Tìm phòng khám gần nhất, xem chi tiết | Có | Có |
| Đặt lịch khám, xem và hủy lịch hẹn | Có | Có |
| Phòng khám xác nhận / từ chối / hoàn thành lịch hẹn | Có | Có |
| Phòng khám quản lý bác sĩ, dịch vụ, ca làm việc | Có | Chưa có |
| Chẩn đoán sơ bộ triệu chứng (Naive Bayes) | Không cần (chạy trên máy) | Có |
| Đánh giá phòng khám, chi tiêu, chat, thống kê | Có | Chưa có |
| Quản trị viên duyệt phòng khám, khóa tài khoản | Có | Chưa có |
| Nhắc lịch bằng thông báo | Không cần (chạy trên máy) | Chưa có |

### Điểm nhấn kỹ thuật — Smart Booking Engine
- **Sinh khung giờ trống:** Quy đổi ca làm việc và lịch bận về các khoảng nửa mở `[start, end)`, gộp khoảng chồng lấn (`mergeIntervals`, `O(n log n)`) và trừ khoảng (`subtractIntervals`, hai con trỏ `O(n + m)`) để sinh slot chính xác theo thời lượng dịch vụ (`SLOT_STEP_MIN=15`).
- **Chống trùng lịch đồng thời ở tầng CSDL:** Bảng `appointments` sử dụng kiểu `tstzrange` và ràng buộc `EXCLUDE USING gist` trên `(doctor_id, during)` — khi có nhiều request đặt cùng 1 slot cùng lúc, PostgreSQL trả mã lỗi `23P01` và API phản hồi `409 Conflict`, đảm bảo tuyệt đối không trùng lịch.

### Điểm nhấn kỹ thuật — Chẩn đoán sơ bộ bằng Naive Bayes
- **Thuật toán tự cài đặt, chạy offline trên Android:** Bernoulli Naive Bayes (`diagnosis/NaiveBayesClassifier.java`), không dùng thư viện học máy hay API bên ngoài. Tính điểm bằng tổng log-xác suất, làm mịn Laplace và chuẩn hóa bằng log-sum-exp để ra phần trăm.
- **Dữ liệu:** `assets/symptom_dataset.json` gồm 16 bệnh thường gặp ở chó/mèo và 34 triệu chứng, lọc bệnh theo loài. Số liệu tần suất hiện là số ước lượng để minh họa thuật toán, chưa đối chiếu với tài liệu thú y.
- **Đầu ra:** 3 bệnh có xác suất cao nhất, mức khẩn cấp (theo dõi tại nhà / nên đi khám / cấp cứu; có triệu chứng "cờ đỏ" thì luôn là cấp cứu) và nút đặt lịch khám. Kết quả chỉ mang tính tham khảo, không thay thế bác sĩ thú y.

---

## 2. Công nghệ Sử dụng

| Thành phần | Công nghệ / Thư viện | Phiên bản / Ghi chú |
|---|---|---|
| **Android App** | **Java 17**, Gradle Kotlin DSL | `compileSdk 36`, `minSdk 26`, `targetSdk 35` |
| **Giao diện & Kiến trúc** | **MVVM**, ViewBinding, Material 3 | `appcompat:1.7.0`, `material:1.12.0`, `constraintlayout:2.2.0`, `recyclerview:1.3.2`, `swiperefreshlayout:1.1.0`, `lifecycle-viewmodel/livedata:2.8.7` |
| **Mạng & Ảnh (Android)** | **Retrofit 2**, OkHttp, **Glide** | `retrofit:2.11.0`, `converter-gson:2.11.0`, `logging-interceptor:4.12.0`, `glide:4.16.0` |
| **Back-end API** | **Node.js 22**, **Express 5** | `express: ^5.1.0`, `pg: ^8.13.1`, `jsonwebtoken: ^9.0.2`, `bcryptjs: ^2.4.3`, `zod: ^3.24.1`, `multer: ^2.0.0`, `socket.io: ^4.8.1`, `node-cron: ^3.0.3` |
| **Cơ sở dữ liệu** | **PostgreSQL 16** | `postgres:16-alpine`, `btree_gist`, `tstzrange`, `EXCLUDE USING gist` |
| **Kiểm thử** | `node:test`, JUnit 4 | `backend/test/*.test.js` (`intervals`, `slotGenerator`, `stateMachine`, `concurrency`), `UtilsTest.java`, `NaiveBayesClassifierTest.java` |
| **Triển khai** | **Docker & Docker Compose** | `backend/Dockerfile`, `backend/docker-compose.yml` |

---

## 3. Cấu trúc Thư mục Dự án

```text
Petcare_Management/
├── android/                  # Ứng dụng Android Native (Java 17, MVVM)
│   ├── app/src/main/java/com/nt118/petcare/
│   │   ├── data/             # model/, local/ (SessionManager), remote/ (Retrofit), repository/
│   │   ├── diagnosis/        # Chẩn đoán sơ bộ: NaiveBayesClassifier, SymptomDataset, DiagnosisResult
│   │   ├── ui/               # auth/, main/, home/, pet/, clinic/, booking/, appointment/, diagnosis/, partner/, account/
│   │   └── util/             # DateUtils, Format, Haversine
│   └── app/src/test/         # Unit test JUnit 4 (UtilsTest.java, NaiveBayesClassifierTest.java)
├── backend/                  # Back-end REST API & Socket.IO
│   ├── db/schema.sql         # Lược đồ PostgreSQL 16 (tstzrange, EXCLUDE constraint)
│   ├── src/
│   │   ├── booking/          # Smart Booking Engine (intervals, slotGenerator, stateMachine, bookingService)
│   │   ├── middleware/       # auth (JWT/RBAC), validate (zod), error
│   │   ├── routes/           # auth, users, pets, clinics, partner, appointments, chat, stats, admin, upload, expenses, home
│   │   ├── socket/           # Socket.IO realtime
│   │   ├── jobs/             # Cron job tự hủy lịch quá hạn
│   │   └── scripts/seed.js   # Script tạo dữ liệu demo
│   ├── test/                 # Bộ test unit & concurrency (node --test)
│   ├── Dockerfile
│   └── docker-compose.yml
├── docs/                     # Báo cáo giữa kỳ, 16 ảnh chụp màn hình demo & slide (HTML/PPTX)
├── scripts/                  # Script hỗ trợ chạy demo (start-demo.ps1, adbui.sh)
├── out_source/               # Lưu trữ mã nguồn Flutter + Firebase phiên bản trước
├── PLAN.md                   # Kế hoạch thiết kế & lộ trình thực hiện
├── roadmap_NT118.pdf         # Lộ trình môn học NT118
└── Timeline_Ung_dung_cham_soc_va_quan_ly_thu_cung (3).xlsx
```

---

## 4. Các nhóm REST API chính (`backend/src/app.js`)

| Tiền tố Endpoint | Mô tả |
|---|---|
| `GET /api/health` | Kiểm tra trạng thái API và kết nối PostgreSQL |
| `/api/auth`, `/api/users` | Đăng ký, đăng nhập JWT, quên/đổi mật khẩu, hồ sơ cá nhân |
| `/api/pets` | Quản lý thú cưng, cân nặng, tiêm phòng, nhật ký sức khỏe |
| `/api/clinics`, `/api/partner` | Tìm phòng khám gần nhất, lấy khung giờ trống, quản lý dịch vụ/bác sĩ/ca làm |
| `/api/appointments` | Đặt lịch khám (Transaction + `409 Conflict`), hủy lịch, chuyển trạng thái |
| `/api/home`, `/api/expenses` | Tổng hợp màn hình Trang chủ và quản lý chi tiêu |
| `/api/chat`, `/api/upload` | Lịch sử trò chuyện (kết hợp Socket.IO) và tải ảnh (`multer`) |
| `/api/stats`, `/api/admin` | Thống kê doanh thu và quản trị kiểm duyệt phòng khám/người dùng |

---

## 5. Hướng dẫn Cài đặt & Chạy Ứng dụng

### 5.1. Chạy Back-end với Docker Compose (Khuyên dùng)
```bash
cd backend
docker compose up -d --build
```
- API chạy tại `http://localhost:3000` (kiểm tra: `GET http://localhost:3000/api/health`).
- PostgreSQL 16 tự động chạy `backend/db/schema.sql` ở lần khởi tạo đầu tiên.
- Nạp dữ liệu mẫu demo (lưu ý lệnh này sẽ `TRUNCATE` dữ liệu cũ trước khi seed):
  ```bash
  docker compose exec api npm run db:seed
  ```

### 5.2. Chạy Back-end Local & Kiểm thử
Yêu cầu **Node.js >= 20** và PostgreSQL 16 đang chạy:
```bash
cd backend
cp .env.example .env    # Cập nhật DATABASE_URL và JWT_SECRET nếu cần
npm install
npm run db:seed
npm run dev             # Hoặc: npm start
```
Chạy bộ kiểm thử tự động Back-end (`node --test`):
```bash
cd backend
npm test
```

### 5.3. Chạy Ứng dụng Android (Android Studio)
1. Mở thư mục `android/` bằng **Android Studio** (JDK 17, Android SDK 36). Dự án dùng Android Gradle Plugin 9.4.0 và Gradle 9.9.1.
2. Kiểm tra địa chỉ máy chủ API trong `android/app/build.gradle.kts`:
   ```kotlin
   buildConfigField("String", "API_BASE_URL", "\"http://192.168.200.131:3000/api/\"")
   ```
   - Nếu chạy **Android Emulator** kết nối tới Back-end trên chính máy Windows: đổi thành `http://10.0.2.2:3000/api/`.
   - Nếu chạy trên **VM / thiết bị thật**: đổi thành IP LAN/VM hoặc IP máy chủ tương ứng.
3. Nhấn **Sync Project with Gradle Files** và chọn **Run** (`Shift + F10`).

---

## 6. Tài khoản Demo (sau khi chạy `npm run db:seed`)

Tất cả tài khoản mẫu dùng chung mật khẩu **`123456`**:

| Vai trò | Email | Mô tả |
|---|---|---|
| **Quản trị viên (`admin`)** | `admin@petcare.vn` | Kiểm duyệt phòng khám và quản lý người dùng |
| **Chủ nuôi (`user`)** | `user@petcare.vn`, `user2@petcare.vn` | Có sẵn thú cưng mẫu (*Milu*, *Mướp*, *Lucky*) và lịch sử cân nặng |
| **Phòng khám (`clinic`)** | `clinic1@petcare.vn` … `clinic10@petcare.vn` | 10 phòng khám thú y mẫu kèm dịch vụ, bác sĩ và ca làm việc |
