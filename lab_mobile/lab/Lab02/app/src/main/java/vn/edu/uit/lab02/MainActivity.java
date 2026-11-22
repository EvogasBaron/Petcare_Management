package vn.edu.uit.lab02;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import vn.edu.uit.lab02.th1.ListViewActivity;
import vn.edu.uit.lab02.th2.ListViewArrayListActivity;
import vn.edu.uit.lab02.th3.EmployeeActivity;
import vn.edu.uit.lab02.th4.CustomAdapterActivity;
import vn.edu.uit.lab02.th5.DishActivity;
import vn.edu.uit.lab02.th6.HeroActivity;
import vn.edu.uit.lab02.th7.EmployeeRecyclerActivity;

/** Màn hình MENU: mỗi nút mở 1 trường hợp (bài) của Lab 02. Code mỗi bài nằm trong package thN. */
public class MainActivity extends AppCompatActivity {

    private LinearLayout menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        menu = findViewById(R.id.menu_container);

        add("1. ListView + mảng định sẵn", ListViewActivity.class);
        add("2. ListView + ArrayList (thêm / xoá)", ListViewArrayListActivity.class);
        add("3. ListView + ArrayList<Object> (nhân viên)", EmployeeActivity.class);
        add("4. ListView + Custom Adapter", CustomAdapterActivity.class);
        add("5. GridView + Spinner (món ăn)", DishActivity.class);
        add("6. Giới thiệu RecyclerView (Hero)", HeroActivity.class);
        add("7. Bài tập: làm lại bài 4 bằng RecyclerView", EmployeeRecyclerActivity.class);
    }

    private void add(String title, Class<?> activityClass) {
        Button btn = new Button(this);
        btn.setText(title);
        btn.setAllCaps(false);
        btn.setOnClickListener(v -> startActivity(new Intent(this, activityClass)));
        menu.addView(btn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }
}
