# BÁO CÁO GIỮA KỲ – NT118
## Ứng dụng chăm sóc và quản lý thú cưng (PetCare)

> Tài liệu dùng để thuyết trình giữa kỳ. Phần nào ghi **[NÓI]** là gợi ý câu nói khi trình bày.
> Ngày báo cáo: 16/11/2026 · Hạn nộp cuối kỳ: 01/12/2026

---

## 0. Kịch bản thuyết trình (khoảng 10 phút)

| Thời lượng | Nội dung | Mục |
|---|---|---|
| 1 phút | Vấn đề & mục tiêu của app | §1 |
| 2 phút | Kiến trúc & công nghệ | §2 |
| 3 phút | **Tính năng khó ★1 – Smart Booking Engine** (thuật toán tự code) | §3 |
| 1 phút | Cơ sở dữ liệu & API | §4 |
| 2 phút | Demo / ảnh màn hình đã làm | §5, §6 |
| 1 phút | Tiến độ & kế hoạch nửa sau (★2 Naive Bayes) | §7 |

---

## 1. Tổng quan

### 1.1 Lý do chọn đề tài
- Người nuôi thú cưng thường **quên lịch tiêm phòng / tẩy giun**, ghi chép sức khỏe rời rạc (giấy, ảnh chụp).
- Đặt lịch khám thú y chủ yếu **qua điện thoại / Zalo**, phòng khám dễ bị **trùng lịch** khi đông khách.
- Chưa có ứng dụng tiếng Việt gom các việc này vào một chỗ.

### 1.2 Mục tiêu
Một ứng dụng Android có 3 vai trò:

| Vai trò | Làm được gì |
|---|---|
| **Người nuôi (user)** | Quản lý hồ sơ thú cưng, cân nặng, tiêm phòng; tìm phòng khám gần nhất; đặt lịch theo khung giờ trống; xem/hủy lịch; đánh giá; (sau) chẩn đoán sơ bộ triệu chứng, chi tiêu, khẩu phần ăn, xuất sổ sức khỏe PDF/QR |
| **Phòng khám (clinic)** | Nhận lịch hẹn, xác nhận / từ chối / hoàn thành; quản lý bác sĩ, ca làm, ngày nghỉ, dịch vụ; thống kê doanh thu |
| **Quản trị (admin)** | Duyệt phòng khám, khóa tài khoản, thống kê toàn hệ thống |

### 1.3 Điểm nhấn kỹ thuật (để đạt điểm cao)
Hai tính năng **tự cài đặt thuật toán**, không gọi API bên ngoài:

- **★1 Smart Booking Engine** (đã xong ở back-end): tính khung giờ trống bằng thuật toán **gộp/trừ khoảng thời gian**, tự chọn bác sĩ ít việc nhất, **chống đặt trùng tuyệt đối** kể cả khi nhiều người bấm cùng lúc, máy trạng thái lịch hẹn.
- **★2 Chẩn đoán sơ bộ bằng Naive Bayes** (nửa sau): tự cài **Bernoulli Naive Bayes** chạy ngay trên điện thoại (offline), làm mịn Laplace, log-sum-exp, trả top-3 bệnh + mức độ khẩn cấp.

---

## 2. Kiến trúc & công nghệ

### 2.1 Sơ đồ tổng thể

```
┌──────────────── Điện thoại Android (Java) ────────────────┐
│  View (Activity/Fragment + ViewBinding)                   │
│        │ observe LiveData                                  │
│  ViewModel ──► Repository ──► Retrofit + OkHttp (JWT)      │
│                         └──► SessionManager (SharedPrefs)  │
└──────────────────────────┬────────────────────────────────┘
                           │ HTTP/JSON  (REST)  + Socket.IO (chat, realtime)
┌──────────────────────────▼───── VM Kali · Docker Compose ─┐
│  Node.js 22 + Express 5                                   │
│   routes → middleware (auth JWT, zod validate, error)     │
│   booking/ (★1: intervals, slotGenerator, stateMachine,   │
│             bookingService)   jobs/ (node-cron)           │
│        │ SQL thuần (thư viện pg)                           │
│  PostgreSQL 16  (btree_gist, tstzrange, EXCLUDE)          │
└───────────────────────────────────────────────────────────┘
```

