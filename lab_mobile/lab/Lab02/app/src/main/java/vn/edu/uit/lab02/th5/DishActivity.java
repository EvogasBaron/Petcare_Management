package vn.edu.uit.lab02.th5;

import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;

/**
 * TRƯỜNG HỢP 5 – GridView (2 cột) hiển thị món ăn + Spinner (dạng dialog) chọn thumbnail.
 * Cách dùng adapter giống hệt ListView: tạo list → tạo adapter → setAdapter → notifyDataSetChanged.
 */
public class DishActivity extends AppCompatActivity {

    private EditText etName;
    private Spinner spThumbnail;
    private CheckBox cbPromotion;
    private ArrayList<Dish> dishes;
    private DishAdapter dishAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th5_dish);

        etName = findViewById(R.id.et_name);
        spThumbnail = findViewById(R.id.sp_thumbnail);
        cbPromotion = findViewById(R.id.cb_promotion);
        Button btnAdd = findViewById(R.id.btn_add_dish);
        GridView gvDish = findViewById(R.id.gv_dish);

        // Spinner: dữ liệu là 4 giá trị của enum Thumbnail
        spThumbnail.setAdapter(new ThumbnailAdapter(this, Thumbnail.values()));

        // GridView
        dishes = new ArrayList<>();
        dishAdapter = new DishAdapter(this, R.layout.item_dish, dishes);
        gvDish.setAdapter(dishAdapter);

        btnAdd.setOnClickListener(v -> addDish());
    }

    private void addDish() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter the dish name", Toast.LENGTH_SHORT).show();
            return;
        }
        Thumbnail thumbnail = (Thumbnail) spThumbnail.getSelectedItem();
        dishes.add(new Dish(name, thumbnail, cbPromotion.isChecked()));
        dishAdapter.notifyDataSetChanged();

        // Reset các trường về trạng thái ban đầu
        etName.setText("");
        spThumbnail.setSelection(0);
        cbPromotion.setChecked(false);

        Toast.makeText(this, R.string.added_successfully, Toast.LENGTH_SHORT).show();
    }
}
