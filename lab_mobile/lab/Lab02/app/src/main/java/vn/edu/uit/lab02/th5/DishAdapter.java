package vn.edu.uit.lab02.th5;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.List;

import vn.edu.uit.lab02.R;

/** Adapter cho GridView: mỗi ô = ảnh món ăn + tên (chữ chạy) + sao nếu có khuyến mãi. */
public class DishAdapter extends ArrayAdapter<Dish> {
    private final Activity context;

    public DishAdapter(Activity context, int layoutID, List<Dish> objects) {
        super(context, layoutID, objects);
        this.context = context;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_dish, parent, false);
        }
        Dish dish = getItem(position);

        ImageView ivThumbnail = convertView.findViewById(R.id.item_dish_iv_thumbnail);
        TextView tvName = convertView.findViewById(R.id.item_dish_tv_name);
        ImageView ivStar = convertView.findViewById(R.id.item_dish_iv_star);

        ivThumbnail.setImageResource(dish.getThumbnail().getImg());
        tvName.setText(dish.getName());
        // Chữ chạy (marquee) CHỈ chạy khi TextView đang ở trạng thái "selected"
        tvName.setSelected(true);
        ivStar.setVisibility(dish.isPromotion() ? View.VISIBLE : View.GONE);

        return convertView;
    }
}
