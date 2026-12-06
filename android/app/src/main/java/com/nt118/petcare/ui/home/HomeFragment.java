package com.nt118.petcare.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;

import com.nt118.petcare.R;
import com.nt118.petcare.data.local.SessionManager;
import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.model.HomeSummary;
import com.nt118.petcare.data.model.User;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.FragmentHomeBinding;
import com.nt118.petcare.ui.common.Rows;
import com.nt118.petcare.ui.diagnosis.DiagnosisActivity;
import com.nt118.petcare.ui.main.MainActivity;
import com.nt118.petcare.ui.pet.PetEditActivity;
import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Format;

import java.time.LocalDate;
import java.time.LocalTime;

/** Trang chủ "Hôm nay": tổng hợp lịch hẹn sắp tới, mũi tiêm cần chú ý, chi tiêu tháng. */
public class HomeFragment extends Fragment {
    private FragmentHomeBinding b;
    private final MutableLiveData<Resource<HomeSummary>> summary = new MutableLiveData<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentHomeBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        User user = SessionManager.get().getUser();
        int hour = LocalTime.now(DateUtils.VN).getHour();
        String hello = hour < 11 ? "Chào buổi sáng" : hour < 18 ? "Chào buổi chiều" : "Chào buổi tối";
        b.tvGreeting.setText(hello + ", " + (user != null ? user.fullName : "") + " 👋");
        LocalDate today = DateUtils.today();
        b.tvDate.setText(DateUtils.shortWeekday(today) + ", " + DateUtils.displayDate(today.toString()));

        b.btnBook.setOnClickListener(v -> ((MainActivity) requireActivity()).selectTab(R.id.nav_clinics));
        b.btnAddPet.setOnClickListener(v -> startActivity(new Intent(requireContext(), PetEditActivity.class)));
        b.btnDiagnose.setOnClickListener(v -> startActivity(new Intent(requireContext(), DiagnosisActivity.class)));
        b.swipe.setOnRefreshListener(this::load);

        summary.observe(getViewLifecycleOwner(), res -> {
            b.swipe.setRefreshing(res.status == Resource.Status.LOADING);
            b.tvError.setVisibility(res.status == Resource.Status.ERROR ? View.VISIBLE : View.GONE);
            if (res.status == Resource.Status.ERROR) b.tvError.setText(res.message);
            if (res.status == Resource.Status.SUCCESS && res.data != null) bind(res.data);
        });
    }

    private void bind(HomeSummary s) {
        b.tvPetCount.setText(String.valueOf(s.pets.size()));
        b.tvApptCount.setText(String.valueOf(s.upcomingAppointments.size()));
        b.tvSpending.setText(Format.money(s.monthSpending));

        b.upcomingContainer.removeAllViews();
        if (s.upcomingAppointments.isEmpty()) {
            Rows.add(b.upcomingContainer, "Chưa có lịch hẹn", "Bấm \"Đặt lịch khám\" để tìm phòng khám gần bạn", null);
        }
        for (Appointment a : s.upcomingAppointments) {
            Rows.add(b.upcomingContainer,
                    DateUtils.dateTime(a.startAt),
                    Format.speciesEmoji(a.petSpecies) + " " + a.petName + " · " + a.serviceName + "\n🏥 " + a.clinicName,
                    Format.statusLabel(a.status))
                    .setOnClickListener(v -> ((MainActivity) requireActivity()).selectTab(R.id.nav_appointments));
        }

        b.vaccineContainer.removeAllViews();
        if (s.vaccinesDue.isEmpty()) {
            Rows.add(b.vaccineContainer, "Không có mũi tiêm nào sắp đến hạn", null, "✅");
        }
        for (HomeSummary.VaccineDue v : s.vaccinesDue) {
            String when = v.daysLeft < 0 ? "Quá hạn " + (-v.daysLeft) + " ngày"
                    : v.daysLeft == 0 ? "Hôm nay" : "Còn " + v.daysLeft + " ngày";
            Rows.add(b.vaccineContainer, v.petName + " · " + v.vaccineName,
                    "Hạn: " + DateUtils.displayDate(v.nextDueOn), (v.daysLeft < 0 ? "⚠ " : "") + when);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ApiCaller.into(ApiClient.api().home(), summary);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
