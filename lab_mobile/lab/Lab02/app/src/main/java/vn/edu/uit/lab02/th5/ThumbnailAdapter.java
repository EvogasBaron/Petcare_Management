package vn.edu.uit.lab02.th5;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import vn.edu.uit.lab02.R;

/**
 * Adapter cho Spinner. Spinner có 2 "chế độ hiển thị" nên override 2 hàm:
 *  - getView():          ô ĐANG ĐƯỢC CHỌN hiện trên Spinner  → chỉ có TÊN (item_selected_thumbnail.xml)
 *  - getDropDownView():  từng dòng trong danh sách để chọn (dạng dialog) → TÊN + HÌNH (item_thumbnail.xml)
 */
public class ThumbnailAdapter extends ArrayAdapter<Thumbnail> {
    private final Activity context;

    public ThumbnailAdapter(Activity context, Thumbnail[] thumbnails) {
        super(context, R.layout.item_selected_thumbnail, thumbnails);
        this.context = context;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context)
                    .inflate(R.layout.item_selected_thumbnail, parent, false);
        }
        TextView tvName = convertView.findViewById(R.id.item_selected_thumbnail_tv_name);
        tvName.setText(getItem(position).getName());
        return convertView;
    }

    @Override
    public View getDropDownView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_thumbnail, parent, false);
        }
        Thumbnail thumbnail = getItem(position);
        TextView tvName = convertView.findViewById(R.id.item_thumbnail_tv_name);
        ImageView ivImg = convertView.findViewById(R.id.item_thumbnail_iv_img);
        tvName.setText(thumbnail.getName());
        ivImg.setImageResource(thumbnail.getImg());
        return convertView;
    }
}
