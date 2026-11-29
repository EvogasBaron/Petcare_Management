package com.nt118.petcare.ui.appointment;

import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.remote.ApiClient;
import com.nt118.petcare.data.repository.ApiCaller;
import com.nt118.petcare.data.repository.Resource;

/** Hộp thoại xác nhận + gọi API đổi trạng thái lịch hẹn (dùng chung cho user và phòng khám). */
public final class StatusActions {
    private StatusActions() {}

    public static void run(AppCompatActivity activity, Appointment a, String target, Runnable onDone) {
        boolean needReason = "CANCELLED".equals(target) || "REJECTED".equals(target);
        EditText reason = new EditText(activity);
        reason.setHint("Lý do (không bắt buộc)");

        MaterialAlertDialogBuilder dlg = new MaterialAlertDialogBuilder(activity)
                .setTitle(title(target) + " lịch hẹn #" + a.id + "?")
                .setNegativeButton("Không", null)
                .setPositiveButton(title(target), (d, w) -> {
                    String r = needReason ? reason.getText().toString().trim() : null;
                    ApiCaller.call(ApiClient.api().changeStatus(a.id,
                            new Appointment.StatusRequest(target, r == null || r.isEmpty() ? null : r)))
                            .observe(activity, res -> {
                                if (res.status == Resource.Status.SUCCESS) onDone.run();
                                else if (res.status == Resource.Status.ERROR) {
                                    // vd 409 "Chỉ được hủy trước giờ hẹn ít nhất 2 giờ"
                                    Snackbar.make(activity.findViewById(android.R.id.content), res.message,
                                            Snackbar.LENGTH_LONG).show();
                                }
                            });
                });
        if (needReason) dlg.setView(reason);
        dlg.show();
    }

    private static String title(String target) {
        switch (target) {
            case "CONFIRMED": return "Xác nhận";
            case "REJECTED": return "Từ chối";
            case "COMPLETED": return "Hoàn thành";
            default: return "Hủy";
        }
    }
}
