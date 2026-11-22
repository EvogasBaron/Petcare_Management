package com.nt118.petcare.ui.booking;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.nt118.petcare.R;
import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.data.model.Slot;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityBookingBinding;
import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Format;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ★1 ĐẶT LỊCH KHÁM – giao diện.
 * Luồng: chọn thú cưng → dịch vụ → bác sĩ (hoặc bất kỳ) → ngày → khung giờ trống → xác nhận.
 * Khung giờ trống do server sinh (thuật toán merge/subtract interval).
 * Nếu 2 người cùng đặt 1 slot, server trả 409 → app báo và tải lại slot.
 */
public class BookingActivity extends AppCompatActivity {
    public static final String EXTRA_CLINIC_ID = "clinic_id";
    public static final String EXTRA_CLINIC_NAME = "clinic_name";

    private ActivityBookingBinding b;
    private BookingViewModel vm;
    private ChoiceAdapter<LocalDate> dateAdapter;
    private ChoiceAdapter<Slot> slotAdapter;
    private boolean submitting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityBookingBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        b.tvClinic.setText("🏥 " + getIntent().getStringExtra(EXTRA_CLINIC_NAME));

        vm = new ViewModelProvider(this).get(BookingViewModel.class);
        vm.init(getIntent().getLongExtra(EXTRA_CLINIC_ID, -1));

