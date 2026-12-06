package com.nt118.petcare.ui.diagnosis;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.nt118.petcare.R;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityDiagnosisBinding;
import com.nt118.petcare.databinding.ItemPredictionBinding;
import com.nt118.petcare.diagnosis.DiagnosisResult;
import com.nt118.petcare.diagnosis.DiagnosisResult.Prediction;
import com.nt118.petcare.diagnosis.DiagnosisResult.Urgency;
import com.nt118.petcare.diagnosis.SymptomDataset;
import com.nt118.petcare.ui.main.MainActivity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ★2 – Chẩn đoán sơ bộ: chọn loài + triệu chứng → 3 bệnh có khả năng nhất, mức khẩn cấp,
 * nút đặt lịch khám. Chạy hoàn toàn trên máy, không cần mạng.
 */
public class DiagnosisActivity extends AppCompatActivity {
    private ActivityDiagnosisBinding b;
    private DiagnosisViewModel vm;
    private final List<Chip> chips = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityDiagnosisBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        vm = new ViewModelProvider(this).get(DiagnosisViewModel.class);

        // Đặt trạng thái trước rồi mới gắn listener, để việc khôi phục không bị coi là người dùng bấm
        b.toggleSpecies.check("cat".equals(vm.species) ? R.id.btnCat : R.id.btnDog);
        b.toggleSpecies.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            vm.species = checkedId == R.id.btnCat ? "cat" : "dog";
            vm.clearResult();
        });

        b.btnDiagnose.setOnClickListener(v -> vm.diagnose());
        b.btnClear.setOnClickListener(v -> {
            vm.selected.clear();
            for (Chip c : chips) c.setChecked(false);
            vm.clearResult();
            updateSelectedCount();
        });
        b.btnBookNow.setOnClickListener(v -> openClinics());

        vm.dataset.observe(this, res -> {
            b.tvError.setVisibility(res.status == Resource.Status.ERROR ? View.VISIBLE : View.GONE);
            if (res.status == Resource.Status.ERROR) b.tvError.setText(res.message);
            if (res.status == Resource.Status.SUCCESS && res.data != null) buildSymptomChips(res.data);
        });
        vm.result.observe(this, this::showResult);
        updateSelectedCount();
    }

    /** Dựng giao diện từ dữ liệu: mỗi nhóm (Tiêu hóa, Hô hấp...) một tiêu đề + một ChipGroup */
    private void buildSymptomChips(SymptomDataset ds) {
        b.symptomContainer.removeAllViews();
        chips.clear();

        // LinkedHashMap giữ đúng thứ tự nhóm như trong file dữ liệu
        Map<String, List<SymptomDataset.Symptom>> groups = new LinkedHashMap<>();
        for (SymptomDataset.Symptom s : ds.symptoms) {
            String g = s.group == null ? "Khác" : s.group;
            if (!groups.containsKey(g)) groups.put(g, new ArrayList<>());
            groups.get(g).add(s);
        }

        LayoutInflater inflater = getLayoutInflater();
        for (Map.Entry<String, List<SymptomDataset.Symptom>> e : groups.entrySet()) {
            TextView title = new TextView(this);
            title.setTextAppearance(R.style.TextAppearance_PetCare_Section);
            title.setText(e.getKey());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(16);
            b.symptomContainer.addView(title, lp);

            ChipGroup group = new ChipGroup(this);
            for (SymptomDataset.Symptom s : e.getValue()) {
                Chip chip = (Chip) inflater.inflate(R.layout.item_symptom_chip, group, false);
                chip.setText(s.redFlag ? "⚠ " + s.name : s.name);
                chip.setChecked(vm.selected.contains(s.id)); // khôi phục sau khi xoay màn hình
                chip.setOnCheckedChangeListener((view, checked) -> {
                    if (checked) vm.selected.add(s.id);
                    else vm.selected.remove(s.id);
                    vm.clearResult();
                    updateSelectedCount();
                });
                chips.add(chip);
                group.addView(chip);
            }
            b.symptomContainer.addView(group);
        }
    }

    private void updateSelectedCount() {
        int n = vm.selected.size();
        b.tvSelected.setText(n == 0 ? getString(R.string.diagnosis_pick_hint)
                : getString(R.string.diagnosis_selected_count, n));
        b.btnDiagnose.setEnabled(n > 0);
        b.btnClear.setEnabled(n > 0);
    }

    private void showResult(DiagnosisResult r) {
        if (r == null) {
            b.resultBox.setVisibility(View.GONE);
            return;
        }
        b.resultBox.setVisibility(View.VISIBLE);

        b.cardUrgency.setCardBackgroundColor(ContextCompat.getColor(this, urgencyColor(r.urgency)));
        b.tvUrgency.setText(r.urgency.label);
        b.tvUrgencyDetail.setText(r.redFlags.isEmpty()
                ? urgencyHint(r.urgency)
                : getString(R.string.diagnosis_red_flags, String.join(", ", r.redFlags)));

        b.predictionContainer.removeAllViews();
        for (Prediction p : r.top) {
            ItemPredictionBinding row = ItemPredictionBinding.inflate(getLayoutInflater(), b.predictionContainer, false);
            int percent = (int) Math.round(p.probability * 100);
            row.tvName.setText(p.disease.name);
            row.tvPercent.setText(percent < 1 ? "<1%" : percent + "%");
            row.progress.setProgress(percent);
            Urgency u = Urgency.of(p.disease.urgency);
            row.tvUrgency.setText(u.label);
            row.tvUrgency.setTextColor(ContextCompat.getColor(this, urgencyColor(u)));
            row.progress.setIndicatorColor(ContextCompat.getColor(this, urgencyColor(u)));
            row.tvAdvice.setText(p.disease.advice);
            b.predictionContainer.addView(row.getRoot());
        }

        // Cuộn xuống để người dùng thấy kết quả ngay
        b.scroll.post(() -> b.scroll.smoothScrollTo(0, b.resultBox.getTop()));
    }

    @ColorRes
    private static int urgencyColor(Urgency u) {
        switch (u) {
            case EMERGENCY: return R.color.status_rejected;
            case VISIT: return R.color.status_pending;
            default: return R.color.status_completed;
        }
    }

    private String urgencyHint(Urgency u) {
        switch (u) {
            case EMERGENCY: return getString(R.string.diagnosis_hint_emergency);
            case VISIT: return getString(R.string.diagnosis_hint_visit);
            default: return getString(R.string.diagnosis_hint_home);
        }
    }

    /** Nối sang ★1: về màn chính, mở tab Phòng khám (đã sắp theo khoảng cách) để đặt lịch */
    private void openClinics() {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra(MainActivity.EXTRA_TAB, R.id.nav_clinics);
        // MainActivity đang nằm dưới màn này: dùng lại nó thay vì tạo cái mới
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
