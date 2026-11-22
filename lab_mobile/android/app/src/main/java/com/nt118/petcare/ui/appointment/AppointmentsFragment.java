package com.nt118.petcare.ui.appointment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nt118.petcare.R;
import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.FragmentListBinding;

import java.util.List;

/** Lịch hẹn của tôi: tab "Sắp tới" / "Lịch sử". */
public class AppointmentsFragment extends Fragment {
    private FragmentListBinding b;
    private AppointmentAdapter adapter;
    private final MutableLiveData<Resource<List<Appointment>>> data = new MutableLiveData<>();
    private String scope = "upcoming";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentListBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        adapter = new AppointmentAdapter(false, (a, target) ->
                StatusActions.run((AppCompatActivity) requireActivity(), a, target, this::load));
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(adapter);

        b.header.setVisibility(View.VISIBLE);
        b.toggle.setVisibility(View.VISIBLE);
        b.btnToggle1.setText("Sắp tới");
        b.btnToggle2.setText("Lịch sử");
        b.toggle.check(R.id.btnToggle1);
        b.toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            scope = checkedId == R.id.btnToggle1 ? "upcoming" : "past";
            load();
        });
        b.swipe.setOnRefreshListener(this::load);

        data.observe(getViewLifecycleOwner(), res -> {
            b.swipe.setRefreshing(res.status == Resource.Status.LOADING);
            if (res.status == Resource.Status.SUCCESS) {
                adapter.submit(res.data);
                b.tvEmpty.setText(R.string.empty_appointments);
                b.tvEmpty.setVisibility(res.data == null || res.data.isEmpty() ? View.VISIBLE : View.GONE);
            } else if (res.status == Resource.Status.ERROR) {
                b.tvEmpty.setText(res.message);
                b.tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ApiCaller.into(ApiClient.api().myAppointments(scope), data);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
