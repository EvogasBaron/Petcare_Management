package vn.edu.uit.lab03.bai1;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import vn.edu.uit.lab03.R;

/**
 * BÀI 1 – BroadcastReceiver đăng ký bằng CODE để nhận tin nhắn.
 *
 * Vòng đời:
 *   onCreate  → initBroadcastReceiver(): tạo IntentFilter + đối tượng receiver (chưa nghe)
 *   onResume  → registerReceiver():   BẮT ĐẦU nghe
 *   onStop    → unregisterReceiver(): NGỪNG nghe
 * ⇒ Chỉ nhận được SMS khi màn hình này đang mở. Thoát ra / tắt app thì KHÔNG nhận nữa
 *   (khác với Bài 2, Bài 4 đăng ký trong Manifest).
 */
public class SmsDynamicActivity extends AppCompatActivity {

    // Khai báo biến
    private BroadcastReceiver broadcastReceiver;
    private IntentFilter filter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bai1_sms);

        initBroadcastReceiver();
    }

    // Hàm xử lý khi tin nhắn đến
    public void processReceive(Context context, Intent intent) {
        Toast.makeText(context, getString(R.string.you_have_a_new_message), Toast.LENGTH_LONG).show();

        TextView tvContent = findViewById(R.id.tv_content);

        // Use "pdus" as key to get message
        final String SMS_EXTRA = "pdus";
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        // Get array of messages which were received at the same time
        // (1 SMS dài có thể bị chia thành nhiều "PDU" – gói dữ liệu thô)
        Object[] messages = (Object[]) bundle.get(SMS_EXTRA);
        if (messages == null) return;

        // Định dạng PDU ("3gpp" hoặc "3gpp2") hệ thống gửi kèm intent.
        // LƯU Ý: tài liệu truyền "" → trên Android mới createFromPdu trả về null và app crash.
        String format = bundle.getString("format");

        String sms = "";
        SmsMessage smsMsg;
        for (int i = 0; i < messages.length; i++) {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                smsMsg = SmsMessage.createFromPdu((byte[]) messages[i], format);
            } else {
                smsMsg = SmsMessage.createFromPdu((byte[]) messages[i]);
            }
            if (smsMsg == null) continue;

            // Get message body
            String msgBody = smsMsg.getMessageBody();
            // Get source address of message
            String address = smsMsg.getDisplayOriginatingAddress();
            sms += address + ":\n" + msgBody + "\n";
        }

        // Show messages in textview
        tvContent.setText(sms);
    }

    private void initBroadcastReceiver() {
        // Create filter to listen to incoming messages
        filter = new IntentFilter("android.provider.Telephony.SMS_RECEIVED");

        // Create broadcastReceiver (lớp vô danh – anonymous class)
        broadcastReceiver = new BroadcastReceiver() {
            // Process when a message comes
            @Override
            public void onReceive(Context context, Intent intent) {
                processReceive(context, intent);
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Make sure broadcastReceiver was created
        if (broadcastReceiver == null) initBroadcastReceiver();
        // Register Receiver
        registerReceiver(broadcastReceiver, filter);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Unregister Receiver when app is stopped
        unregisterReceiver(broadcastReceiver);
    }
}
