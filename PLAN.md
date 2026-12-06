# KẾ HOẠCH ĐỒ ÁN NT118 – ỨNG DỤNG CHĂM SÓC & QUẢN LÝ THÚ CƯNG (PetCare)

> Nhóm 17 · Bản Android native bắt đầu 15/11/2026 · Hạn nộp: **cuối tháng 12/2026** · Cập nhật tiến độ lần cuối: 06/12/2026.
> Nguồn yêu cầu: `roadmap_NT118.pdf`, `Timeline_Ung_dung_cham_soc_va_quan_ly_thu_cung (3).xlsx`.

---

## 0. Chiến lược ghi điểm

Đồ án chiếm 50% điểm và được chấm qua vấn đáp Front-end + Back-end. Gọi API có sẵn (Firebase, Google...) không chứng minh được năng lực, nên đồ án được xây quanh **2 tính năng "đinh" tự code 100%**, có thuật toán rõ ràng, có unit test, và giải thích được từng dòng:

| # | Tính năng đinh | Ở đâu | Vì sao "khó" |
|---|---|---|---|
| ★1 | **Smart Booking Engine** – sinh khung giờ trống & đặt lịch khám chống trùng | Back-end (Node.js + PostgreSQL) | Sinh slot từ lịch làm việc hằng tuần, trừ ngày nghỉ và lịch đã đặt (thuật toán giao khoảng); **xử lý đồng thời**: 2 người bấm đặt cùng lúc thì chỉ 1 người thành công (transaction + `EXCLUDE` constraint của PostgreSQL); **máy trạng thái** lịch hẹn; tự hủy lịch quá hạn |
| ★2 | **Chẩn đoán sơ bộ triệu chứng – Naive Bayes tự cài đặt** | Android, chạy offline trên máy | Tự cài thuật toán học máy (không dùng thư viện/AI API): tính xác suất có làm mịn Laplace, dùng log-likelihood; trả về top-3 bệnh có khả năng nhất, mức độ khẩn cấp, gợi ý phòng khám gần nhất để đặt lịch ngay |

Ngoài ra còn các phần tự code nhỏ hơn để bổ trợ:
- **Engine nhắc lịch lặp lại**: daily/weekly/theo lịch tiêm, chạy bằng AlarmManager và BroadcastReceiver, tự đặt lại báo thức sau khi khởi động lại máy.
- **Tìm phòng khám gần nhất**: lọc bằng bounding-box rồi xếp hạng theo Haversine.
- **Chat realtime**: server WebSocket (Socket.IO) tự viết.
- **Xác thực**: JWT + bcrypt tự viết, phân quyền theo vai trò (RBAC).

> Khi vấn đáp: mở `BookingEngine` hoặc `NaiveBayesClassifier`, giải thích thuật toán, chạy unit test, rồi demo 2 điện thoại bấm đặt cùng một slot cùng lúc.

---

## 1. Công nghệ

```
┌──────────────── Android (Java 17, MVVM) ────────────────┐
│ Fragment/XML → ViewModel+LiveData → Repository          │
│   ├─ Retrofit + OkHttp (REST/JSON, JWT interceptor)     │
│   ├─ Socket.IO client (chat realtime)                   │
│   ├─ Room (nhắc lịch, cache)  ├─ NaiveBayes (★2)        │
│   └─ AlarmManager + BroadcastReceiver + Notification    │
└───────────────┬─────────────────────────────────────────┘
                │ HTTPS / WebSocket
┌───────────────▼─────────────────────────────────────────┐
│ Back-end Node.js 22 + Express  (Docker)                 │
│  auth (JWT/bcrypt) · pets · clinics · BookingEngine (★1)│
│  chat (Socket.IO) · upload ảnh (multer) · thống kê      │
│  cron hủy lịch quá hạn                                  │
├─────────────────────────────────────────────────────────┤
│ PostgreSQL 16 (Docker)                                  │
└─────────────────────────────────────────────────────────┘
      Deploy: Docker Compose trên Azure VM (Azure for Students)
      Google Maps SDK: chỉ để vẽ bản đồ; tìm kiếm và xếp hạng tự code
```

