package com.nt118.petcare;

import android.app.Application;

import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.remote.ApiClient;

/** Khởi tạo các thành phần dùng chung một lần khi app chạy. */
public class PetCareApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager.init(this);
        ApiClient.init(SessionManager.get());
    }
}
