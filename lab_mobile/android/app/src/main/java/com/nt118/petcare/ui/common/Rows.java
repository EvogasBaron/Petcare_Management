package com.nt118.petcare.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.nt118.petcare.databinding.ItemRowBinding;

/** Thêm nhanh một dòng (tiêu đề / phụ đề / giá trị) vào LinearLayout – dùng cho các danh sách ngắn. */
public final class Rows {
    private Rows() {}

    public static View add(ViewGroup parent, String title, String subtitle, String value) {
        ItemRowBinding r = ItemRowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        r.tvTitle.setText(title);
        r.tvSubtitle.setText(subtitle);
        r.tvSubtitle.setVisibility(subtitle == null || subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        r.tvValue.setText(value);
        r.tvValue.setVisibility(value == null || value.isEmpty() ? View.GONE : View.VISIBLE);
        parent.addView(r.getRoot());
        return r.getRoot();
    }
}
