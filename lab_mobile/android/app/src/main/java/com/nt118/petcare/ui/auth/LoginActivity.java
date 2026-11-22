package com.nt118.petcare.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding b;
    private AuthViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        vm = new ViewModelProvider(this).get(AuthViewModel.class);

        b.btnLogin.setOnClickListener(v -> doLogin());
        b.tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        // Bấm vào dòng tài khoản demo để điền nhanh khi thuyết trình
        b.tvDemo.setOnClickListener(v -> {
            boolean user = !"user@petcare.vn".equals(String.valueOf(b.etEmail.getText()));
            b.etEmail.setText(user ? "user@petcare.vn" : "clinic1@petcare.vn");
            b.etPassword.setText("123456");
        });
    }

    private void doLogin() {
        String email = String.valueOf(b.etEmail.getText()).trim();
        String password = String.valueOf(b.etPassword.getText());
        String error = AuthViewModel.validateLogin(email, password);
        if (error != null) {
            Snackbar.make(b.getRoot(), error, Snackbar.LENGTH_SHORT).show();
            return;
        }
        vm.login(email, password).observe(this, res -> {
            boolean loading = res.status == Resource.Status.LOADING;
            b.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            b.btnLogin.setEnabled(!loading);
            if (res.status == Resource.Status.SUCCESS && res.data != null) {
                SplashActivity.openHomeFor(this, res.data.user);
            } else if (res.status == Resource.Status.ERROR) {
                Snackbar.make(b.getRoot(), res.message, Snackbar.LENGTH_LONG).show();
            }
        });
    }
}