### 2.2 Bảng công nghệ và lý do chọn

| Tầng | Công nghệ | Vì sao |
|---|---|---|
| App | Java 17, minSdk 26, targetSdk 35 | Môn yêu cầu Java; minSdk 26 để dùng `java.time` xử lý ngày giờ chuẩn |
| Kiến trúc app | **MVVM**: ViewModel + LiveData + Repository | Tách giao diện khỏi logic, xoay màn hình không mất dữ liệu, dễ test |
| Giao diện | Material 3, ViewBinding, RecyclerView, SwipeRefresh | Không dùng `findViewById`, an toàn kiểu |
| Mạng | Retrofit 2 + Gson + OkHttp Interceptor | Interceptor tự gắn `Authorization: Bearer <JWT>` cho mọi request |
| Server | Node.js + Express 5 | Nhẹ, viết nhanh, Express 5 tự bắt lỗi async |
| CSDL | PostgreSQL 16 | Có kiểu **khoảng thời gian `tstzrange`** và ràng buộc **EXCLUDE** → chống trùng lịch ngay ở tầng CSDL |
| Bảo mật | JWT, bcrypt, zod, kiểm tra quyền theo vai trò, kiểm tra magic bytes khi upload ảnh | |
| Triển khai | Docker Compose trong VM Kali | Chạy 1 lệnh là lên cả DB + API, giống môi trường thật |

### 2.3 Luồng một request (ví dụ đặt lịch)
1. `BookingActivity` → `BookingViewModel.submit()`
2. Repository gọi `ApiService.createAppointment(body, idempotencyKey)` (Retrofit)
3. OkHttp interceptor thêm JWT → `POST /api/appointments`
4. Server: `requireAuth` → `validate(zod)` → `bookingService.createAppointment()` trong **transaction**
5. Trả `201` (thành công) hoặc `409` (khung giờ vừa bị người khác lấy) → app hiện thông báo và **tự tải lại slot**.

---

## 3. ★1 – Smart Booking Engine (phần quan trọng nhất)

**[NÓI]** “Bài toán: phòng khám có nhiều bác sĩ, mỗi bác sĩ có ca làm khác nhau, có ngày nghỉ, đã có lịch hẹn; dịch vụ có thời lượng khác nhau (khám 30’, phẫu thuật 90’). Cần trả cho người dùng **danh sách giờ còn trống chính xác**, và **không bao giờ để 2 người đặt trùng** một bác sĩ.”

### 3.1 Mô hình: khoảng nửa mở `[start, end)`
Mọi thứ được quy về khoảng thời gian (mili-giây UTC). Nửa mở nghĩa là `[8:00, 8:30)` và `[8:30, 9:00)` **không** chồng nhau → hai lịch nối tiếp hợp lệ.

### 3.2 Thuật toán (file `backend/src/booking/`)

| Bước | Thao tác | Thuật toán | Độ phức tạp |
|---|---|---|---|
| 1 | Ca làm của thứ trong tuần → khoảng tuyệt đối theo múi giờ phòng khám (UTC+7) | `workingIntervalsForDay` | O(k) |
| 2 | Busy = lịch đã đặt (PENDING/CONFIRMED) ∪ ngày nghỉ → **gộp khoảng** | `mergeIntervals`: sắp xếp theo start, quét 1 lượt | O(n log n) |
| 3 | Free = Ca làm \ Busy → **trừ khoảng** | `subtractIntervals`: **hai con trỏ** | O(n + m) |
| 4 | Trong mỗi khoảng Free `[s,e)`: sinh slot t (làm tròn lên bội 15’) sao cho `t + thời lượng ≤ e` | `generateSlots` | O(số slot) |
| 5 | Bỏ slot đã qua hoặc sát giờ hiện tại < 30’; chỉ cho đặt trước tối đa 30 ngày | | |
| 6 | “Bác sĩ bất kỳ”: gộp slot của mọi bác sĩ; khi đặt, thử bác sĩ **ít lịch nhất trong ngày trước** (cân bằng tải) | `getAvailableSlots`, `createAppointment` | |

