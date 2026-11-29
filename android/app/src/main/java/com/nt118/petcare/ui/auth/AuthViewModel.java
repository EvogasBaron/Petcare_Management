package com.nt118.petcare.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.nt118.petcare.data.model.AuthModels;
import com.nt118.petcare.data.repository.AuthRepository;
import com.nt118.petcare.data.repository.Resource;

/**
 * ViewModel tồn tại qua xoay màn hình → request đăng nhập đang chạy không bị mất.
 * Kiểm tra dữ liệu nhập phía client trước khi gọi server.
 */
public class AuthViewModel extends ViewModel {
    private final AuthRepository repo = new AuthRepository();

    /** Trả về thông báo lỗi, hoặc null nếu hợp lệ */
    public static String validateLogin(String email, String password) {
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "Email không hợp lệ";
        }
        if (password.length() < 6) return "Mật khẩu tối thiểu 6 ký tự";
        return null;
    }

    public LiveData<Resource<AuthModels.AuthResponse>> login(String email, String password) {
        return repo.login(email.trim().toLowerCase(), password);
    }

    public LiveData<Resource<AuthModels.AuthResponse>> register(AuthModels.RegisterRequest req) {
        return repo.register(req);
    }
}
