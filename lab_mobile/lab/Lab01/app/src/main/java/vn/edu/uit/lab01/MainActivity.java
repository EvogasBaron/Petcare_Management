package vn.edu.uit.lab01;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Màn hình MENU: mỗi nút mở 1 bài thực hành của Lab 01 (mục II của tài liệu).
 */
public class MainActivity extends AppCompatActivity {

    private LinearLayout menu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        menu = findViewById(R.id.menu_container);

        addHeader("THỰC HÀNH");
        addActivityItem("1a. LinearLayout tạo bằng CODE", CodeLinearActivity.class);
        addLayoutItem("1b. LinearLayout XML – bản GỐC", R.layout.lab1b_original);
        addLayoutItem("1b. LinearLayout XML – bản ĐÃ SỬA", R.layout.lab1b_modified);
        addLayoutItem("2. RelativeLayout – bản GỐC", R.layout.lab2_relative_original);
        addLayoutItem("2. RelativeLayout – bản ĐÃ SỬA", R.layout.lab2_relative_modified);
        addLayoutItem("3. Làm lại bài 2 bằng ConstraintLayout", R.layout.lab3_constraint);
    }

    /** Nút mở LayoutDemoActivity và truyền id của layout cần hiển thị. */
    private void addLayoutItem(String title, int layoutId) {
        Button btn = newButton(title);
        btn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LayoutDemoActivity.class);
            intent.putExtra(LayoutDemoActivity.EXTRA_LAYOUT, layoutId);
            intent.putExtra(LayoutDemoActivity.EXTRA_TITLE, title);
            startActivity(intent);
        });
    }

    /** Nút mở một Activity riêng. */
    private void addActivityItem(String title, Class<?> activityClass) {
        Button btn = newButton(title);
        btn.setOnClickListener(v -> startActivity(new Intent(this, activityClass)));
    }

    private Button newButton(String title) {
        Button btn = new Button(this);
        btn.setText(title);
        btn.setAllCaps(false);
        menu.addView(btn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return btn;
    }

    private void addHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setPadding(0, 32, 0, 8);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        menu.addView(tv);
    }
}
