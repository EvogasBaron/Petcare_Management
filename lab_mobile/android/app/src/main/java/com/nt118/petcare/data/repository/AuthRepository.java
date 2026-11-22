package com.nt118.petcare.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.model.AuthModels;
import com.nt118.petcare.data.remote.ApiClient;

/** Đăng nhập / đăng ký; thành công thì lưu phiên vào SessionManager. */
public class AuthRepository {
    private final SessionManager session = SessionManager.get();

    public LiveData<Resource<AuthModels.AuthResponse>> login(String email, String password) {
        return saveOnSuccess(ApiCaller.call(ApiClient.api().login(new AuthModels.LoginRequest(email, password))));
    }

    public LiveData<Resource<AuthModels.AuthResponse>> register(AuthModels.RegisterRequest req) {
        return saveOnSuccess(ApiCaller.call(ApiClient.api().register(req)));
    }

    public void logout() {
        session.clear();
    }

    private LiveData<Resource<AuthModels.AuthResponse>> saveOnSuccess(LiveData<Resource<AuthModels.AuthResponse>> src) {
        MediatorLiveData<Resource<AuthModels.AuthResponse>> out = new MediatorLiveData<>();
        out.addSource(src, res -> {
            if (res.status == Resource.Status.SUCCESS && res.data != null) {
                session.save(res.data.token, res.data.user);
            }
            out.setValue(res);
        });
        return out;
    }
}