        setupDates();
        setupSlots();
        observe();
        b.btnConfirm.setOnClickListener(v -> confirm());
    }

    // ------------------------------------------------------------------ setup

    private void setupDates() {
        dateAdapter = new ChoiceAdapter<>(
                d -> d.equals(DateUtils.today()) ? "Hôm nay" : DateUtils.shortWeekday(d),
                d -> String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue()),
                false,
                (d, pos) -> {
                    vm.selectedDate = d;
                    vm.loadSlots();
                    updateSummary();
                });
        b.rvDates.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        b.rvDates.setAdapter(dateAdapter);
        List<LocalDate> dates = vm.upcomingDates();
        dateAdapter.submit(dates, dates.indexOf(vm.selectedDate));
    }

    private void setupSlots() {
        slotAdapter = new ChoiceAdapter<>(null, s -> DateUtils.time(s.startAt), true, (s, pos) -> {
            vm.selectSlot(s);
            updateSummary();
        });
        b.rvSlots.setLayoutManager(new GridLayoutManager(this, 4));
        b.rvSlots.setAdapter(slotAdapter);
    }

    private void observe() {
        vm.clinic.observe(this, res -> {
            if (res.status == Resource.Status.SUCCESS && res.data != null) bindClinic(res.data);
            else if (res.status == Resource.Status.ERROR) showError(res.message);
        });

        vm.pets.observe(this, res -> {
            if (res.status != Resource.Status.SUCCESS || res.data == null) return;
            List<Pet> pets = res.data;
            b.tvNoPet.setVisibility(pets.isEmpty() ? View.VISIBLE : View.GONE);
            List<String> names = new ArrayList<>();
            for (Pet p : pets) names.add(Format.speciesEmoji(p.species) + "  " + p.name);
            b.spPet.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
            b.spPet.setOnItemSelectedListener(new SimpleItemSelected(pos -> {
                vm.selectedPet = pets.get(pos);
                updateSummary();
            }));
            if (vm.selectedPet != null) {
                for (int i = 0; i < pets.size(); i++) if (pets.get(i).id == vm.selectedPet.id) b.spPet.setSelection(i);
            }
        });

        vm.slots.observe(this, res -> {
            b.progressSlots.setVisibility(res.status == Resource.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Resource.Status.SUCCESS && res.data != null) {
                List<Slot> list = res.data.slots;
                slotAdapter.submit(list, list.indexOf(vm.selectedSlot)); // giữ lựa chọn khi xoay màn hình
                b.tvSlotsInfo.setText(list.isEmpty()
                        ? getString(R.string.empty_slots)
                        : list.size() + " khung giờ · mỗi lượt " + res.data.durationMin + " phút");
            } else if (res.status == Resource.Status.ERROR) {
                slotAdapter.submit(null, -1);
                b.tvSlotsInfo.setText(res.message);
            }
            updateSummary();
        });
    }

    private void bindClinic(Clinic c) {
        // Dịch vụ: RadioButton tạo động
        b.rgService.removeAllViews();
        for (Clinic.Service s : c.services) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(s.name + "  ·  " + Format.money(s.price) + "  ·  " + s.durationMin + "′");
            rb.setTag(s);
            b.rgService.addView(rb);
            if (vm.selectedService != null && vm.selectedService.id == s.id) rb.setChecked(true);
        }
        b.rgService.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton rb = group.findViewById(checkedId);
            if (rb == null) return;
            vm.selectedService = (Clinic.Service) rb.getTag();
            vm.loadSlots();
            updateSummary();
        });
        if (vm.selectedService == null && b.rgService.getChildCount() > 0) {
            ((RadioButton) b.rgService.getChildAt(0)).setChecked(true); // chọn sẵn dịch vụ đầu tiên
        }

        // Bác sĩ: mục đầu tiên là "bất kỳ"
        List<String> doctorNames = new ArrayList<>();
        doctorNames.add(getString(R.string.any_doctor));
        for (Clinic.Doctor d : c.doctors) doctorNames.add(d.name + (d.specialty != null ? " – " + d.specialty : ""));
        b.spDoctor.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, doctorNames));
        int doctorIndex = 0;
        if (vm.selectedDoctor != null) {
            for (int i = 0; i < c.doctors.size(); i++) if (c.doctors.get(i).id == vm.selectedDoctor.id) doctorIndex = i + 1;
        }
        b.spDoctor.setSelection(doctorIndex, false);
        b.spDoctor.setOnItemSelectedListener(new SimpleItemSelected(pos -> {
            Clinic.Doctor picked = pos == 0 ? null : c.doctors.get(pos - 1);
            if (picked == vm.selectedDoctor) return;
            vm.selectedDoctor = picked;
            vm.loadSlots();
            updateSummary();
        }));
    }

    // ------------------------------------------------------------------ actions

    private void updateSummary() {
        StringBuilder s = new StringBuilder();
        if (vm.selectedService != null) s.append(vm.selectedService.name).append(" · ").append(Format.money(vm.selectedService.price));
        if (vm.selectedSlot != null) {
            s.append("\n🕒 ").append(DateUtils.dateTime(vm.selectedSlot.startAt));
            if (vm.selectedDoctor == null && vm.selectedSlot.doctors != null) {
                s.append(" · ").append(vm.selectedSlot.doctors.size()).append(" bác sĩ đang rảnh");
            }
        }
        b.tvSummary.setText(s.length() == 0 ? "Chọn dịch vụ và khung giờ" : s);
        b.btnConfirm.setEnabled(vm.canSubmit() && !submitting);
    }

    private void confirm() {
        if (!vm.canSubmit()) return;
        String doctor = vm.selectedDoctor != null ? vm.selectedDoctor.name : "Hệ thống tự phân công";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận đặt lịch")
                .setMessage("Thú cưng: " + vm.selectedPet.name
                        + "\nDịch vụ: " + vm.selectedService.name
                        + "\nBác sĩ: " + doctor
                        + "\nThời gian: " + DateUtils.dateTime(vm.selectedSlot.startAt)
                        + "\nChi phí dự kiến: " + Format.money(vm.selectedService.price))
                .setNegativeButton("Quay lại", null)
                .setPositiveButton("Đặt lịch", (d, w) -> submit())
                .show();
    }

    private void submit() {
        submitting = true;
        updateSummary();
        vm.submit(String.valueOf(b.etNote.getText())).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) return;
            submitting = false;
            if (res.status == Resource.Status.SUCCESS && res.data != null) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle("🎉 Đặt lịch thành công")
                        .setMessage("Mã lịch hẹn #" + res.data.id + "\nBác sĩ: " + res.data.doctorName
                                + "\nThời gian: " + DateUtils.dateTime(res.data.startAt)
                                + "\n\nVui lòng chờ phòng khám xác nhận. Bạn có thể theo dõi ở tab Lịch hẹn.")
                        .setCancelable(false)
                        .setPositiveButton("OK", (d, w) -> finish())
                        .show();
            } else if (res.code == 409) {
                // Slot vừa bị người khác đặt (ràng buộc EXCLUDE trên CSDL chặn lại) → tải lại slot
                showError(res.message);
                vm.loadSlots();
            } else {
                showError(res.message);
            }
            updateSummary();
        });
    }

    private void showError(String msg) {
        Snackbar.make(b.getRoot(), msg == null ? getString(R.string.network_error) : msg, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    /** Rút gọn OnItemSelectedListener chỉ còn 1 hàm */
    static class SimpleItemSelected implements AdapterView.OnItemSelectedListener {
        interface OnPos { void on(int position); }

        private final OnPos onPos;

        SimpleItemSelected(OnPos onPos) {
            this.onPos = onPos;
        }

        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            onPos.on(position);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {}
    }
}