| Hạng mục | Chọn | Lý do |
|---|---|---|
| App | **Java 17**, minSdk 26, targetSdk 35, MVVM, ViewBinding, Material 3 | Môn yêu cầu Java; MVVM dễ trình bày |
| Thư viện Android | Retrofit2 + Gson, OkHttp, Room, Glide, Google Maps SDK + Fused Location, MPAndroidChart, socket.io-client-java | Toàn thư viện phổ biến, tài liệu nhiều |
| Back-end | **Node.js 22 + Express**, `pg` (**SQL viết tay**, không ORM), `jsonwebtoken`, `bcryptjs`, `zod`, `multer`, `socket.io`, `node-cron` | Viết SQL tay để chứng minh hiểu CSDL và transaction |
| CSDL | **PostgreSQL 16** | Có `tstzrange` + `EXCLUDE USING gist`, chống trùng lịch ngay ở tầng CSDL (điểm nhấn của ★1) |
| Test | `node:test` (back-end), JUnit 4 (Android), Postman | – |
| Deploy | Docker Compose → **Azure VM** | Đúng phần "Cloud & máy ảo Azure" trong roadmap |
| Công cụ | Git + GitHub, Figma (wireframe), draw.io/PlantUML (sơ đồ) | – |

**Vì sao bỏ Firebase?** Firebase làm sẵn auth, CSDL và chat, nên phần tự code còn rất ít và khó bảo vệ trước giảng viên. Tự viết back-end thì mỗi tính năng đều "của mình". Push notification khi app đã tắt (FCM) để ở mức P2; nhắc lịch thì dùng AlarmManager cục bộ, không cần server.

---

## 2. Đáp ứng roadmap NT118

| Kiến thức | Chỗ dùng |
|---|---|
| Activity / Fragment / Intent | 1 Activity cho mỗi vai trò + Fragment; Intent mở Google Maps chỉ đường, gọi điện, chọn ảnh |
| Service | Foreground/JobIntent không bắt buộc → dùng `Service` giữ kết nối Socket.IO khi đang ở màn chat (hoặc WorkManager đồng bộ) |
| BroadcastReceiver | `ReminderReceiver`, `BootReceiver` |
| ContentProvider | `FileProvider` (chụp ảnh camera), `MediaStore` (chọn ảnh) |
| Permission | Vị trí, camera, POST_NOTIFICATIONS (13+), SCHEDULE_EXACT_ALARM (12+) |
| Layout/Menu/Dialog/ActionBar | ConstraintLayout, RecyclerView, BottomNav, Toolbar menu, DatePicker/TimePicker, BottomSheet |
| Multithreading | `ExecutorService` cho Room + Naive Bayes; callback bất đồng bộ Retrofit |
| Networking JSON | Toàn bộ REST API tự viết |
| Notification & Alarm | Engine nhắc lịch |
| Back-end + Cloud | Node.js + PostgreSQL trên Azure VM |

---

## 3. Phạm vi chức năng

