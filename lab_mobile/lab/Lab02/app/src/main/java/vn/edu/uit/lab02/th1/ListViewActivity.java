package vn.edu.uit.lab02.th1;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import vn.edu.uit.lab02.R;

/**
 * TRƯỜNG HỢP 1 – ListView với MẢNG dữ liệu định sẵn.
 * Đi đúng 5 bước trong tài liệu:
 *   B1 findViewById ListView → B2 tạo mảng → B3 tạo ArrayAdapter → B4 setAdapter → B5 bắt sự kiện click.
 */
public class ListViewActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th1_listview);

        final TextView tvSelection = findViewById(R.id.tv_selection);

        // B1. Lấy ListView từ file XML
        ListView lvPerson = findViewById(R.id.lv_person);

        // B2. Mảng chứa dữ liệu sẽ hiển thị
        final String[] arr = {"Tèo", "Tý", "Bin", "Bo"};

        // B3. Adapter = "cầu nối" giữa dữ liệu (arr) và giao diện (ListView).
        //     android.R.layout.simple_list_item_1 là layout có sẵn của Android: 1 dòng = 1 TextView.
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, arr);

        // B4. Gắn adapter cho ListView
        lvPerson.setAdapter(adapter);

        // B5. Xử lý khi click 1 dòng
        lvPerson.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                // position = vị trí phần tử trong mảng arr
                tvSelection.setText("position : " + position + " ; value = " + arr[position]);
            }
        });
    }
}
