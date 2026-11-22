package vn.edu.uit.lab03.bai4;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import java.util.ArrayList;

/**
 * BÀI 4 – Receiver thứ NHẤT, đăng ký trong MANIFEST → luôn nghe SMS kể cả khi app tắt.
 *
 * Việc của nó:
 *  1. Đọc các tin nhắn vừa đến, lọc ra SĐT của những tin có chứa "are you ok?".
 *  2. Nếu AreYouOkActivity ĐANG CHẠY  (TH1) → gửi tiếp (forward) 1 broadcast nội bộ để
 *     receiver thứ HAI (đăng ký bằng code trong Activity) nhận và cập nhật giao diện.
 *  3. Nếu AreYouOkActivity ĐÃ TẮT     (TH2) → tự mở Activity lên, gửi kèm danh sách SĐT qua Intent.
 */
public class SmsReceiver extends BroadcastReceiver {

    // "Tên kênh" của broadcast nội bộ + key để đính kèm danh sách SĐT
    public static final String SMS_FORWARD_BROADCAST_RECEIVER = "sms_forward_broadcast_receiver";
    public static final String SMS_MESSAGE_ADDRESS_KEY = "sms_messages_key";

    @Override
    public void onReceive(Context context, Intent intent) {
        String queryString = "Are you OK?".toLowerCase();

        Bundle bundle = intent.getExtras();
        if (bundle != null) {
            Object[] pdus = (Object[]) bundle.get("pdus");
            if (pdus == null) return;
            String format = bundle.getString("format");

            SmsMessage[] messages = new SmsMessage[pdus.length];
            for (int i = 0; i < pdus.length; i++) {
                if (android.os.Build.VERSION.SDK_INT >= 23) {
                    messages[i] = SmsMessage.createFromPdu((byte[]) pdus[i], format);
                } else {
                    messages[i] = SmsMessage.createFromPdu((byte[]) pdus[i]);
                }
            }

            // Create ArrayList of OriginatingAddress of messages which contain queryString
            ArrayList<String> addresses = new ArrayList<>();
            for (SmsMessage message : messages) {
                if (message == null || message.getMessageBody() == null) continue;
                if (message.getMessageBody().toLowerCase().contains(queryString)) {
                    addresses.add(message.getOriginatingAddress());
                }
            }

            Log.d("Lab03", "SmsReceiver: addresses=" + addresses + ", activityRunning=" + AreYouOkActivity.isRunning);

            if (addresses.size() > 0) {
                if (!AreYouOkActivity.isRunning) {
                    // ===== PHẦN SINH VIÊN TỰ HOÀN THÀNH (TH2) =====
                    // Start MainActivity if it stopped, gửi kèm danh sách SĐT
                    Intent iMain = new Intent(context, AreYouOkActivity.class);
                    // NEW_TASK: bắt buộc khi startActivity từ context KHÔNG phải Activity (receiver)
                    // CLEAR_TOP: nếu Activity đã có sẵn trong stack thì xoá các màn hình phía trên nó
                    iMain.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    iMain.putStringArrayListExtra(SMS_MESSAGE_ADDRESS_KEY, addresses);
                    context.startActivity(iMain);
                } else {
                    // Forward these addresses to MainActivity to process (TH1)
                    Intent iForwardBroadcastReceiver = new Intent(SMS_FORWARD_BROADCAST_RECEIVER);
                    iForwardBroadcastReceiver.putStringArrayListExtra(SMS_MESSAGE_ADDRESS_KEY, addresses);
                    // Chỉ gửi trong nội bộ app mình (app khác không nghe lén được)
                    iForwardBroadcastReceiver.setPackage(context.getPackageName());
                    context.sendBroadcast(iForwardBroadcastReceiver);
                }
            }
        }
    }
}
