package com.nt118.petcare.ui.clinic;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityClinicDetailBinding;
import com.nt118.petcare.ui.booking.BookingActivity;
import com.nt118.petcare.ui.common.Rows;
import com.nt118.petcare.util.Format;

import java.util.Locale;

/** Chi tiết phòng khám + Intent ngầm định (gọi điện, mở bản đồ chỉ đường) + nút đặt lịch. */
public class ClinicDetailActivity extends AppCompatActivity {
    public static final String EXTRA_CLINIC_ID = "clinic_id";

    private ActivityClinicDetailBinding b;
    private Clinic clinic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityClinicDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle("Phòng khám");

        long id = getIntent().getLongExtra(EXTRA_CLINIC_ID, -1);
        ApiCaller.call(ApiClient.api().getClinic(id)).observe(this, res -> {
            b.progress.setVisibility(res.status == Resource.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Resource.Status.SUCCESS && res.data != null) show(res.data);
            else if (res.status == Resource.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
                finish();
            }
        });

        b.btnCall.setOnClickListener(v -> {
            if (clinic == null || clinic.phone == null) return;
            // Intent ngầm định: hệ thống mở ứng dụng gọi điện (không cần quyền CALL_PHONE)
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + clinic.phone)));
        });
        b.btnDirections.setOnClickListener(v -> {
            if (clinic == null) return;
            Uri uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)",
                    clinic.lat, clinic.lng, clinic.lat, clinic.lng, Uri.encode(clinic.name)));
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Máy chưa có ứng dụng bản đồ", Toast.LENGTH_SHORT).show();
            }
        });
        b.btnBook.setOnClickListener(v -> startActivity(new Intent(this, BookingActivity.class)
                .putExtra(BookingActivity.EXTRA_CLINIC_ID, clinic.id)
                .putExtra(BookingActivity.EXTRA_CLINIC_NAME, clinic.name)));
    }

    private void show(Clinic c) {
        clinic = c;
        b.content.setVisibility(View.VISIBLE);
        b.tvName.setText(c.name);
        b.tvRating.setText(c.ratingCount > 0
                ? String.format(Locale.US, "⭐ %.1f · %d đánh giá", c.ratingAvg, c.ratingCount)
                : "Chưa có đánh giá");
        b.tvAddress.setText("📍 " + c.address + (c.phone != null ? "\n☎ " + c.phone : ""));
        b.tvDescription.setText(c.description);

        b.servicesContainer.removeAllViews();
        for (Clinic.Service s : c.services) {
            Rows.add(b.servicesContainer, s.name, "⏱ " + s.durationMin + " phút", Format.money(s.price));
        }
        b.doctorsContainer.removeAllViews();
        for (Clinic.Doctor d : c.doctors) {
            Rows.add(b.doctorsContainer, "👩‍⚕️ " + d.name, d.specialty, null);
        }
        b.btnBook.setEnabled(!c.services.isEmpty() && !c.doctors.isEmpty());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
