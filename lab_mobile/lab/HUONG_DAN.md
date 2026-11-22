# HƯỚNG DẪN 3 BÀI LAB – Phát triển ứng dụng trên thiết bị di động

```
lab/
├── Lab1 Basic layouts (1).pdf, Lab02.pdf, Lab03_BroadcastReceiver.pdf   ← đề
├── Lab01/   ← Layouts (Frame, Linear, Table, Relative, Constraint)
├── Lab02/   ← ListView, GridView, Spinner, RecyclerView
└── Lab03/   ← BroadcastReceiver (SMS, sạc pin, "Are you OK?")
```

Mỗi Lab là **1 project Android Studio riêng**, viết bằng Java. Mở app lên sẽ thấy **màn hình MENU**,
mỗi nút mở 1 bài, nên demo xong bài này bấm Back là sang bài khác được ngay.

---

## 0. Cách mở và chạy

1. Android Studio → **File → Open** → chọn đúng thư mục `D:\lab_mobile\lab\Lab01`. Mở thư mục Lab01, **không mở** thư mục `lab`.
2. Chờ Gradle Sync xong (lần đầu hơi lâu).
3. Chọn emulator (đang có `PetCare_API35`) → bấm ▶ Run.
4. Làm tương tự với Lab02, Lab03.

> Nếu GV hỏi "sao không có MainActivity riêng cho từng bài?" → Mình gom các bài vào 1 app có menu
> cho dễ demo. Code của mỗi bài vẫn tách riêng: mỗi bài một Activity, một package (`th1`…`th7`, `bai1`, `bai2`, `bai4`).

**Phím tắt hữu ích trong Android Studio**
| Việc | Phím |
|---|---|
| Tìm file theo tên | `Ctrl+Shift+N` |
| Nhảy tới định nghĩa (class, id, hàm) | `Ctrl+Click` |
| Sinh constructor / getter / setter | `Alt+Insert` |
| Xem layout dạng hình | mở file XML → nút **Split / Design** góc trên phải |
| Format code | `Ctrl+Alt+L` |

---

# LAB 01 – CÁC LAYOUT CƠ BẢN

### Kiến thức cần nắm (GV hay hỏi)

| Khái niệm | Ý nghĩa |
|---|---|
| `match_parent` | to bằng view cha |
| `wrap_content` | vừa đủ nội dung |
| `0dp` + `layout_weight` | (Linear) chia phần trống theo tỉ lệ. weight 2 : 1 thì view đầu chiếm gấp đôi view sau |
| `gravity` | căn **nội dung bên trong** view |
| `layout_gravity` | căn **chính view đó** trong view cha |
| `padding` | khoảng cách **bên trong** (nội dung tới viền) |
| `margin` | khoảng cách **bên ngoài** (tới view khác) |
| `dp` | đơn vị kích thước, không phụ thuộc mật độ màn hình |
| `sp` | đơn vị cỡ chữ, co giãn theo cài đặt cỡ chữ của người dùng |

| Layout | Đặc điểm | Khi nào dùng |
|---|---|---|
| **FrameLayout** | Các con chồng lên nhau, mặc định ở góc trên trái. Con khai báo **sau** nằm **trên** | Ảnh + chữ đè lên ảnh, container cho Fragment |
| **LinearLayout** | Xếp thành 1 hàng (`horizontal`) hoặc 1 cột (`vertical`) | Form đơn giản, chia tỉ lệ bằng weight |
| **TableLayout** | Mỗi `TableRow` là 1 hàng, mỗi con của nó là 1 ô. `stretchColumns` để kéo giãn cột | Form có nhãn thẳng cột |
| **RelativeLayout** | Đặt vị trí theo cha (`alignParentXxx`) hoặc theo view khác (`below`, `toRightOf`…) | Layout cũ, hiện ít dùng |
| **ConstraintLayout** | Mỗi view **phải có ít nhất 1 ràng buộc ngang + 1 ràng buộc dọc** | Được khuyên dùng: giao diện phức tạp mà không phải lồng nhiều tầng |