| Module | Chức năng | Vai trò | Ưu tiên |
|---|---|---|---|
| Tài khoản | Đăng ký, đăng nhập, đăng xuất, đổi/quên mật khẩu (mã OTP in ra log/email), hồ sơ cá nhân | Tất cả | P0 |
| Thú cưng | CRUD hồ sơ + ảnh; cân nặng + biểu đồ | User | P0 / P1 (biểu đồ) |
| Tiêm phòng | Sổ tiêm, tự tính ngày tiêm nhắc lại | User | P0 |
| Nhắc lịch | Ăn/tắm/đi dạo/tiêm/khám, lặp daily/weekly (AlarmManager) | User | P0 |
| Phòng khám | Bản đồ + danh sách gần nhất, chi tiết, dịch vụ, bác sĩ | User | P0 |
| **★1 Đặt lịch** | Chọn dịch vụ → bác sĩ → ngày → slot trống → đặt; hủy | User | **P0** |
| **★1 Quản lý lịch** | Phòng khám xác nhận / từ chối / hoàn thành; lịch làm việc, ngày nghỉ | Clinic | **P0** |
| **★2 Chẩn đoán** | Chọn triệu chứng → top-3 bệnh + mức khẩn cấp → nút "Đặt lịch khám" | User | **P0** |
| Đánh giá | Chấm sao + bình luận (chỉ khi lịch hẹn đã hoàn thành) | User | P1 |
| Nhật ký sức khỏe | Ghi chú, ảnh, lịch sử khám (tự thêm từ lịch hẹn đã hoàn thành) | User | P1 |
| Chat | User ↔ Clinic realtime (Socket.IO) | User, Clinic | P1 |
| Thống kê | Lượt đặt + doanh thu theo ngày/tháng (biểu đồ) | Clinic, Admin | P1 |
| Admin | Duyệt phòng khám, khóa tài khoản | Admin | P1 |
| **Trang chủ "Hôm nay"** | Nhắc lịch hôm nay, lịch hẹn sắp tới, mũi tiêm sắp đến hạn/quá hạn, chi tiêu tháng này, lối tắt | User | **P0** |
| **Khẩu phần ăn** | Tính kcal/ngày theo công thức thú y RER = 70·kg^0.75 × hệ số MER (tuổi, triệt sản, vận động) → gram hạt/ngày theo kcal/kg của loại hạt, chia bữa, tạo luôn nhắc giờ ăn | User | P1 |
| **Chi tiêu** | Ghi khoản chi theo danh mục và thú cưng; biểu đồ tròn theo danh mục, biểu đồ cột theo tháng; lịch khám COMPLETED tự ghi thành khoản chi | User | P1 |
| **Sổ sức khỏe PDF/QR** | Tự vẽ PDF bằng `android.graphics.pdf.PdfDocument` (hồ sơ, sổ tiêm, biểu đồ cân nặng, lịch sử khám), chia sẻ qua Intent + FileProvider; mã QR tóm tắt hồ sơ cho bác sĩ quét | User | P1 (làm sau cùng) |
| Chợ mua bán | Đăng/sửa/xóa tin, tìm kiếm, báo cáo vi phạm | User | **P2** (dạng tin rao vặt, làm nếu kịp) |
| Push FCM, thanh toán online, đăng nhập Google | – | – | P2 → Chương 6 |

---

## 4. ★1 Smart Booking Engine – thiết kế chi tiết

**Dữ liệu vào:** lịch làm việc hằng tuần của bác sĩ (`doctor_schedules`: thứ, giờ bắt đầu, giờ kết thúc; mỗi ngày có thể có nhiều ca), ngày nghỉ (`doctor_time_off`), thời lượng dịch vụ `duration`, bước slot `step` (mặc định 15 phút), lịch đã đặt (trạng thái PENDING/CONFIRMED).

**Thuật toán sinh slot trống cho một ngày D:**
1. Lấy các ca làm việc của thứ(D), đổi thành khoảng thời gian tuyệt đối theo múi giờ phòng khám → tập `W`.
2. `Busy` = (lịch đã đặt ∪ ngày nghỉ) giao với ngày D, **sắp xếp và gộp khoảng** (merge intervals, O(n log n)).
3. `Free` = `W` trừ `Busy` (trừ tập khoảng bằng hai con trỏ, O(n + m)).
4. Trong mỗi khoảng free `[s, e)`: sinh các slot `t` (t làm tròn lên bội số của `step`) thỏa `t + duration ≤ e`.
5. Bỏ slot ở quá khứ hoặc gần hơn `minLeadTime` (30 phút).

**Đặt lịch an toàn khi có nhiều người cùng đặt:**
- Bảng `appointments` có ràng buộc
  `EXCLUDE USING gist (doctor_id WITH =, during WITH &&) WHERE (status IN ('PENDING','CONFIRMED'))`
  → CSDL **không cho tồn tại 2 lịch chồng giờ** của cùng 1 bác sĩ, dù 2 request đến cùng lúc.
- Server: `BEGIN` → kiểm tra slot vẫn nằm trong giờ làm → `INSERT` → nếu bắt lỗi `23P01` (exclusion violation) thì trả về **409 Conflict**: "Khung giờ vừa có người đặt" → `COMMIT`.
- Thêm `Idempotency-Key` để bấm 2 lần cũng không tạo 2 lịch.

