package com.nt118.petcare.ui.partner;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nt118.petcare.R;
import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.FragmentListBinding;
import com.nt118.petcare.ui.account.AccountFragment;
import com.nt118.petcare.ui.appointment.AppointmentAdapter;
import com.nt118.petcare.ui.appointment.StatusActions;
import com.nt118.petcare.util.DateUtils;

import java.time.LocalDate;
import java.util.List;

/**
 * Màn hình của PHÒNG KHÁM: lịch hẹn theo ngày, lọc "Chờ xác nhận" / "Tất cả",
 * thao tác Xác nhận / Từ chối / Hoàn thành / Hủy.
 * (Giai đoạn giữa kỳ: chưa có quản lý bác sĩ, dịch vụ, thống kê – API đã sẵn sàng ở back-end.)
 */
public class ClinicMainActivity extends AppCompatActivity {
    private FragmentListBinding b;
    private AppointmentAdapter adapter;
    private final MutableLiveData<Resource<List<Appointment>>> data = new MutableLiveData<>();
    private LocalDate date = DateUtils.today();
    private boolean pendingOnly = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = FragmentListBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (SessionManager.get().getUser() != null && SessionManager.get().getUser().clinicId == null) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Chưa có hồ sơ phòng khám")
                    .setMessage("Tài khoản của bạn chưa tạo hồ sơ phòng khám. Chức năng tạo hồ sơ sẽ có ở bản tiếp theo.")
                    .setPositiveButton("OK", null)
                    .show();
        }

        adapter = new AppointmentAdapter(true, (a, target) -> StatusActions.run(this, a, target, this::load));
        b.recycler.setLayoutManager(new LinearLayoutManager(this));
        b.recycler.setAdapter(adapter);

        b.header.setVisibility(View.VISIBLE);
        b.toggle.setVisibility(View.VISIBLE);
        b.tvInfo.setVisibility(View.VISIBLE);
        b.btnToggle1.setText("Tất cả");
        b.btnToggle2.setText("Chờ xác nhận");
        b.toggle.check(R.id.btnToggle1);
        b.toggle.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            pendingOnly = id == R.id.btnToggle2;
            load();
        });
        b.swipe.setOnRefreshListener(this::load);

        data.observe(this, res -> {
            b.swipe.setRefreshing(res.status == Resource.Status.LOADING);
            if (res.status == Resource.Status.SUCCESS) {
                adapter.submit(res.data);
                int n = res.data == null ? 0 : res.data.size();
                b.tvInfo.setText(DateUtils.shortWeekday(date) + ", " + DateUtils.displayDate(date.toString())
                        + " · " + n + " lịch hẹn");
                b.tvEmpty.setText("Không có lịch hẹn trong ngày này");
                b.tvEmpty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
            } else if (res.status == Resource.Status.ERROR) {
                b.tvEmpty.setText(res.message);
                b.tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        setTitle("Lịch hẹn – " + DateUtils.displayDate(date.toString()));
        ApiCaller.into(ApiClient.api().clinicAppointments(date.toString(), pendingOnly ? "PENDING" : null), data);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_clinic, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_pick_date) {
            new DatePickerDialog(this, (v, y, m, d) -> {
                date = LocalDate.of(y, m + 1, d);
                load();
            }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
            return true;
        }
        if (item.getItemId() == R.id.action_logout) {
            AccountFragment.logout(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
