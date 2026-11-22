package com.nt118.petcare.ui.account;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nt118.petcare.BuildConfig;
import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.model.User;
import com.nt118.petcare.databinding.FragmentAccountBinding;
import com.nt118.petcare.ui.auth.LoginActivity;
import com.nt118.petcare.ui.common.Rows;

public class AccountFragment extends Fragment {
    private FragmentAccountBinding b;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentAccountBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        User u = SessionManager.get().getUser();
        if (u != null) {
            b.tvAvatar.setText(u.fullName == null || u.fullName.isEmpty() ? "?" : u.fullName.substring(0, 1).toUpperCase());
            b.tvName.setText(u.fullName);
            b.tvRole.setText(u.isClinic() ? "Phòng khám thú y" : u.isAdmin() ? "Quản trị viên" : "Người nuôi thú cưng");
            Rows.add(b.infoContainer, "Email", u.email, null);
            Rows.add(b.infoContainer, "Số điện thoại", u.phone == null ? "Chưa cập nhật" : u.phone, null);
        }
        Rows.add(b.infoContainer, "Phiên bản", BuildConfig.VERSION_NAME, null);
        Rows.add(b.infoContainer, "Máy chủ", BuildConfig.API_BASE_URL, null);

        b.btnLogout.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng xuất?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất", (d, w) -> logout(requireActivity()))
                .show());
    }

    public static void logout(android.app.Activity activity) {
        SessionManager.get().clear();
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