### 3.3 Ví dụ minh họa (nên vẽ lên slide)

```
Ca làm (Thứ 2):     [08:00────────11:30)        [13:30─────────17:30)
Đã đặt:                 [09:00─09:30)
                             [09:15──10:00)      (chồng nhau → gộp)
Nghỉ:                                          [13:30─14:30)

B2 – gộp Busy :     [09:00──10:00)  [13:30─14:30)
B3 – Free      :     [08:00─09:00) [10:00──11:30) [14:30────17:30)
B4 – dịch vụ 30', bước 15':
     08:00 08:15 08:30 | 10:00 10:15 10:30 10:45 11:00 | 14:30 ... 17:00
     (08:45 bị loại vì 08:45+30' = 09:15 > 09:00)
```

### 3.4 Chống đặt trùng khi nhiều người bấm cùng lúc (race condition)
Chỉ kiểm tra bằng code là **không đủ**: 2 request đến cùng lúc đều thấy slot trống rồi cùng chèn. Giải pháp nhiều lớp:

1. **Ràng buộc ở CSDL** (lớp cuối cùng, không thể vượt qua):
   ```sql
   CONSTRAINT no_double_booking EXCLUDE USING gist
     (doctor_id WITH =, during WITH &&)
     WHERE (status IN ('PENDING','CONFIRMED'))
   ```
   → PostgreSQL từ chối mọi bản ghi có **cùng bác sĩ** và **khoảng thời gian chồng lấn** (`&&`). Lỗi mã `23P01` được đổi thành HTTP **409**.
2. **Transaction + SAVEPOINT**: với “bác sĩ bất kỳ”, thử lần lượt từng bác sĩ; bác sĩ này bị trùng thì `ROLLBACK TO SAVEPOINT` và thử người kế tiếp.
3. **Idempotency-Key** (UUID do app sinh mỗi lần mở màn đặt lịch): mạng chập chờn, app gửi lại → server trả lại lịch cũ, **không tạo 2 lịch**.
4. **Một thú cưng không thể có 2 lịch chồng giờ** (kể cả ở 2 phòng khám khác nhau): khóa dòng thú cưng bằng `SELECT … FOR UPDATE` rồi kiểm tra `during && khoảng mới` → 409. *(Lỗi này được phát hiện khi chạy thử app trên emulator và đã sửa ngay, có thể kể như một ví dụ về kiểm thử.)*

**Kết quả kiểm thử thật** (`test/concurrency.test.js`): bắn **20 request đồng thời** vào cùng 1 slot → **1 thành công (201), 19 bị từ chối (409)**.

### 3.5 Máy trạng thái lịch hẹn (`stateMachine.js`)

```
            clinic xác nhận           clinic hoàn thành (chỉ sau giờ hẹn)
 PENDING ───────────────► CONFIRMED ─────────────────────► COMPLETED
    │  \                      │                              (tự ghi sổ sức khỏe
    │   \ clinic từ chối      │ user hủy (≥ 2 giờ trước)      + khoản chi tiêu)
    │    ▼                    ▼
    │  REJECTED           CANCELLED
    └── quá giờ chưa xác nhận → cron 5 phút tự hủy
```
Mọi chuyển trạng thái đi qua `assertTransition(from, to, {role, startAt, now})` → sai vai trò trả **403**, sai trình tự/sai thời điểm trả **409**. Server còn trả `allowed_actions` để app chỉ hiện đúng nút được phép bấm.

### 3.6 Kiểm thử ★1
- **25 unit test** (Node test runner) cho `intervals`, `slotGenerator`, `stateMachine` – tất cả **PASS**.
- Test tích hợp đồng thời (20 request) – PASS như trên.

