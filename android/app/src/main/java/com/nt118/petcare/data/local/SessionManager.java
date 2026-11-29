package com.nt118.petcare.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.nt118.petcare.data.model.User;

/**
 * Lưu phiên đăng nhập (JWT + thông tin user) trong SharedPreferences.
 * Singleton – khởi tạo trong PetCareApp.
 */
public class SessionManager {
    private static final String PREFS = "petcare_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER = "user";

    private static SessionManager instance;

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    private SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void init(Context context) {
        if (instance == null) instance = new SessionManager(context);
    }

    public static SessionManager get() {
        return instance;
    }

    public void save(String token, User user) {
        prefs.edit().putString(KEY_TOKEN, token).putString(KEY_USER, gson.toJson(user)).apply();
    }

    @Nullable
    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    @Nullable
    public User getUser() {
        String json = prefs.getString(KEY_USER, null);
        return json == null ? null : gson.fromJson(json, User.class);
    }

    public boolean isLoggedIn() {
        return getToken() != null && getUser() != null;
    }

    public void clear() {
        prefs.edit().clear().apply();
    }
}
