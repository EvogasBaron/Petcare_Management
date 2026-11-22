package vn.edu.uit.lab02.th6;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;

/**
 * Bước 5: Adapter của RecyclerView. Bắt buộc override 3 hàm:
 *  - onCreateViewHolder(): tạo (inflate) View cho 1 dòng + bọc vào ViewHolder. Chỉ gọi khi CẦN dòng mới.
 *  - onBindViewHolder():   đổ dữ liệu của phần tử thứ position vào ViewHolder (gọi mỗi lần dòng hiện ra).
 *  - getItemCount():       có bao nhiêu phần tử.
 */
public class HeroAdapter extends RecyclerView.Adapter<HeroAdapter.ViewHolder> {
    private final Context mContext;
    private final ArrayList<Hero> mHeros;

    // tạo ra các biến cho danh sách các Hero và truyền chúng qua hàm khởi tạo
    public HeroAdapter(Context mContext, ArrayList<Hero> mHeros) {
        this.mContext = mContext;
        this.mHeros = mHeros;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(mContext);
        View heroView = inflater.inflate(R.layout.item_hero, parent, false);
        return new ViewHolder(heroView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Hero hero = mHeros.get(position);
        // Glide: thư viện tải ảnh (từ resource, file hoặc URL), tự resize + cache → mượt khi cuộn
        Glide.with(mContext)
                .load(hero.getImage())
                .into(holder.mImageHero);
        holder.mTextName.setText(hero.getName());
    }

    @Override
    public int getItemCount() {
        return mHeros.size();
    }

    // ViewHolder: giữ sẵn tham chiếu tới các view con → không phải findViewById lại mỗi lần bind
    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView mImageHero;
        private final TextView mTextName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            mImageHero = itemView.findViewById(R.id.image_hero);
            mTextName = itemView.findViewById(R.id.text_name);
        }
    }
}