---

## 4. Thiết kế dữ liệu & API

### 4.1 Các bảng chính (PostgreSQL)
`users` (role: user/clinic/admin) · `pets` · `pet_weights` · `vaccinations` · `clinics` (tọa độ, múi giờ, trạng thái duyệt, điểm đánh giá) · `doctors` · `doctor_schedules` (thứ, giờ bắt đầu/kết thúc) · `doctor_time_off` (tstzrange) · `services` (giá, thời lượng) · `appointments` (during tstzrange, status, idempotency_key) · `health_logs` · `reviews` · `expenses` · `conversations` · `messages` · `password_resets`.

Quan hệ chính: user 1–n pets; clinic 1–n doctors, services; doctor 1–n schedules, time_off, appointments; appointment 1–1 review, 1–1 expense.

### 4.2 Nhóm API (đã xong ở back-end)

| Nhóm | Ví dụ endpoint |
|---|---|
| Xác thực | `POST /auth/register`, `/auth/login`, `/auth/forgot-password` (OTP 6 số, hết hạn 10’), `/auth/reset-password`, `GET /auth/me` |
| Thú cưng | `GET/POST/PUT/DELETE /pets`, `/pets/:id/weights`, `/pets/:id/vaccinations` (tự gợi ý ngày tiêm kế tiếp), `/pets/:id/health-logs` |
| Phòng khám | `GET /clinics?lat&lng&radiusKm&q` (**Haversine** + bounding box), `GET /clinics/:id`, `GET /clinics/:id/slots?date&serviceId&doctorId` (★1), `/clinics/:id/reviews` |
| Lịch hẹn | `POST /appointments` (header `Idempotency-Key`), `GET /appointments/mine?scope=upcoming|past`, `GET /appointments/clinic?date&status`, `PATCH /appointments/:id/status` |
| Đối tác | `/partner/clinic`, `/partner/doctors`, lịch làm, ngày nghỉ, dịch vụ |
| Khác | `/home` (tóm tắt “Hôm nay”), `/expenses` + `/expenses/summary`, `/stats/...`, `/admin/...`, `/upload`, `/chat` + Socket.IO |

### 4.3 Thuật toán phụ
- **Haversine** tính khoảng cách 2 tọa độ trên mặt cầu; lọc trước bằng **bounding box** (vĩ độ/kinh độ ± Δ) để không phải tính cho mọi phòng khám.
- **Điểm đánh giá trung bình cập nhật tăng dần**: `avg_mới = (avg·n + điểm) / (n+1)` – không cần quét lại toàn bộ review.
- **Gợi ý ngày tiêm kế tiếp** theo loại vắc-xin (dại 365 ngày, 5/7 bệnh 28 ngày, tẩy giun 90 ngày, ...).

---

## 5. Ứng dụng Android – những gì đã code

### 5.1 Cấu trúc thư mục (`android/app/src/main/java/com/nt118/petcare/`)

```
PetCareApp.java          khởi tạo SessionManager, ApiClient
data/
  model/                 User, Pet, Clinic, Slot, Appointment, HomeSummary, AuthModels
  local/SessionManager   lưu token + thông tin user (SharedPreferences)
  remote/ApiService      khai báo toàn bộ endpoint (Retrofit)
  remote/ApiClient       OkHttp + interceptor gắn JWT
  repository/            Resource<T> (LOADING/SUCCESS/ERROR), ApiCaller, AuthRepository
ui/
  auth/                  Splash, Login, Register (+ AuthViewModel kiểm tra dữ liệu nhập)
  main/MainActivity      Bottom navigation 5 tab
  home/                  Trang chủ “Hôm nay”: thú cưng, lịch sắp tới, vắc-xin sắp đến hạn, chi tiêu tháng
  pet/                   Danh sách + thêm/sửa/xóa thú cưng (chip loài, giới tính, DatePicker)
  clinic/                Danh sách phòng khám gần nhất (xin quyền vị trí), chi tiết, gọi điện, chỉ đường
  booking/               ★ Màn đặt lịch: chọn thú cưng → dịch vụ → bác sĩ (hoặc “bất kỳ”) → ngày → slot
  appointment/           Lịch hẹn Sắp tới / Lịch sử, nút thao tác theo allowed_actions
  account/               Thông tin tài khoản, đăng xuất
  partner/ClinicMain     Màn hình phòng khám: lịch theo ngày, lọc “Chờ xác nhận”, xác nhận/từ chối/hoàn thành
util/                    DateUtils (giờ VN), Format (tiền, trạng thái, màu), Haversine
```

