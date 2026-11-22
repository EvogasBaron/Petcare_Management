package com.nt118.petcare.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.nt118.petcare.R;
import com.nt118.petcare.data.model.AuthModels;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityRegisterBinding;

public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding b;
    private AuthViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        vm = new ViewModelProvider(this).get(AuthViewModel.class);
        b.btnRegister.setOnClickListener(v -> doRegister());
    }

    private void doRegister() {
        String name = String.valueOf(b.etName.getText()).trim();
        String email = String.valueOf(b.etEmail.getText()).trim().toLowerCase();
        String phone = String.valueOf(b.etPhone.getText()).trim();
        String password = String.valueOf(b.etPassword.getText());
        String confirm = String.valueOf(b.etConfirm.getText());

        String error = name.isEmpty() ? "Vui lòng nhập họ tên" : AuthViewModel.validateLogin(email, password);
        if (error == null && !password.equals(confirm)) error = "Mật khẩu nhập lại không khớp";
        if (error != null) {
            Snackbar.make(b.getRoot(), error, Snackbar.LENGTH_SHORT).show();
            return;
        }
        String role = b.rgRole.getCheckedRadioButtonId() == R.id.rbClinic ? "clinic" : "user";

        vm.register(new AuthModels.RegisterRequest(email, password, name, phone.isEmpty() ? null : phone, role))
                .observe(this, res -> {
                    boolean loading = res.status == Resource.Status.LOADING;
                    b.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
                    b.btnRegister.setEnabled(!loading);
                    if (res.status == Resource.Status.SUCCESS && res.data != null) {
                        SplashActivity.openHomeFor(this, res.data.user);
                    } else if (res.status == Resource.Status.ERROR) {
                        Snackbar.make(b.getRoot(), res.message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