**Máy trạng thái lịch hẹn:**
```
PENDING ──clinic xác nhận──► CONFIRMED ──clinic hoàn thành──► COMPLETED
   │  └──clinic từ chối──► REJECTED        │
   └──user hủy / quá hạn──► CANCELLED ◄─────┘ (user hủy trước giờ hẹn ≥ 2h)
```
Chuyển trạng thái sai (vd. COMPLETED → PENDING) bị chặn bằng bảng chuyển hợp lệ. Cron mỗi 5 phút tự hủy lịch PENDING đã qua giờ hẹn.

**Kiểm thử:** unit test cho merge/subtract interval, sinh slot (ngày nghỉ, nhiều ca, slot sát giờ đóng cửa), bảng chuyển trạng thái; test tích hợp bắn 20 request đặt cùng 1 slot cùng lúc → đúng 1 request thành công.

---

## 5. ★2 Chẩn đoán triệu chứng – Naive Bayes tự cài đặt

- **Trạng thái**: đã hiện thực ngày 06/12/2026 (`diagnosis/`, `ui/diagnosis/`), 28 unit test đạt. Chưa chạy thử trên thiết bị.
- **Dữ liệu**: file `assets/symptom_dataset.json`, gồm 16 bệnh thường gặp ở chó/mèo (Parvo, Care, viêm dạ dày ruột, rối loạn tiêu hóa nhẹ, giun sán, nấm da, ve rận, ghẻ, viêm tai, ho cũi, viêm đường hô hấp trên ở mèo, giảm bạch cầu ở mèo, bệnh đường tiết niệu dưới, bệnh thận mạn, ngộ độc, sốc nhiệt) và 34 triệu chứng chia 7 nhóm. Mỗi bệnh lưu số ca có từng triệu chứng trên 100 ca tham chiếu, kèm trọng số phổ biến theo loài. **Số liệu hiện là ước lượng để minh họa thuật toán, chưa đối chiếu với tài liệu thú y**; cần đối chiếu và trích dẫn (chuẩn IEEE) trước khi đưa vào báo cáo.
- **Mô hình**: Bernoulli Naive Bayes:
  `score(d) = log P(d|loài) + Σ_s [ x_s·log P(s|d) + (1−x_s)·log(1−P(s|d)) ]`
  Làm mịn Laplace `P(s|d) = (n + 1) / (N + 2)`; chuẩn hóa bằng softmax (log-sum-exp) để ra phần trăm.
- **Triệu chứng kéo theo**: chọn "tiêu chảy ra máu" thì tính luôn là có "tiêu chảy" (tương tự "nôn ra máu" → "nôn"). Nếu không, mô hình Bernoulli coi triệu chứng không chọn là bằng chứng chống lại bệnh và đoán sai các bệnh đường ruột.
- **Đầu ra**: top-3 bệnh + xác suất; **mức khẩn cấp** (Theo dõi tại nhà / Nên đi khám / Cấp cứu) lấy từ bệnh có xác suất cao nhất và các triệu chứng "cờ đỏ" (nôn ra máu, co giật, khó thở...).
- **Nối với ★1**: nút "Đặt lịch khám ngay" mở danh sách phòng khám gần nhất, sắp theo Haversine.
- **Kiểm thử**: JUnit với các ca có đáp án biết trước (vd. nôn + tiêu chảy ra máu + bỏ ăn ở chó con → Parvo đứng đầu); đo độ chính xác trên tập ca mẫu.
- ⚠️ Màn hình kết quả luôn ghi: "Chỉ mang tính tham khảo, không thay thế chẩn đoán của bác sĩ thú y".

---

## 6. Cơ sở dữ liệu (PostgreSQL)