### 5.2 Kỹ thuật Android thể hiện được (đáp ứng nội dung môn học)
- **Activity, Fragment, Intent tường minh** (chuyển màn, truyền `Pet` Serializable) và **Intent ngầm định** (`ACTION_DIAL` gọi phòng khám, `geo:` mở bản đồ chỉ đường).
- **RecyclerView + Adapter** (thú cưng, phòng khám, lịch hẹn, lưới slot 4 cột).
- **Runtime permission** vị trí (`ActivityResultLauncher`) + `LocationManager`; nếu từ chối quyền hoặc emulator ở xa → dùng tâm TP.HCM.
- **MVVM + LiveData**: màn hình chỉ quan sát `Resource<T>` → tự hiện loading / dữ liệu / lỗi.
- **Xử lý lỗi mạng tập trung** (`ApiCaller.parseError`): đọc thông điệp `{error, details}` từ server, đặc biệt mã 409 → “Khung giờ vừa có người đặt” và tự làm mới slot.
- **Phân quyền theo vai trò** ngay từ Splash: user → `MainActivity`, clinic → `ClinicMainActivity`.

### 5.3 Unit test phía app
`app/src/test/.../UtilsTest.java`: Haversine (Q1→Q3 ≈ 1,41 km, khớp với server), đổi giờ UTC → giờ VN, tính tuổi thú cưng, thứ trong tuần.

---

## 6. Hướng dẫn chạy demo

### 6.1 Tài khoản demo (mật khẩu đều là `123456`)
| Email | Vai trò |
|---|---|
| `user@petcare.vn` | Người nuôi (có sẵn 3 thú cưng Milu, Mướp, Lucky) |
| `clinic1@petcare.vn` … `clinic10@petcare.vn` | 10 phòng khám ở TP.HCM, mỗi nơi 2 bác sĩ, 6 dịch vụ |
| `admin@petcare.vn` | Quản trị |

Ở màn đăng nhập, **chạm vào dòng chữ tài khoản demo** để tự điền.

### 6.2 Khởi động
```powershell
powershell -ExecutionPolicy Bypass -File D:\lab_mobile\scripts\start-demo.ps1
```
Script bật VM Kali (chạy nền), đợi API `http://192.168.200.131:3000/api/health` trả `ok`, rồi mở emulator `PetCare_API35`.
Nếu API chưa lên: `ssh kali@192.168.200.131` → `cd ~/petcare/backend && docker compose up -d`.

### 6.3 Kịch bản demo (theo thứ tự)
1. Đăng nhập `user@petcare.vn` → **Trang chủ “Hôm nay”**.
2. Tab **Thú cưng** → thêm 1 bé mới → sửa → thấy tuổi tự tính.
3. Tab **Phòng khám** → cho phép vị trí → danh sách sắp xếp theo km → mở 1 phòng khám → bấm gọi / chỉ đường.
4. **Đặt lịch**: chọn dịch vụ “Khám tổng quát”, bác sĩ “Bất kỳ”, ngày mai → lưới slot → chọn 08:00 → xác nhận.
5. Quay lại màn đặt lịch, cùng phòng khám, cùng ngày, chọn thú cưng **Mướp**: **slot 08:00 vẫn còn** (vì còn bác sĩ thứ 2). Đặt → hệ thống tự gán bác sĩ còn lại. Mở lại lần 3 với bé vừa thêm ở bước 2 → slot 08:00 **biến mất** (cả 2 bác sĩ đã bận) → chứng minh ★1.
   - Nếu thử đặt **Milu** thêm lần nữa vào giờ trùng (dù ở phòng khám khác) → server báo *“Thú cưng này đã có lịch hẹn khác trùng khung giờ”*.
   - Trước buổi demo nên làm sạch dữ liệu: trong VM chạy `cd ~/petcare/backend && docker compose exec -T api npm run db:seed`.
