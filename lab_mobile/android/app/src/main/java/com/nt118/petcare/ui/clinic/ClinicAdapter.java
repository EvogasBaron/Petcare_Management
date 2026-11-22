package com.nt118.petcare.ui.clinic;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.databinding.ItemClinicBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ClinicAdapter extends RecyclerView.Adapter<ClinicAdapter.VH> {
    public interface OnClinicClick { void onClick(Clinic clinic); }

    private final List<Clinic> items = new ArrayList<>();
    private final OnClinicClick listener;

    public ClinicAdapter(OnClinicClick listener) {
        this.listener = listener;
    }

    public void submit(List<Clinic> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemClinicBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Clinic c = items.get(position);
        h.b.tvName.setText(c.name);
        h.b.tvAddress.setText(c.address);
        h.b.tvMeta.setText(c.ratingCount > 0
                ? String.format(Locale.US, "⭐ %.1f (%d đánh giá)", c.ratingAvg, c.ratingCount)
                : "Chưa có đánh giá");
        if (c.distanceKm != null) {
            h.b.tvDistance.setVisibility(View.VISIBLE);
            h.b.tvDistance.setText(String.format(Locale.US, "%.1f km", c.distanceKm));
        } else {
            h.b.tvDistance.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemClinicBinding b;

        VH(ItemClinicBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