### Bảng file

| Nút trên menu | File |
|---|---|
| Lý thuyết 1–5 | `res/layout/theory_frame.xml`, `theory_linear.xml`, `theory_table.xml`, `theory_relative.xml`, `theory_constraint.xml` |
| 1a. LinearLayout bằng code | `CodeLinearActivity.java` |
| 1b. bản gốc / bản đã sửa | `lab1b_original.xml` / `lab1b_modified.xml` |
| 2. bản gốc / bản đã sửa | `lab2_relative_original.xml` / `lab2_relative_modified.xml` |
| 3. ConstraintLayout | `lab3_constraint.xml` |
| Activity dùng chung để hiện layout | `LayoutDemoActivity.java`, chỉ gọi `setContentView(id layout)` |

### Thực hành 1a – Tạo LinearLayout bằng code
- `new LinearLayout(this)` ↔ thẻ `<LinearLayout>`
- `setLayoutParams(new LayoutParams(MATCH_PARENT, WRAP_CONTENT))` ↔ `layout_width`, `layout_height`
- `setOrientation(...)` ↔ `android:orientation`
- `addView(child)` ↔ đặt thẻ con vào bên trong thẻ cha
- `setContentView(llParentContainer)`: truyền thẳng View thay vì `R.layout.xxx`.
- **Thứ tự gọi hàm quan trọng:** phải tạo 2 container con trước, vì `createParentContainer()` sẽ `addView` 2 container đó.
  Nếu đổi thứ tự, `addView(null)` sẽ làm app crash.

### Thực hành 1b – Sửa LinearLayout
Giải thích theo cây layout:
```
vertical
 ├─ đen          weight 1   → chiếm 1/3 chiều cao
 └─ horizontal   weight 2   → chiếm 2/3 chiều cao
     ├─ cột trái (vertical) weight 1
     │   ├─ [SỬA] horizontal weight 1        ← thay ô xanh lá
     │   │    ├─ vertical weight 3: cyan + white (mỗi ô weight 1)
     │   │    └─ magenta weight 1           ← hẹp = 1/4 chiều ngang
     │   └─ xanh dương weight 1
     └─ đỏ weight 1
```
**Ý chính:** chỉ thay đúng ô xanh lá của bản gốc bằng một LinearLayout ngang chứa 2 phần (3:1).

### Thực hành 2 – RelativeLayout
Những gì đã sửa (tìm chữ `SỬA` trong `lab2_relative_modified.xml`):
1. Nút **SIGN UP**: `layout_alignParentBottom="true"`, nên dính đáy màn hình.
2. Nút **SIGN IN VIA FACEBOOK**: `layout_above="@+id/btn_sign_up"`, nên nằm ngay trên Sign up.
3. Hint `******` chuyển từ TextView sang ô EditText mật khẩu (hint chỉ có tác dụng trên ô nhập).
4. `android:password="true"` đã lỗi thời, đổi thành `android:inputType="textPassword"`.

### Thực hành 3 – ConstraintLayout
Bảng đổi tương đương (đã ghi trong comment đầu file `lab3_constraint.xml`):

| RelativeLayout | ConstraintLayout |
|---|---|
| `centerHorizontal` | `Start_toStartOf=parent` + `End_toEndOf=parent` |
| `below="@id/x"` | `Top_toBottomOf="@id/x"` |
| `above="@id/x"` | `Bottom_toTopOf="@id/x"` |
| `toRightOf="@id/x"` | `Start_toEndOf="@id/x"` |
| `alignParentRight` | `End_toEndOf=parent` |
| `alignParentBottom` | `Bottom_toBottomOf=parent` |
| `match_parent` nằm giữa 2 ràng buộc | `0dp` (match constraint) |
| căn nhãn với ô nhập | `Baseline_toBaselineOf` (căn theo dòng chữ) |

Tài liệu ghi `android.support.constraint.ConstraintLayout`. Đó là thư viện cũ, nay đổi thành
`androidx.constraintlayout.widget.ConstraintLayout`.