```
users(id, email UNIQUE, password_hash, full_name, phone, avatar_url,
      role[user|clinic|admin], is_locked, created_at)
pets(id, owner_id→users, name, species[dog|cat|other], breed, gender, birth_date,
     avatar_url, note, created_at, updated_at)
pet_weights(id, pet_id→pets, weight_kg, measured_on)
vaccinations(id, pet_id→pets, vaccine_name, given_on, next_due_on, place, note)
health_logs(id, pet_id→pets, logged_at, title, note, image_urls[], appointment_id?)
clinics(id, owner_id→users, name, address, phone, description, image_url,
        lat, lng, timezone, status[pending|approved|rejected], rating_avg, rating_count)
doctors(id, clinic_id→clinics, name, specialty, avatar_url, is_active)
doctor_schedules(id, doctor_id→doctors, weekday 0-6, start_time, end_time)
doctor_time_off(id, doctor_id→doctors, during tstzrange, reason)
services(id, clinic_id→clinics, name, price, duration_min, is_active)
appointments(id, user_id, pet_id, clinic_id, doctor_id, service_id, price,
             during tstzrange, status, note, idempotency_key UNIQUE, created_at, updated_at,
             EXCLUDE USING gist (doctor_id WITH =, during WITH &&) WHERE status IN (PENDING, CONFIRMED))
reviews(id, appointment_id UNIQUE, clinic_id, user_id, rating 1-5, comment, created_at)
conversations(id, user_id, clinic_id, UNIQUE(user_id, clinic_id), last_message_at)
messages(id, conversation_id, sender_id, body, image_url, created_at, read_at)
-- P2: listings, reports
```
Nhắc lịch lưu **cục bộ trong Room** (bảng `reminders`), không cần server.

---

## 7. Cấu trúc mã nguồn

```
Petcare_Management/
├─ backend/
│  ├─ docker-compose.yml        # api + postgres
│  ├─ db/schema.sql, db/seed.sql
│  ├─ src/
│  │  ├─ index.js  app.js  db.js  config.js
│  │  ├─ middleware/   auth.js (JWT, requireRole), validate.js, error.js
│  │  ├─ booking/      intervals.js, slotGenerator.js, stateMachine.js, bookingService.js   ★1
│  │  ├─ routes/       auth, users, pets, clinics, doctors, services, appointments,
│  │  │                reviews, chat, stats, admin, upload
│  │  ├─ socket/       chat.js
│  │  └─ jobs/         expireAppointments.js
│  └─ test/            intervals.test.js, slotGenerator.test.js, concurrency.test.js ...
├─ android/                       # mở bằng Android Studio
│  └─ app/src/main/java/com/nt118/petcare/
│     ├─ data/ (model, remote, local, repository)
│     ├─ diagnosis/ NaiveBayesClassifier.java, SymptomDataset.java          ★2
│     ├─ reminder/  ReminderScheduler.java, ReminderReceiver.java, BootReceiver.java
│     ├─ nutrition/ FeedingCalculator.java (RER/MER)
│     ├─ report/    HealthReportPdf.java (PdfDocument), QrEncoder
│     ├─ ui/ (auth, home, pet, reminder, clinic, booking, diagnosis, chat, partner, admin)
│     └─ util/ Haversine.java, DateUtils.java ...
├─ docs/   (báo cáo, sơ đồ, ảnh chụp)
├─ out_source/   (mã nguồn Flutter + Firebase phiên bản trước, chỉ để lưu trữ)
└─ PLAN.md
```

---

## 8. Tiến độ và lịch còn lại

**Đã làm (tính đến 06/12/2026)**

| Hạng mục | Kết quả |
|---|---|
| Back-end | Khoảng 60 API cho 3 vai trò, CSDL 16 bảng, chạy bằng Docker Compose |
| ★1 Smart Booking Engine | Sinh khung giờ trống, chống đặt trùng, máy trạng thái, cron hủy lịch quá hạn; 25 unit test; test 20 request cùng một slot cho đúng 1 request thành công |
| Android – người nuôi | Đăng ký/đăng nhập, trang chủ "Hôm nay", hồ sơ thú cưng, phòng khám gần nhất, đặt lịch, lịch hẹn, tài khoản |
| Android – phòng khám | Xem lịch theo ngày; xác nhận / từ chối / hoàn thành / hủy |
| ★2 Chẩn đoán Naive Bayes | Thuật toán, bộ dữ liệu, màn hình, 28 unit test (06/12). Chưa chạy thử trên thiết bị |

