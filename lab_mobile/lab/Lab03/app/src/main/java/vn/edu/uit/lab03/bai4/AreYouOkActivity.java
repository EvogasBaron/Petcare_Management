package vn.edu.uit.lab03.bai4;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.concurrent.locks.ReentrantLock;

import vn.edu.uit.lab03.R;

/**
 * BÀI 4 – "Are you OK?" (trong tài liệu tên là MainActivity).
 *
 * Luồng dữ liệu:
 *   SMS đến ─► SmsReceiver (Manifest)
 *                 ├─ Activity đang chạy (isRunning = true)  ─► sendBroadcast ─► broadcastReceiver (code, ở đây)
 *                 │                                                            └► processReceiveAddresses()
 *                 └─ Activity đã tắt   (isRunning = false) ─► startActivity(intent kèm SĐT)
 *                                                               └► onCreate → initVariables() đọc intent
 *                                                                              └► processReceiveAddresses()
 */
public class AreYouOkActivity extends AppCompatActivity {

    // Khai báo biến
    private ReentrantLock reentrantLock;
    private Switch swAutoResponse;
    private LinearLayout llButtons;
    private Button btnSafe, btnMayday;
    private ArrayList<String> requesters;
    private ArrayAdapter<String> adapter;
    private ListView lvMessages;
    private BroadcastReceiver broadcastReceiver;
    public static boolean isRunning;
    private SharedPreferences.Editor editor;
    private SharedPreferences sharedPreferences;
    private final String AUTO_RESPONSE = "auto_response";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bai4_are_you_ok);

        findViewsByIds();
        initVariables();
        handleOnClickListenner();
    }

    private void findViewsByIds() {
        swAutoResponse = findViewById(R.id.sw_auto_response);
        llButtons = findViewById(R.id.ll_buttons);
        lvMessages = findViewById(R.id.lv_messages);
        btnSafe = findViewById(R.id.btn_safe);
        btnMayday = findViewById(R.id.btn_mayday);
    }

    // Reply 1 tin nhắn: xoá SĐT khỏi listview rồi gửi SMS trả lời
    private void respond(String to, String response) {
        // lock/unlock: đảm bảo không có 2 luồng cùng sửa danh sách requesters 1 lúc
        reentrantLock.lock();
        requesters.remove(to);
        adapter.notifyDataSetChanged();
        reentrantLock.unlock();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Chưa cấp quyền SEND_SMS", Toast.LENGTH_SHORT).show();
            return;
        }
        // Send the message
        SmsManager sms = SmsManager.getDefault();
        sms.sendTextMessage(to, null, response, null, null);
        Toast.makeText(this, "Đã trả lời " + to + ": " + response, Toast.LENGTH_SHORT).show();
    }

    // Reply TẤT CẢ: ok = true → "I am safe...", false → "Tell my mother..."
    public void respond(boolean ok) {
        String okString = getString(R.string.i_am_safe_and_well_worry_not);
        String notOkString = getString(R.string.tell_my_mother_i_love_her);
        String outputString = ok ? okString : notOkString;
        // Duyệt trên BẢN SAO vì respond(to, ...) sẽ xoá phần tử khỏi requesters
        // (vừa duyệt vừa xoá trên cùng 1 list → ConcurrentModificationException)
        @SuppressWarnings("unchecked")
        ArrayList<String> requestersCopy = (ArrayList<String>) requesters.clone();
        for (String to : requestersCopy) {
            respond(to, outputString);
        }
    }

    // Nhận danh sách SĐT gửi "are you ok?" → hiện lên ListView; nếu bật Auto Response thì trả lời luôn
    public void processReceiveAddresses(ArrayList<String> addresses) {
        for (int i = 0; i < addresses.size(); i++) {
            if (!requesters.contains(addresses.get(i))) {
                reentrantLock.lock();
                requesters.add(addresses.get(i));
                adapter.notifyDataSetChanged();
                reentrantLock.unlock();
            }

            // Check to response automatically
            if (swAutoResponse.isChecked()) respond(true);
        }
    }

    private void handleOnClickListenner() {
        // Handle onClickListenner
        btnSafe.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                respond(true);
            }
        });

        btnMayday.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                respond(false);
            }
        });

        swAutoResponse.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) llButtons.setVisibility(View.GONE);
                else llButtons.setVisibility(View.VISIBLE);

                // Save auto response setting (lưu xuống máy, lần sau mở app vẫn nhớ)
                editor.putBoolean(AUTO_RESPONSE, isChecked);
                editor.commit();
            }
        });
    }

    // Receiver thứ HAI (đăng ký bằng code): nhận broadcast do SmsReceiver forward sang
    private void initBroadcastReceiver() {
        broadcastReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                // Get ArrayList addresses
                ArrayList<String> addresses = intent.getStringArrayListExtra(SmsReceiver.SMS_MESSAGE_ADDRESS_KEY);
                // Process these addresses
                if (addresses != null) processReceiveAddresses(addresses);
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        isRunning = true;

        // Make sure broadcastReceiver was inited
        if (broadcastReceiver == null) initBroadcastReceiver();

        // RegisterReceiver
        IntentFilter intentFilter = new IntentFilter(SmsReceiver.SMS_FORWARD_BROADCAST_RECEIVER);
        registerReceiver(broadcastReceiver, intentFilter);
    }

    @Override
    protected void onStop() {
        super.onStop();
        isRunning = false;

        // UnregisterReceiver
        unregisterReceiver(broadcastReceiver);
    }

    private void initVariables() {
        sharedPreferences = getPreferences(MODE_PRIVATE);
        editor = sharedPreferences.edit();
        reentrantLock = new ReentrantLock();
        requesters = new ArrayList<String>();
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, requesters);
        lvMessages.setAdapter(adapter);

        // Load auto response setting
        boolean autoResponse = sharedPreferences.getBoolean(AUTO_RESPONSE, false);
        swAutoResponse.setChecked(autoResponse);
        if (autoResponse) llButtons.setVisibility(View.GONE);

        initBroadcastReceiver();

        // ===== PHẦN SINH VIÊN TỰ HOÀN THÀNH (TH2) =====
        // Send addresses to broadcastReceiver: nếu Activity được SmsReceiver mở lên
        // thì Intent có kèm danh sách SĐT → xử lý y như TH1.
        Intent intent = getIntent();
        if (intent != null) {
            ArrayList<String> addresses = intent.getStringArrayListExtra(SmsReceiver.SMS_MESSAGE_ADDRESS_KEY);
            if (addresses != null) processReceiveAddresses(addresses);
        }
    }
}