### GV có thể yêu cầu sửa tại lớp → cách làm nhanh
| Yêu cầu | Sửa ở đâu |
|---|---|
| Đổi tỉ lệ đen : phần dưới thành 1:1 | `lab1b_modified.xml` đổi `layout_weight="2"` → `"1"` |
| Magenta to bằng cyan | đổi weight `3` / `1` → `1` / `1` |
| Đổi màu | `res/values/colors.xml` |
| Nút Sign in nằm giữa | Relative: thay `alignParentRight` bằng `centerHorizontal`. Constraint: thêm `Start_toStartOf=parent` |
| Thêm khoảng cách giữa 2 nút dưới | thêm `android:layout_marginBottom` cho nút Facebook |
| Nút chia đôi ngang (2 nút cạnh nhau) | LinearLayout horizontal, mỗi nút `width=0dp, weight=1` |

---

# LAB 02 – LISTVIEW, GRIDVIEW, SPINNER, RECYCLERVIEW

### 5 bước làm ListView (phải thuộc)
1. `findViewById` ListView.
2. Chuẩn bị dữ liệu (mảng / ArrayList).
3. Tạo **Adapter**. Adapter là *cầu nối* chuyển từng phần tử dữ liệu thành 1 View (1 dòng).
4. `listView.setAdapter(adapter)`.
5. Bắt sự kiện: `setOnItemClickListener`, `setOnItemLongClickListener`.

Khi dữ liệu thay đổi (thêm/xoá trong ArrayList) phải gọi **`adapter.notifyDataSetChanged()`**.
Nếu không gọi, dữ liệu đã đổi nhưng giao diện vẫn hiện như cũ.

| Bài | Package / file chính | Điểm cần giải thích |
|---|---|---|
| 1. Mảng định sẵn | `th1/ListViewActivity` | `ArrayAdapter` + `android.R.layout.simple_list_item_1` (layout có sẵn, mỗi dòng 1 TextView). `position` = vị trí trong mảng |
| 2. ArrayList | `th2/ListViewArrayListActivity` | Mảng có kích thước cố định, ArrayList thêm/xoá được. Long click `return true` = đã xử lý xong, Android không gọi tiếp onItemClick |
| 3. Object | `th3/Employee` (abstract), `EmployeeFulltime`, `EmployeeParttime`, `EmployeeActivity` | ArrayAdapter gọi **`toString()`** để lấy chữ hiển thị. **Đa hình:** biến kiểu `Employee` nhưng `tinhLuong()`/`toString()` chạy theo lớp con thật sự. `getCheckedRadioButtonId()` cho biết radio nào đang được chọn |
| 4. Custom Adapter | `th4/EmployeeAdapter`, `item_employee.xml` | Tự định nghĩa giao diện 1 dòng. Tái sử dụng `convertView`. Phải set **cả 2 nhánh** VISIBLE/GONE, vì convertView có thể là dòng cũ đang giữ trạng thái khác |
| 5. GridView + Spinner | `th5/Thumbnail` (enum), `Dish`, `DishAdapter`, `ThumbnailAdapter` | Xem mục riêng bên dưới |
| 6. RecyclerView | `th6/Hero`, `HeroAdapter`, `HeroActivity` | Xem mục riêng bên dưới |
| 7. Bài 4 bằng RecyclerView | `th7/EmployeeRecyclerAdapter` | Dùng lại `item_employee.xml` và model `th4.Employee` |

### Bài 5 – các ý GV yêu cầu giải thích
- **Spinner dạng dialog:** `android:spinnerMode="dialog"` trong `activity_th5_dish.xml`.
- **ThumbnailAdapter override 2 hàm:**
  - `getView()`: phần hiện **trên Spinner** khi đã chọn, chỉ có tên (`item_selected_thumbnail.xml`).
  - `getDropDownView()`: từng dòng trong **danh sách để chọn**, có tên + hình (`item_thumbnail.xml`).
