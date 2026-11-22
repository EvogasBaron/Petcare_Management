package vn.edu.uit.lab03.bai2;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * BÀI 2 – Màn hình này CHỈ để hướng dẫn. Toàn bộ xử lý nằm ở PowerStateChangeReceiver
 * (đăng ký trong Manifest), nên kể cả khi đóng màn hình / vuốt tắt app vẫn có Toast.
 */
public class PowerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setPadding(32, 32, 32, 32);
        tv.setTextSize(16);
        tv.setText("Receiver PowerStateChangeReceiver đã được đăng ký trong AndroidManifest.\n\n"
                + "Cách test trên emulator:\n"
                + "  • Extended controls (dấu ⋮) → Battery → Charger connection: AC charger / None\n"
                + "  • hoặc lệnh:  adb emu power ac off   /   adb emu power ac on\n\n"
                + "Thử thoát màn hình này, vuốt tắt app rồi cắm/rút sạc: Toast vẫn hiện "
                + "vì receiver khai báo trong Manifest không phụ thuộc Activity.");
        setContentView(tv);
    }
}
