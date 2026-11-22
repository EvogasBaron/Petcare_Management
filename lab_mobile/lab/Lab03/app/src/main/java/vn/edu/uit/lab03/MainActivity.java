package vn.edu.uit.lab03;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import vn.edu.uit.lab03.bai1.SmsDynamicActivity;
import vn.edu.uit.lab03.bai2.PowerActivity;
import vn.edu.uit.lab03.bai4.AreYouOkActivity;

/**
 * MENU của Lab 03 + nơi XIN QUYỀN.
 * Tài liệu bảo vào Settings bật quyền bằng tay; ở đây xin quyền bằng code (runtime permission)
 * cho tiện – từ Android 6.0, quyền "nguy hiểm" (SMS, vị trí...) phải được người dùng đồng ý lúc chạy,
 * khai báo trong Manifest thôi là CHƯA đủ.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQ_SMS = 1;
    private static final String[] SMS_PERMISSIONS = {
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS
    };

    private LinearLayout menu;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        menu = findViewById(R.id.menu_container);
        tvStatus = findViewById(R.id.tv_status);

        add("Bài 1. Nhận SMS – receiver đăng ký bằng CODE", SmsDynamicActivity.class);
        add("Bài 2. Cắm / rút sạc – receiver đăng ký trong MANIFEST", PowerActivity.class);
        add("Bài 4. \"Are you OK?\" – trả lời tin nhắn khẩn cấp", AreYouOkActivity.class);

        Button btnSms = newButton("Cấp quyền SMS");
        btnSms.setOnClickListener(v -> ActivityCompat.requestPermissions(this, SMS_PERMISSIONS, REQ_SMS));

        Button btnOverlay = newButton("Cấp quyền \"Hiển thị trên ứng dụng khác\" (cho bài 4)");
        btnOverlay.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));

        Button btnNotify = newButton("Bật thông báo (để Toast hiện khi app chạy nền – bài 2)");
        btnNotify.setOnClickListener(v -> openNotificationSettings());

        // Android 13+: Toast của app đang chạy NỀN bị coi như thông báo → nếu app chưa được
        // bật thông báo thì hệ thống chặn ("Suppressing toast ... by user request").
        // Với app targetSdk < 33, tạo 1 notification channel sẽ khiến hệ thống hiện hộp thoại xin quyền.
        createNotificationChannel();

        if (!hasSmsPermission()) {
            ActivityCompat.requestPermissions(this, SMS_PERMISSIONS, REQ_SMS);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    "lab03", "Lab03", NotificationManager.IMPORTANCE_DEFAULT);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= 26) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
        }
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updateStatus();
    }

    private boolean hasSmsPermission() {
        for (String p : SMS_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void updateStatus() {
        boolean overlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        boolean notify = NotificationManagerCompat.from(this).areNotificationsEnabled();
        tvStatus.setText("Quyền SMS: " + (hasSmsPermission() ? "ĐÃ CẤP ✔" : "CHƯA CẤP ✘")
                + "\nThông báo (Toast khi chạy nền): " + (notify ? "BẬT ✔" : "TẮT ✘")
                + "\nQuyền hiển thị trên app khác: " + (overlay ? "ĐÃ CẤP ✔" : "CHƯA CẤP ✘"));
    }

    private void add(String title, Class<?> activityClass) {
        newButton(title).setOnClickListener(v -> startActivity(new Intent(this, activityClass)));
    }

    private Button newButton(String title) {
        Button btn = new Button(this);
        btn.setText(title);
        btn.setAllCaps(false);
        menu.addView(btn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return btn;
    }
}