- **enum Thumbnail:** tập 4 giá trị cố định. `Thumbnail.values()` trả về mảng 4 phần tử để đưa vào adapter.
- **Generate code:** trong class `Dish` bấm `Alt+Insert` → Constructor / Getter and Setter.
- **Tên dài trên TextView:**
  - Chữ chạy: `singleLine="true"` + `ellipsize="marquee"` + `marqueeRepeatLimit="marquee_forever"` + **`tvName.setSelected(true)`** trong code. Thiếu `setSelected` thì chữ không chạy.
  - Cắt chữ: `ellipsize="end"` → `Tên rất d…`; `"start"` → `…ất dài`; `"middle"` → `Tên…dài`.
  - Xuống dòng: bỏ `singleLine`, dùng `maxLines="2"`.
- **VISIBLE / INVISIBLE / GONE:**
  - VISIBLE: hiện.
  - INVISIBLE: ẩn nhưng **vẫn giữ chỗ**.
  - GONE: ẩn và **không chiếm chỗ**, các view khác dồn vào.

  Ngôi sao dùng GONE.
- **scaleType của ImageView:**
  - `centerCrop`: phủ kín khung, cắt phần thừa, không méo.
  - `fitXY`: kéo giãn cho vừa khung, **bị méo**.
  - `fitCenter`: thu vừa khung, giữ tỉ lệ, có thể dư viền.
  - `center`: giữ nguyên kích thước ảnh.
- Thêm xong: reset form (`setText("")`, `setSelection(0)`, `setChecked(false)`) và hiện Toast "Added successfully".

### Bài 6, 7 – RecyclerView (GV rất hay hỏi so sánh với ListView)
| | ListView | RecyclerView |
|---|---|---|
| Tạo view 1 dòng | `getView()` tự kiểm `convertView == null` | `onCreateViewHolder()` – RecyclerView tự quyết khi nào cần tạo mới |
| Đổ dữ liệu | cũng trong `getView()` | `onBindViewHolder()` |
| ViewHolder | không bắt buộc | **bắt buộc**, giữ sẵn các view con nên không phải `findViewById` lại |
| Kiểu sắp xếp | chỉ dọc | **LayoutManager**: `LinearLayoutManager` (dọc/ngang), `GridLayoutManager`, `StaggeredGridLayoutManager` |
| Báo dữ liệu đổi | `notifyDataSetChanged()` | thêm `notifyItemInserted/Removed/Changed(pos)`, chỉ vẽ lại đúng 1 dòng và có animation |
| Bấm vào dòng | `setOnItemClickListener` có sẵn | không có sẵn, phải tự gắn trong ViewHolder |

**Lỗi hay gặp:** quên `setLayoutManager(...)` thì RecyclerView không hiện gì.

**Glide** (`HeroAdapter`): thư viện tải ảnh từ resource, file hoặc URL, tự thu nhỏ ảnh và cache nên cuộn mượt.

### GV có thể yêu cầu sửa
| Yêu cầu | Cách làm |
|---|---|
| Hero hiển thị dạng lưới 2 cột | `HeroActivity`: `new GridLayoutManager(this, 2)` |
| Hero cuộn ngang | `new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)` |
| GridView 3 cột | `activity_th5_dish.xml`: `numColumns="3"` |
| Bài 7: bấm giữ để xoá | trong `onBindViewHolder`: `holder.itemView.setOnLongClickListener(v -> { int p = holder.getAdapterPosition(); employees.remove(p); notifyItemRemoved(p); notifyItemRangeChanged(p, employees.size()); return true; });` (gọi `notifyItemRangeChanged` để màu xen kẽ của các dòng sau được tính lại) |
| Bài 2: click thì sửa tên | trong onItemClick: `names.set(position, etName.getText().toString()); adapter.notifyDataSetChanged();` |
| Bài 3: đổi lương | `EmployeeFulltime/Parttime.tinhLuong()` |
| Đổi màu xen kẽ | `colors.xml` → `light_blue` (2 ký tự đầu `55` là độ trong suốt) |

---

# LAB 03 – BROADCAST RECEIVER

