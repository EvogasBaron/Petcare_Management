package com.nt118.petcare.ui.appointment;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.nt118.petcare.R;
import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.databinding.ItemAppointmentBinding;
import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Format;

import java.util.ArrayList;
import java.util.List;

/**
 * Dùng chung cho người dùng và phòng khám.
 * Nút thao tác được sinh từ allowed_actions mà máy trạng thái trên server trả về,
 * nên app không cần tự viết lại luật "trạng thái nào được chuyển sang trạng thái nào".
 */
public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.VH> {
    public interface OnAction { void onAction(Appointment a, String targetStatus); }

    private final List<Appointment> items = new ArrayList<>();
    private final boolean clinicView;
    private final OnAction onAction;

    public AppointmentAdapter(boolean clinicView, OnAction onAction) {
        this.clinicView = clinicView;
        this.onAction = onAction;
    }

    public void submit(List<Appointment> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemAppointmentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Appointment a = items.get(position);
        h.b.tvTime.setText(clinicView
                ? DateUtils.time(a.startAt) + " – " + DateUtils.time(a.endAt)
                : DateUtils.dateTime(a.startAt));
        h.b.tvStatus.setText(Format.statusLabel(a.status));
        h.b.tvStatus.setBackgroundResource(R.drawable.bg_chip);
        h.b.tvStatus.setBackgroundTintList(ColorStateList.valueOf(Format.statusColor(h.itemView.getContext(), a.status)));

        String pet = Format.speciesEmoji(a.petSpecies) + " " + a.petName;
        if (clinicView) {
            h.b.tvTitle.setText(pet + " · " + a.serviceName);
            h.b.tvSubtitle.setText("👤 " + a.userName + (a.userPhone != null ? " · " + a.userPhone : "")
                    + "\n👩‍⚕️ " + a.doctorName + (a.note != null ? "\n📝 " + a.note : ""));
        } else {
            h.b.tvTitle.setText(pet + " · " + a.serviceName + " · " + Format.money(a.price));
            h.b.tvSubtitle.setText("🏥 " + a.clinicName + "\n👩‍⚕️ " + a.doctorName
                    + (a.cancelReason != null ? "\nLý do: " + a.cancelReason : ""));
        }

        h.b.actions.removeAllViews();
        addButton(h, a, "REJECTED", "Từ chối", true);
        addButton(h, a, "CANCELLED", "Hủy lịch", true);
        addButton(h, a, "CONFIRMED", "Xác nhận", false);
        addButton(h, a, "COMPLETED", "Hoàn thành", false);
        h.b.actions.setVisibility(h.b.actions.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private void addButton(VH h, Appointment a, String target, String label, boolean outlined) {
        if (!a.can(target)) return;
        MaterialButton btn = new MaterialButton(h.itemView.getContext(), null,
                outlined ? com.google.android.material.R.attr.materialButtonOutlinedStyle
                        : com.google.android.material.R.attr.materialButtonStyle);
        btn.setText(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(8);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onAction.onAction(a, target));
        h.b.actions.addView(btn);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemAppointmentBinding b;

        VH(ItemAppointmentBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
