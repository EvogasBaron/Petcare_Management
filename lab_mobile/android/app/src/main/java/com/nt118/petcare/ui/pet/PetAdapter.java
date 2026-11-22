package com.nt118.petcare.ui.pet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.databinding.ItemPetBinding;
import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Format;

import java.util.ArrayList;
import java.util.List;

public class PetAdapter extends RecyclerView.Adapter<PetAdapter.VH> {
    public interface OnPetClick { void onClick(Pet pet); }

    private final List<Pet> items = new ArrayList<>();
    private final OnPetClick listener;

    public PetAdapter(OnPetClick listener) {
        this.listener = listener;
    }

    public void submit(List<Pet> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemPetBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Pet p = items.get(position);
        h.b.tvAvatar.setText(Format.speciesEmoji(p.species));
        h.b.tvName.setText(p.name);

        StringBuilder info = new StringBuilder(Format.species(p.species));
        if (p.breed != null && !p.breed.isEmpty()) info.append(" · ").append(p.breed);
        info.append(" · ").append(Format.gender(p.gender));
        String age = DateUtils.age(p.birthDate, DateUtils.today());
        if (!age.isEmpty()) info.append(" · ").append(age);
        h.b.tvInfo.setText(info);

        StringBuilder extra = new StringBuilder();
        if (p.latestWeightKg != null) extra.append("⚖ ").append(p.latestWeightKg).append(" kg   ");
        if (p.nextVaccineDueOn != null) extra.append("💉 Tiêm tiếp: ").append(DateUtils.displayDate(p.nextVaccineDueOn));
        h.b.tvExtra.setText(extra.toString().trim());
        h.b.tvExtra.setVisibility(extra.length() == 0 ? View.GONE : View.VISIBLE);

        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemPetBinding b;

        VH(ItemPetBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
