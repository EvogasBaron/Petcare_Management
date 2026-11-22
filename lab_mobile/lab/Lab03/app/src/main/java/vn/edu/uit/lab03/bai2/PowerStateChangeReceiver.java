package vn.edu.uit.lab03.bai2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import vn.edu.uit.lab03.R;

/**
 * BÀI 2 – Receiver được khai báo trong AndroidManifest.xml (thẻ <receiver>).
 * Hệ thống tự tạo đối tượng này và gọi onReceive() mỗi khi cắm / rút sạc,
 * KỂ CẢ KHI app không chạy (không cần mở Activity nào).
 */
public class PowerStateChangeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent.getAction() == null) return;
        // Xem trong Logcat (lọc tag "Lab03") để chứng minh receiver được gọi
        Log.d("Lab03", "PowerStateChangeReceiver.onReceive: " + intent.getAction());

        if (intent.getAction().equals(Intent.ACTION_POWER_CONNECTED)) {
            Toast.makeText(context, context.getString(R.string.power_conneted), Toast.LENGTH_LONG).show();
        }

        if (intent.getAction().equals(Intent.ACTION_POWER_DISCONNECTED)) {
            Toast.makeText(context, context.getString(R.string.power_disconnected), Toast.LENGTH_LONG).show();
        }
    }
}