6. Tab **Lịch hẹn** → thấy trạng thái “Chờ xác nhận” → thử hủy.
7. Đăng xuất → đăng nhập `clinic1@petcare.vn` → lịch theo ngày → **Xác nhận** → bấm **Hoàn thành** trước giờ hẹn → bị chặn (máy trạng thái).
8. (Nếu giảng viên hỏi về đồng thời) chạy test trong VM: `INTEGRATION=1 npm test` → 201: 1, 409: 19.

---

## 7. Tiến độ & kế hoạch nửa sau

### 7.1 Đã hoàn thành (đến 15/11)
| Hạng mục | Trạng thái |
|---|---|
| Kế hoạch, phân tích, thiết kế CSDL (`PLAN.md`, `schema.sql`) | ✅ |
| Back-end đầy đủ API cho cả 3 vai trò, Socket.IO, cron, seed dữ liệu | ✅ |
| **★1 Smart Booking Engine** + 25 unit test + test đồng thời | ✅ |
| Docker Compose trên VM Kali, smoke test toàn bộ luồng chính | ✅ |
| App Android: kiến trúc MVVM, đăng nhập/đăng ký, trang chủ, thú cưng, phòng khám, **đặt lịch**, lịch hẹn, màn phòng khám | ✅ build thành công, đã chạy thử trên emulator Android 15 với server thật (ảnh ở `docs/screenshots`) |

### 7.2 Kế hoạch tiếp theo
| Ngày | Việc |
|---|---|
| 17–21/11 | Hoàn thiện màn thú cưng (cân nặng + biểu đồ, tiêm phòng), **nhắc lịch** (AlarmManager + Notification) |
| 22–23/11 | Google Maps cho phòng khám, đánh giá sau khám — **Mốc 1** |
| 24–25/11 | **★2 Naive Bayes chẩn đoán sơ bộ** (tự cài trên Android), sổ sức khỏe |
| 26/11 | Chat realtime, thống kê phòng khám (biểu đồ), admin, **chi tiêu**, **khẩu phần ăn (RER/MER)** |
| 27/11 | **Xuất sổ sức khỏe PDF + mã QR** — **Mốc 2** (đóng băng tính năng) |
| 28–29/11 | Kiểm thử (unit, giao diện, kịch bản), sửa lỗi |
| 30/11 | Viết báo cáo, slide |
| 01/12 | Nộp |

### 7.3 Xem trước ★2 – Bernoulli Naive Bayes
- Đầu vào: vector nhị phân các triệu chứng (bỏ ăn, nôn, tiêu chảy, ho, sốt, ngứa, ...) + loài.
- Huấn luyện: đếm tần suất từ bộ dữ liệu tự xây dựng (bệnh × triệu chứng), **làm mịn Laplace** `P(x=1|c) = (đếm+1)/(N_c+2)`.
- Dự đoán: `log P(c) + Σ [x_i·log p_ic + (1−x_i)·log(1−p_ic)]`, chuẩn hóa bằng **log-sum-exp** để tránh tràn số → xác suất từng bệnh.
- Đầu ra: top-3 bệnh + mức khẩn cấp (theo dõi tại nhà / nên đi khám / cấp cứu) → nút “Đặt lịch ngay” nối sang ★1.
- Chạy **offline hoàn toàn**, có unit test so với kết quả tính tay.