**Còn lại**

| Tuần | Việc | Mốc |
|---|---|---|
| **01–07/12** | Android: cân nặng (biểu đồ), sổ tiêm, **engine nhắc lịch**, quên mật khẩu | – |
| **08–14/12** | Chạy thử ★2 trên thiết bị và đối chiếu số liệu; nhật ký sức khỏe; bản đồ; đánh giá phòng khám | ✅ **Mốc 1** |
| **15–21/12** | Chi tiêu, khẩu phần ăn, chat, thống kê (biểu đồ), Admin cơ bản | ✅ **Mốc 2: đóng băng chức năng** |
| **22–27/12** | Kiểm thử theo bảng test case; xuất sổ sức khỏe PDF/QR (cắt nếu trễ); chụp màn hình; viết báo cáo | – |
| **Cuối 12** | Nộp đồ án, vấn đáp | 🎯 |

Nếu trễ: giữ ★1, ★2, cân nặng, sổ tiêm và nhắc lịch; cắt theo thứ tự PDF/QR → chợ mua bán → chat → thống kê.

---

## 9. Kiểm thử (Chương 5)

- **Unit test**: back-end (intervals, slot, state machine) và Android (NaiveBayes, Haversine, tính lần nhắc kế tiếp, tính ngày tiêm nhắc lại).
- **Test đồng thời**: 20 request đặt cùng một slot → đúng 1 request trả 201, 19 request trả 409. Đây là bằng chứng mạnh nhất cho ★1.
- **Test API**: Postman (đúng quyền / sai quyền / thiếu token / dữ liệu sai).
- **Test chức năng**: khoảng 60 test case black-box (mã, bước, dữ liệu, mong đợi, thực tế, đạt/không).
- **Test thiết bị**: emulator + máy thật; xoay màn hình, mất mạng, từ chối quyền, khởi động lại máy (nhắc lịch còn hoạt động không).
- Bảng **dự định ↔ thực tế** theo mục 3.

---

## 10. Báo cáo → nội dung

| Chương | Nội dung |
|---|---|
| 1 | Lý do, phạm vi (Android, TP.HCM, 3 vai trò), đối tượng, mục tiêu, khảo sát 3–4 app (bảng so sánh), expected output |
| 2 | Kiến trúc Android & 4 thành phần, MVVM, REST/JSON, JWT, PostgreSQL (transaction, isolation, exclusion constraint), WebSocket, Docker/Azure; **thuật toán**: merge/subtract interval, sinh slot, máy trạng thái, Naive Bayes + Laplace + log-sum-exp, Haversine |
| 3 | Use Case + đặc tả, BFD, sequence đặt lịch (có nhánh 409), activity nhắc lịch, ERD, kiến trúc, sơ đồ điều hướng, wireframe |
| 4 | Ảnh chụp màn hình + code tiêu biểu (★1, ★2), dự định vs thực tế |
| 5 | Mục 9 |
| 6 | Điểm mạnh/yếu; phát triển: FCM, thanh toán, chợ đầy đủ, mô hình chẩn đoán học từ dữ liệu thật, iOS |
| TLTK | IEEE |

---

## 11. Môi trường máy hiện tại (kiểm tra 15/11)

| Thành phần | Trạng thái | Cần làm |
|---|---|---|
| Node.js 22, npm, Git | ✅ | – |
| **Server demo** | ✅ VM Kali (VMware, `D:\VM`, NAT IP `192.168.200.131`), đã bật SSH, cài Docker 28 + Compose 2.40 | Back-end + PostgreSQL chạy bằng `docker compose` trong `~/petcare/backend` |
| Android Studio | ✅ (JBR 25) | Mở SDK Manager, cài **Android SDK Platform 35 + Build-Tools**; `D:\Android\Sdk` mới chỉ có platform-tools |

**Lưu ý mạng:** VM dùng NAT nên emulator chạy trên máy này gọi được `http://192.168.200.131:3000`; còn **điện thoại thật** thì không gọi được. Muốn demo bằng điện thoại thật thì chuyển card mạng VM sang *Bridged*, hoặc deploy lên Azure.