### Kiến thức
- **Broadcast** = thông báo phát cho toàn hệ thống hoặc trong app: có SMS đến, cắm sạc, tự định nghĩa…
- **BroadcastReceiver** = lớp nhận broadcast. Kế thừa `BroadcastReceiver` và override `onReceive(context, intent)`.
- **IntentFilter / `<intent-filter>`** = khai báo *muốn nghe loại broadcast nào* (theo `action`).
- **2 cách đăng ký** (câu hỏi gần như chắc chắn có):

| | Đăng ký bằng CODE (bài 1) | Đăng ký trong MANIFEST (bài 2, 4) |
|---|---|---|
| Cách làm | `registerReceiver(receiver, filter)` / `unregisterReceiver(receiver)` | thẻ `<receiver>` + `<intent-filter>` trong `AndroidManifest.xml` |
| Nghe khi nào | chỉ trong khoảng register → unregister (ở đây là onResume → onStop) | hệ thống tự tạo receiver và gọi `onReceive`, **kể cả khi app đã tắt** |
| Quên unregister | rò rỉ bộ nhớ (leak), Logcat báo lỗi | không áp dụng |

- `sendBroadcast()` gửi broadcast thường (normal). `sendOrderedBroadcast()` gửi broadcast có thứ tự: các receiver lần lượt nhận theo `priority` và có thể chặn (`abortBroadcast`).

### Chuẩn bị emulator để demo
- **Gửi SMS:** trên thanh bên emulator bấm **⋯ (Extended controls) → Phone** → nhập số + nội dung → **Send message**.
  Hoặc lệnh: `adb emu sms send 0909123456 "Are you OK?"`
- **Cắm / rút sạc:** **Extended controls → Battery → Charger connection**: `AC charger` / `None`.
  Hoặc lệnh: `adb emu power ac off` / `adb emu power ac on`
- Mở app Lab03 lần đầu:
  1. Bấm **OK** ở cảnh báo "built for an older version" (lý do ở mục *Những điểm khác tài liệu* bên dưới).
  2. Bấm **Allow** quyền SMS.
  3. Ở menu, khung trạng thái ghi quyền nào chưa cấp. Có 2 nút để bật:
     - **Bật thông báo**: cần cho bài 2.
     - **Hiển thị trên ứng dụng khác**: cần cho bài 4 TH2.

> Trên emulator của bạn mình đã bật sẵn 2 quyền này lúc test. Muốn demo cho GV thấy bước cấp quyền thì vào
> Settings → Apps → Lab03 Broadcast để tắt đi rồi bật lại.

### Bài 1 – SMS, receiver đăng ký bằng code (`bai1/SmsDynamicActivity`)
- `onCreate` → `initBroadcastReceiver()`: tạo `IntentFilter("android.provider.Telephony.SMS_RECEIVED")` và đối tượng receiver (lớp vô danh).
- `onResume` → `registerReceiver`; `onStop` → `unregisterReceiver`.
- `processReceive()`: lấy mảng `"pdus"` từ intent. Mỗi PDU là gói dữ liệu thô, 1 SMS dài có thể bị chia thành nhiều PDU.
  `SmsMessage.createFromPdu(pdu, format)` → `getMessageBody()`, `getDisplayOriginatingAddress()`.
- **Demo:**
  1. Mở bài 1, gửi SMS → Toast "Hey! You have a new message" và nội dung hiện lên.
  2. Bấm Back thoát ra, gửi SMS tiếp → **không** có gì xảy ra. Đây chính là điểm khác với cách đăng ký trong Manifest.

### Bài 2 – Sạc pin, receiver đăng ký trong Manifest (`bai2/PowerStateChangeReceiver`)
- Khai báo trong Manifest với 2 action `ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED`.
- `onReceive` so sánh `intent.getAction()` rồi hiện Toast.
- **Demo:**
  1. Vào bài 2, sau đó về Home và **vuốt tắt app** khỏi đa nhiệm.
  2. Rút sạc / cắm sạc → Toast "Power disconnected" / "Power connected" vẫn hiện trên màn hình Home.
