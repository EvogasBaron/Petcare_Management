package com.nt118.petcare.ui.booking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.nt118.petcare.R;
import com.nt118.petcare.databinding.ItemChoiceBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter cho danh sách chọn một (ngày, khung giờ). Dùng generic để tái sử dụng.
 * labelTop/labelMain quyết định chữ hiển thị cho từng phần tử.
 */
public class ChoiceAdapter<T> extends RecyclerView.Adapter<ChoiceAdapter.VH> {
    public interface Labeler<T> { String label(T item); }
    public interface OnSelect<T> { void onSelect(T item, int position); }

    private final List<T> items = new ArrayList<>();
    private final Labeler<T> labelTop;
    private final Labeler<T> labelMain;
    private final OnSelect<T> onSelect;
    private final boolean fillWidth;
    private int selected = RecyclerView.NO_POSITION;

    public ChoiceAdapter(Labeler<T> labelTop, Labeler<T> labelMain, boolean fillWidth, OnSelect<T> onSelect) {
        this.labelTop = labelTop;
        this.labelMain = labelMain;
        this.fillWidth = fillWidth;
        this.onSelect = onSelect;
    }

    public void submit(List<T> data, int selectedPosition) {
        items.clear();
        if (data != null) items.addAll(data);
        selected = selectedPosition;
        notifyDataSetChanged();
    }

    public T getSelected() {
        return selected >= 0 && selected < items.size() ? items.get(selected) : null;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChoiceBinding b = ItemChoiceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        if (fillWidth) b.getRoot().getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        T item = items.get(position);
        String top = labelTop == null ? null : labelTop.label(item);
        h.b.tvTop.setText(top);
        h.b.tvTop.setVisibility(top == null ? View.GONE : View.VISIBLE);
        h.b.tvMain.setText(labelMain.label(item));

        boolean isSelected = position == selected;
        int bg = ContextCompat.getColor(h.itemView.getContext(), isSelected ? R.color.primary : R.color.surface);
        int fg = ContextCompat.getColor(h.itemView.getContext(), isSelected ? R.color.white : R.color.text_primary);
        h.b.card.setCardBackgroundColor(bg);
        h.b.tvMain.setTextColor(fg);
        h.b.tvTop.setTextColor(fg);

        h.itemView.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            int old = selected;
            selected = pos;
            notifyItemChanged(old);
            notifyItemChanged(pos);
            onSelect.onSelect(items.get(pos), pos);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemChoiceBinding b;

        VH(ItemChoiceBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