### 7.4 Ba tính năng bổ sung đã chốt
- **Khẩu phần ăn**: RER = 70 × (cân nặng kg)^0.75; MER = RER × hệ số (triệt sản, đang lớn, giảm cân...) → gram thức ăn/ngày theo kcal/100g.
- **Chi tiêu**: back-end đã có `/expenses` + tổng hợp theo danh mục/tháng; lịch hẹn hoàn thành tự sinh khoản chi.
- **Sổ sức khỏe PDF/QR**: dùng `PdfDocument` của Android vẽ trang, mã QR chứa link tra cứu.

---

## 8. Câu hỏi giảng viên có thể hỏi & gợi ý trả lời

**H: Tính năng nào nhóm tự code, không phải gọi API?**
Đ: ★1 – toàn bộ thuật toán tính slot (gộp/trừ khoảng, sinh slot, cân bằng tải bác sĩ), máy trạng thái và cơ chế chống trùng. ★2 – Naive Bayes tự cài. Haversine, gợi ý ngày tiêm, trung bình tăng dần cũng tự viết.

**H: Nếu 2 người bấm đặt cùng 1 giờ thì sao?**
Đ: Ràng buộc `EXCLUDE USING gist` trong PostgreSQL đảm bảo chỉ 1 bản ghi được ghi; người còn lại nhận 409 và app tự tải lại slot. Đã test 20 request đồng thời → đúng 1 thành công.

**H: Tại sao không chỉ kiểm tra trong code rồi INSERT?**
Đ: Giữa lúc kiểm tra và lúc INSERT có khoảng hở (race condition). Ràng buộc ở CSDL là nguyên tử, không có khoảng hở.

**H: Tại sao dùng khoảng nửa mở?**
Đ: Để hai lịch nối tiếp (8:00–8:30 và 8:30–9:00) không bị coi là chồng nhau, và phép trừ khoảng không sinh ra khoảng rỗng.

**H: Múi giờ xử lý thế nào?**
Đ: Lưu mọi thời điểm ở UTC (`timestamptz`); ca làm lưu theo giờ địa phương kèm `utc_offset_min = 420` của phòng khám; app hiển thị bằng `java.time` với vùng `Asia/Ho_Chi_Minh`.

**H: Bảo mật?**
Đ: Mật khẩu băm bcrypt; JWT; mọi route kiểm tra vai trò và quyền sở hữu (user chỉ xem thú cưng của mình); dữ liệu vào kiểm tra bằng zod; đăng nhập sai không lộ email có tồn tại hay không; OTP quên mật khẩu được băm và hết hạn 10 phút; upload kiểm tra magic bytes.

**H: Vì sao MVVM?**
Đ: Activity chỉ lo hiển thị; ViewModel giữ trạng thái khi xoay màn hình; Repository gom việc gọi mạng → dễ thay đổi, dễ test.

**H: Độ phức tạp thuật toán?**
Đ: Gộp khoảng O(n log n) do sắp xếp; trừ khoảng O(n+m) hai con trỏ; với số lịch trong 1 ngày của 1 bác sĩ (vài chục) thì phản hồi tức thì.

**H: Chạy trên điện thoại thật được không?**
Đ: Được – đổi card mạng VM sang Bridged hoặc deploy server lên cloud, sửa `API_BASE_URL` trong `build.gradle.kts`.

---

## 9. Danh mục tệp nên mở khi giảng viên muốn xem code
| Muốn chứng minh | Mở tệp |
|---|---|
| Thuật toán khoảng | `backend/src/booking/intervals.js` |
| Sinh slot | `backend/src/booking/slotGenerator.js` |
| Máy trạng thái | `backend/src/booking/stateMachine.js` |
| Đặt lịch + transaction + SAVEPOINT | `backend/src/booking/bookingService.js` |
| Ràng buộc chống trùng | `backend/db/schema.sql` (bảng `appointments`) |
| Unit test | `backend/test/*.test.js` |
| App – màn đặt lịch | `android/.../ui/booking/BookingActivity.java`, `BookingViewModel.java` |
| App – gọi API | `android/.../data/remote/ApiService.java`, `ApiClient.java`, `repository/ApiCaller.java` |