- Mở **Logcat**, lọc `Lab03` để thấy dòng `PowerStateChangeReceiver.onReceive: ...`. Đây là bằng chứng receiver được gọi.

### Bài 4 – "Are you OK?" (`bai4/SmsReceiver` + `bai4/AreYouOkActivity`)
Luồng dữ liệu (nên vẽ lên giấy nếu GV hỏi):
```
SMS đến ─► SmsReceiver (Manifest) – lọc tin chứa "are you ok?" (không phân biệt hoa thường)
             ├─ TH1: Activity đang mở (isRunning = true)
             │      └► sendBroadcast("sms_forward_broadcast_receiver") ─► receiver thứ 2 (đăng ký bằng code trong Activity)
             │                                                            └► processReceiveAddresses()
             └─ TH2: Activity đã tắt (isRunning = false)
                    └► startActivity(Intent kèm danh sách SĐT, flags NEW_TASK | CLEAR_TOP)
                         └► onCreate → initVariables() đọc getIntent() ─► processReceiveAddresses()
```
- **Phần "sinh viên tự hoàn thành"** (đánh dấu `===== PHẦN SINH VIÊN TỰ HOÀN THÀNH (TH2) =====`):
  - `SmsReceiver`:
    ```java
    Intent iMain = new Intent(context, AreYouOkActivity.class);
    iMain.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
    iMain.putStringArrayListExtra(SMS_MESSAGE_ADDRESS_KEY, addresses);
    context.startActivity(iMain);
    ```
  - Cuối `initVariables()`:
    ```java
    ArrayList<String> addresses = getIntent().getStringArrayListExtra(SmsReceiver.SMS_MESSAGE_ADDRESS_KEY);
    if (addresses != null) processReceiveAddresses(addresses);
    ```
- **FLAG_ACTIVITY_NEW_TASK:** bắt buộc khi gọi `startActivity` từ context không phải Activity (receiver không có "task" để chứa Activity mới).
  **FLAG_ACTIVITY_CLEAR_TOP:** nếu Activity đã nằm trong stack thì xoá các màn hình phía trên nó, tránh mở chồng nhiều bản.
- **isRunning** (biến `static`): `true` trong onResume, `false` trong onStop. SmsReceiver dựa vào biến này để chọn TH1 hay TH2.
- **ReentrantLock:** khoá để 2 luồng không cùng sửa list `requesters` một lúc.
- **`requesters.clone()`:** `respond(to, ...)` xoá phần tử khỏi `requesters`. Vừa duyệt vừa xoá trên cùng 1 list sẽ gây `ConcurrentModificationException`, nên phải duyệt trên bản sao.
- **SharedPreferences:** lưu trạng thái công tắc Auto Response xuống máy, tắt app mở lại vẫn nhớ.
- **SmsManager.getDefault().sendTextMessage(to, null, text, null, null)** để gửi SMS trả lời.
- **Demo:**
  1. **TH1:** mở bài 4, gửi `Are you OK?` từ 2 số khác nhau → 2 số hiện trong list → bấm *I AM SAFE AND WELL* → Toast "Đã trả lời…" và list trống.
  2. **Auto Response:** bật công tắc → 2 nút ẩn đi. Gửi SMS → app tự trả lời. Tắt app mở lại thì công tắc vẫn bật.
  3. **TH2:** về Home, vuốt tắt app, gửi `Are you OK?` → app **tự mở lên** với số điện thoại trong list.
- Trên emulator, SMS trả lời không gửi tới máy thật. Có thể mở app **Messages** của emulator để xem tin đã gửi.

---

## Những điểm khác tài liệu (nên chủ động nói với GV – được điểm cộng hiểu bài)

1. **`android.support.*` → `androidx.*`.** Thư viện support đã ngừng phát triển. Áp dụng cho ConstraintLayout và RecyclerView (`androidx.recyclerview:recyclerview`).
2. **Lab02 bài 3:** lần đầu mình dùng `<View/>` để chừa trống 1 ô trong TableRow. Kết quả là ListView bị đẩy ra khỏi màn hình,
   vì View rỗng với `wrap_content` chiếm hết chỗ được cho. Đã sửa bằng `android:layout_column="1"` trên nút.
