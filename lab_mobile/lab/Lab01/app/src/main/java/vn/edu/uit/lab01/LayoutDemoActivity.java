package vn.edu.uit.lab01;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Activity dùng chung để xem 1 file layout XML.
 * Các bài về layout chỉ cần XML (không có xử lý sự kiện) nên không cần
 * viết riêng mỗi bài 1 Activity: chỉ cần setContentView(id layout).
 */
public class LayoutDemoActivity extends AppCompatActivity {

    public static final String EXTRA_LAYOUT = "extra_layout";
    public static final String EXTRA_TITLE = "extra_title";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int layoutId = getIntent().getIntExtra(EXTRA_LAYOUT, R.layout.lab1b_modified);
        setContentView(layoutId);
        setTitle(getIntent().getStringExtra(EXTRA_TITLE));
    }
}
