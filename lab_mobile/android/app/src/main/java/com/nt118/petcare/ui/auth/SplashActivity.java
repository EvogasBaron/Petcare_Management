package com.nt118.petcare.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.model.User;
import com.nt118.petcare.ui.main.MainActivity;
import com.nt118.petcare.ui.partner.ClinicMainActivity;

/** Kiểm tra phiên đăng nhập rồi chuyển tới màn hình phù hợp với vai trò. */
public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = SessionManager.get();
        if (session.isLoggedIn()) {
            openHomeFor(this, session.getUser());
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }
        finish();
    }

    /** Điều hướng theo vai trò (RBAC phía client; server vẫn kiểm tra quyền ở mọi API) */
    public static void openHomeFor(Activity from, User user) {
        Class<?> target = user != null && user.isClinic() ? ClinicMainActivity.class : MainActivity.class;
        Intent intent = new Intent(from, target);
        // Xóa back stack: bấm Back ở trang chủ không quay lại màn đăng nhập
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
    }
}
