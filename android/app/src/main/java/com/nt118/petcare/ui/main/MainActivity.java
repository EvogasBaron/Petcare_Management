package com.nt118.petcare.ui.main;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.nt118.petcare.R;
import com.nt118.petcare.databinding.ActivityMainBinding;
import com.nt118.petcare.ui.account.AccountFragment;
import com.nt118.petcare.ui.appointment.AppointmentsFragment;
import com.nt118.petcare.ui.clinic.ClinicsFragment;
import com.nt118.petcare.ui.home.HomeFragment;
import com.nt118.petcare.ui.pet.PetsFragment;

/**
 * Màn hình chính của người nuôi thú cưng: 1 Activity + 5 Fragment, chuyển bằng BottomNavigationView.
 */
public class MainActivity extends AppCompatActivity {
    /** Màn hình khác muốn quay về đây và mở sẵn một tab (vd. Chẩn đoán → tab Phòng khám) */
    public static final String EXTRA_TAB = "extra_tab";
    private static final String KEY_TAB = "tab";
    private ActivityMainBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        // Khôi phục tab sau khi xoay màn hình
        int tab = savedInstanceState != null ? savedInstanceState.getInt(KEY_TAB, R.id.nav_home) : R.id.nav_home;
        b.bottomNav.setSelectedItemId(tab);
    }

    /** Được gọi khi MainActivity đang mở sẵn mà có Intent mới gửi tới (cờ SINGLE_TOP) */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        int tab = intent.getIntExtra(EXTRA_TAB, 0);
        if (tab != 0) selectTab(tab);
    }

    /** Cho các Fragment khác chuyển tab (vd. trang chủ bấm "Đặt lịch" → tab Phòng khám) */
    public void selectTab(@IdRes int tabId) {
        b.bottomNav.setSelectedItemId(tabId);
    }

    private void showTab(@IdRes int id) {
        Fragment f;
        String title;
        if (id == R.id.nav_pets) { f = new PetsFragment(); title = getString(R.string.tab_pets); }
        else if (id == R.id.nav_clinics) { f = new ClinicsFragment(); title = getString(R.string.tab_clinics); }
        else if (id == R.id.nav_appointments) { f = new AppointmentsFragment(); title = getString(R.string.tab_appointments); }
        else if (id == R.id.nav_account) { f = new AccountFragment(); title = getString(R.string.tab_account); }
        else { f = new HomeFragment(); title = getString(R.string.app_name); }

        setTitle(title);
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.container, f)
                .commit();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, b.bottomNav.getSelectedItemId());
    }
}
