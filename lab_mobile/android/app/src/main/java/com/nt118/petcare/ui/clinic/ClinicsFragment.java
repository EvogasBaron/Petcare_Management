package com.nt118.petcare.ui.clinic;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.FragmentListBinding;
import com.nt118.petcare.util.Haversine;

import java.util.List;
import java.util.Locale;

/**
 * Tìm phòng khám gần nhất.
 *  1. Xin quyền vị trí lúc chạy (runtime permission – Android 6+)
 *  2. Lấy vị trí gần nhất từ LocationManager (GPS / mạng)
 *  3. Gửi lat/lng lên server → server lọc bounding box + xếp hạng Haversine
 */
public class ClinicsFragment extends Fragment {
    private static final double RADIUS_KM = 20;
    /** Xa hơn khoảng này so với trung tâm TP.HCM thì coi như ngoài vùng phục vụ */
    private static final double SERVICE_AREA_KM = 80;

    private FragmentListBinding b;
    private ClinicAdapter adapter;
    private final MutableLiveData<Resource<List<Clinic>>> clinics = new MutableLiveData<>();
    private double lat = Haversine.HCM_LAT;
    private double lng = Haversine.HCM_LNG;
    private String locationNote = "";

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                resolveLocation(granted);
                search();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentListBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        adapter = new ClinicAdapter(c -> startActivity(new Intent(requireContext(), ClinicDetailActivity.class)
                .putExtra(ClinicDetailActivity.EXTRA_CLINIC_ID, c.id)));
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(adapter);

        b.header.setVisibility(View.VISIBLE);
        b.searchLayout.setVisibility(View.VISIBLE);
        b.tvInfo.setVisibility(View.VISIBLE);
        b.etSearch.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search();
                return true;
            }
            return false;
        });
        b.swipe.setOnRefreshListener(this::search);

        clinics.observe(getViewLifecycleOwner(), res -> {
            b.swipe.setRefreshing(res.status == Resource.Status.LOADING);
            if (res.status == Resource.Status.SUCCESS) {
                adapter.submit(res.data);
                int n = res.data == null ? 0 : res.data.size();
                b.tvInfo.setText(String.format(Locale.US, "%d phòng khám trong bán kính %.0f km%s", n, RADIUS_KM, locationNote));
                b.tvEmpty.setText("Không tìm thấy phòng khám phù hợp");
                b.tvEmpty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
            } else if (res.status == Resource.Status.ERROR) {
                b.tvEmpty.setText(res.message);
                b.tvEmpty.setVisibility(View.VISIBLE);
            }
        });

        if (hasLocationPermission()) {
            resolveLocation(true);
            search();
        } else {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private boolean hasLocationPermission() {
        Context ctx = requireContext();
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // đã kiểm tra quyền trước khi gọi
    private void resolveLocation(boolean granted) {
        lat = Haversine.HCM_LAT;
        lng = Haversine.HCM_LNG;
        if (!granted) {
            locationNote = " · chưa cấp quyền vị trí, đang dùng trung tâm TP.HCM";
            return;
        }
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        Location best = null;
        for (String provider : lm.getProviders(true)) {
            Location l = lm.getLastKnownLocation(provider);
            if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
        }
        if (best == null) {
            locationNote = " · chưa có vị trí, đang dùng trung tâm TP.HCM";
        } else if (Haversine.distanceKm(best.getLatitude(), best.getLongitude(), Haversine.HCM_LAT, Haversine.HCM_LNG) > SERVICE_AREA_KM) {
            locationNote = " · bạn ở ngoài TP.HCM, đang dùng trung tâm TP.HCM";
        } else {
            lat = best.getLatitude();
            lng = best.getLongitude();
            locationNote = " · quanh vị trí của bạn";
        }
    }

    private void search() {
        String q = b == null ? "" : String.valueOf(b.etSearch.getText()).trim();
        ApiCaller.into(ApiClient.api().searchClinics(lat, lng, RADIUS_KM, q.isEmpty() ? null : q), clinics);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
