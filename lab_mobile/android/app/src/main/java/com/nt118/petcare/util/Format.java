package com.nt118.petcare.util;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.nt118.petcare.R;

import java.text.NumberFormat;
import java.util.Locale;

public final class Format {
    private Format() {}

    /** 150000 → "150.000 đ" */
    public static String money(long vnd) {
        return NumberFormat.getNumberInstance(new Locale("vi", "VN")).format(vnd) + " đ";
    }

    public static String species(String s) {
        if ("dog".equals(s)) return "Chó";
        if ("cat".equals(s)) return "Mèo";
        return "Khác";
    }

    public static String speciesEmoji(String s) {
        if ("dog".equals(s)) return "🐶";
        if ("cat".equals(s)) return "🐱";
        return "🐾";
    }

    public static String gender(String g) {
        if ("male".equals(g)) return "Đực";
        if ("female".equals(g)) return "Cái";
        return "Chưa rõ";
    }

    public static String statusLabel(String status) {
        switch (status) {
            case "PENDING": return "Chờ xác nhận";
            case "CONFIRMED": return "Đã xác nhận";
            case "COMPLETED": return "Đã khám";
            case "CANCELLED": return "Đã hủy";
            case "REJECTED": return "Bị từ chối";
            default: return status;
        }
    }

    public static int statusColor(Context ctx, String status) {
        int res;
        switch (status) {
            case "PENDING": res = R.color.status_pending; break;
            case "CONFIRMED": res = R.color.status_confirmed; break;
            case "COMPLETED": res = R.color.status_completed; break;
            case "REJECTED": res = R.color.status_rejected; break;
            default: res = R.color.status_cancelled;
        }
        return ContextCompat.getColor(ctx, res);
    }
}
