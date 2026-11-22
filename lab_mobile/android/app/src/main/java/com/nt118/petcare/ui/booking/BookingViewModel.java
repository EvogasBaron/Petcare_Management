package com.nt118.petcare.ui.booking;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.data.model.Slot;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.util.DateUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Trạng thái màn đặt lịch (★1). Giữ lựa chọn của người dùng qua xoay màn hình.
 *
 * Idempotency-Key: sinh 1 UUID cho mỗi "lựa chọn" (pet + dịch vụ + bác sĩ + slot).
 * Nếu người dùng bấm xác nhận 2 lần hoặc mạng chập chờn khiến request bị gửi lại,
 * server nhận cùng key → trả lại lịch đã tạo, KHÔNG tạo thêm lịch mới.
 */
public class BookingViewModel extends ViewModel {
    public static final int DAYS_AHEAD = 14;

    public long clinicId;
    public final MutableLiveData<Resource<Clinic>> clinic = new MutableLiveData<>();
    public final MutableLiveData<Resource<List<Pet>>> pets = new MutableLiveData<>();
    public final MutableLiveData<Resource<Slot.Response>> slots = new MutableLiveData<>();

    public Pet selectedPet;
    public Clinic.Service selectedService;
    public Clinic.Doctor selectedDoctor; // null = bác sĩ bất kỳ
    public LocalDate selectedDate = DateUtils.today();
    public Slot selectedSlot;
    private String idempotencyKey;

    private boolean initialized;

    public void init(long clinicId) {
        if (initialized) return;
        initialized = true;
        this.clinicId = clinicId;
        ApiCaller.into(ApiClient.api().getClinic(clinicId), clinic);
        ApiCaller.into(ApiClient.api().getPets(), pets);
    }

    /** 14 ngày tới, bắt đầu từ hôm nay */
    public List<LocalDate> upcomingDates() {
        List<LocalDate> days = new ArrayList<>();
        LocalDate today = DateUtils.today();
        for (int i = 0; i < DAYS_AHEAD; i++) days.add(today.plusDays(i));
        return days;
    }

    /** Gọi lại mỗi khi đổi dịch vụ / bác sĩ / ngày */
    public void loadSlots() {
        selectedSlot = null;
        idempotencyKey = null;
        if (selectedService == null) return;
        ApiCaller.into(ApiClient.api().getSlots(clinicId, selectedService.id,
                selectedDoctor == null ? null : selectedDoctor.id, selectedDate.toString()), slots);
    }

    public void selectSlot(Slot slot) {
        if (selectedSlot != slot) idempotencyKey = null; // đổi lựa chọn → key mới
        selectedSlot = slot;
    }

    public boolean canSubmit() {
        return selectedPet != null && selectedService != null && selectedSlot != null;
    }

    public LiveData<Resource<Appointment>> submit(String note) {
        if (idempotencyKey == null) idempotencyKey = UUID.randomUUID().toString();
        Appointment.CreateRequest req = new Appointment.CreateRequest();
        req.petId = selectedPet.id;
        req.clinicId = clinicId;
        req.serviceId = selectedService.id;
        req.doctorId = selectedDoctor == null ? null : selectedDoctor.id;
        req.startAt = selectedSlot.startAt;
        req.note = note == null || note.trim().isEmpty() ? null : note.trim();
        return ApiCaller.call(ApiClient.api().createAppointment(idempotencyKey, req));
    }
}
