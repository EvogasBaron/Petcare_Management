package com.nt118.petcare.data.model;

/** Các DTO cho đăng nhập / đăng ký. */
public final class AuthModels {
    private AuthModels() {}

    public static class LoginRequest {
        public final String email;
        public final String password;

        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class RegisterRequest {
        public final String email;
        public final String password;
        public final String fullName;
        public final String phone;
        public final String role;

        public RegisterRequest(String email, String password, String fullName, String phone, String role) {
            this.email = email;
            this.password = password;
            this.fullName = fullName;
            this.phone = phone;
            this.role = role;
        }
    }

    public static class AuthResponse {
        public String token;
        public User user;
    }
}