3. **Lab03 – `createFromPdu(pdu, "")` trong tài liệu là SAI.** Truyền format rỗng thì trên Android mới hàm trả về `null` và app crash.
   Code dùng `intent.getStringExtra("format")` (giá trị là "3gpp" hoặc "3gpp2").
4. **Lab03 đặt `targetSdk = 25`** (file `Lab03/app/build.gradle.kts`). Lý do:
   từ Android 8 (API 26), app có targetSdk ≥ 26 **không còn nhận** các broadcast "ngầm định" như `ACTION_POWER_CONNECTED`
   qua receiver khai báo trong Manifest. Chỉ một số ngoại lệ như `SMS_RECEIVED`, `BOOT_COMPLETED` là vẫn nhận.
   Nếu để targetSdk mới thì bài 2 không chạy được khi app tắt. Đổi lại, Android hiện cảnh báo "built for an older version".
   Ứng dụng thật sẽ dùng `JobScheduler` / `WorkManager` (ràng buộc "đang sạc") thay cho cách này.
5. **Android 13+ chặn Toast của app chạy nền** nếu app chưa được bật thông báo
   (Logcat: `Suppressing toast from package ... by user request`). Vì vậy menu có nút "Bật thông báo".
6. **Android 10+ chặn mở Activity từ nền** (Logcat: `Background activity launch blocked!`), làm TH2 bài 4 không chạy.
   Ngoại lệ: app có quyền **"Hiển thị trên ứng dụng khác" (SYSTEM_ALERT_WINDOW)**. Mình đã test: có quyền thì Logcat báo
   `allowed because SYSTEM_ALERT_WINDOW permission is granted`. Cách làm "chuẩn" hơn là hiện **Notification**, người dùng bấm vào mới mở Activity.
7. **Quyền SMS được xin lúc chạy (runtime permission)** thay vì vào Settings bật tay như tài liệu. Từ Android 6, quyền "nguy hiểm" phải được người dùng đồng ý lúc chạy.
8. Forward broadcast trong bài 4 có thêm `setPackage(getPackageName())`, nên chỉ app mình nhận được, app khác không nghe lén danh sách SĐT.
9. Ảnh trong bài (blue/red, 4 thumbnail món ăn, hero) là **ảnh minh hoạ tự tạo**, thay cho ảnh tải trên mạng.
   Muốn dùng ảnh thật: chép file `.png` đè lên cùng tên trong `app/src/main/res/drawable-nodpi/`.

## Câu hỏi GV hay hỏi – trả lời ngắn
- **Adapter là gì?** Cầu nối giữa dữ liệu và View danh sách. Nó tạo View cho từng phần tử.
- **Tại sao cần `notifyDataSetChanged()`?** Adapter không tự biết ArrayList vừa thay đổi. Hàm này báo cho ListView vẽ lại.
- **convertView / ViewHolder để làm gì?** Tái sử dụng View của các dòng đã cuộn khỏi màn hình, giúp nhanh hơn và tốn ít bộ nhớ hơn.
- **`R.id.xxx` / `R.layout.xxx` là gì?** Class `R` được sinh tự động, mỗi tài nguyên (layout, id, string, drawable…) ứng với một hằng số int.
- **Vì sao dùng `strings.xml`, `dimens.xml`, `colors.xml`?** Để không viết cứng giá trị trong code: sửa ở 1 chỗ là đổi toàn app, và dịch sang ngôn ngữ khác dễ dàng.
- **onResume / onStop gọi khi nào?**
  - `onResume`: lúc màn hình bắt đầu hiện ra và tương tác được.
  - `onStop`: lúc màn hình không còn nhìn thấy nữa (sang màn khác, về Home).
- **Vì sao receiver đăng ký bằng code phải unregister?** Receiver giữ tham chiếu tới Activity. Không huỷ đăng ký thì Activity không được giải phóng (leak).
