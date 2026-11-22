package com.nt118.petcare.ui.pet;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.nt118.petcare.R;
import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.databinding.ActivityPetEditBinding;
import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Format;

import java.time.LocalDate;

/** Thêm mới (không có EXTRA_PET) hoặc sửa thú cưng (có EXTRA_PET). */
public class PetEditActivity extends AppCompatActivity {
    public static final String EXTRA_PET = "pet";

    private ActivityPetEditBinding b;
    private PetsViewModel vm;
    private Pet editing;
    private String birthDate; // yyyy-MM-dd

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityPetEditBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        vm = new ViewModelProvider(this).get(PetsViewModel.class);

        editing = (Pet) getIntent().getSerializableExtra(EXTRA_PET);
        setTitle(editing == null ? R.string.add_pet : R.string.edit_pet);
        if (editing != null) fill(editing);

        b.cgSpecies.setOnCheckedStateChangeListener((g, ids) ->
                b.tvAvatar.setText(Format.speciesEmoji(selectedSpecies())));
        b.etBirth.setOnClickListener(v -> pickBirthDate());
        b.btnSave.setOnClickListener(v -> save());
    }

    private void fill(Pet p) {
        b.etName.setText(p.name);
        b.etBreed.setText(p.breed);
        b.etNote.setText(p.note);
        b.tvAvatar.setText(Format.speciesEmoji(p.species));
        b.cgSpecies.check("cat".equals(p.species) ? R.id.chipCat : "other".equals(p.species) ? R.id.chipOther : R.id.chipDog);
        b.cgGender.check("male".equals(p.gender) ? R.id.chipMale : "female".equals(p.gender) ? R.id.chipFemale : R.id.chipUnknown);
        birthDate = p.birthDate;
        b.etBirth.setText(DateUtils.displayDate(p.birthDate));
    }

    private String selectedSpecies() {
        int id = b.cgSpecies.getCheckedChipId();
        return id == R.id.chipCat ? "cat" : id == R.id.chipOther ? "other" : "dog";
    }

    private String selectedGender() {
        int id = b.cgGender.getCheckedChipId();
        return id == R.id.chipMale ? "male" : id == R.id.chipFemale ? "female" : "unknown";
    }

    private void pickBirthDate() {
        LocalDate init = birthDate != null ? LocalDate.parse(birthDate) : DateUtils.today().minusYears(1);
        DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, d) -> {
            LocalDate picked = LocalDate.of(y, m + 1, d);
            birthDate = picked.toString();
            b.etBirth.setText(DateUtils.displayDate(birthDate));
        }, init.getYear(), init.getMonthValue() - 1, init.getDayOfMonth());
        dlg.getDatePicker().setMaxDate(System.currentTimeMillis()); // không chọn ngày tương lai
        dlg.show();
    }

    private void save() {
        String name = String.valueOf(b.etName.getText()).trim();
        if (name.isEmpty()) {
            b.etName.setError("Vui lòng nhập tên");
            return;
        }
        Pet.Request req = new Pet.Request();
        req.name = name;
        req.species = selectedSpecies();
        req.gender = selectedGender();
        String breed = String.valueOf(b.etBreed.getText()).trim();
        req.breed = breed.isEmpty() ? null : breed;
        String note = String.valueOf(b.etNote.getText()).trim();
        req.note = note.isEmpty() ? null : note;
        req.birthDate = birthDate;

        vm.save(editing == null ? null : editing.id, req).observe(this, res -> {
            boolean loading = res.status == Resource.Status.LOADING;
            b.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            b.btnSave.setEnabled(!loading);
            if (res.status == Resource.Status.SUCCESS) {
                Toast.makeText(this, "Đã lưu " + name, Toast.LENGTH_SHORT).show();
                finish();
            } else if (res.status == Resource.Status.ERROR) {
                Snackbar.make(b.getRoot(), res.message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xóa " + editing.name + "?")
                .setMessage("Toàn bộ sổ tiêm, cân nặng và nhật ký của thú cưng này sẽ bị xóa.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(R.string.delete, (d, w) -> vm.delete(editing.id).observe(this, res -> {
                    if (res.status == Resource.Status.SUCCESS) finish();
                    else if (res.status == Resource.Status.ERROR) {
                        Snackbar.make(b.getRoot(), res.message, Snackbar.LENGTH_LONG).show();
                    }
                }))
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (editing != null) getMenuInflater().inflate(R.menu.menu_pet_edit, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
