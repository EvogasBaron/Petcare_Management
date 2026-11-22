package vn.edu.uit.lab02.th2;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;

/**
 * TRƯỜNG HỢP 2 – ListView + ArrayList (dữ liệu THAY ĐỔI được lúc chạy).
 *  - Nhấn "Nhập"  → thêm tên vào ArrayList → adapter.notifyDataSetChanged() để ListView vẽ lại.
 *  - Click 1 dòng → hiện vị trí + giá trị lên TextView.
 *  - Long click   → xoá dòng đó.
 *
 * Khác trường hợp 1: mảng String[] có kích thước CỐ ĐỊNH, còn ArrayList thêm/xoá được.
 */
public class ListViewArrayListActivity extends AppCompatActivity {

    private ArrayList<String> names;
    private ArrayAdapter<String> adapter;
    private EditText etName;
    private TextView tvSelection;
    private ListView lvPerson;
    private Button btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th2_arraylist);

        etName = findViewById(R.id.et_name);
        btnSubmit = findViewById(R.id.btn_submit);
        tvSelection = findViewById(R.id.tv_selection);
        lvPerson = findViewById(R.id.lv_person);

        // 1. Tạo ArrayList object
        names = new ArrayList<String>();

        // 2. Tạo adapter, truyền ArrayList vào (adapter giữ THAM CHIẾU tới names)
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, names);

        // 3. Gắn adapter cho ListView
        lvPerson.setAdapter(adapter);

        // 4. Xử lý sự kiện nhấn nút Nhập
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View arg0) {
                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(ListViewArrayListActivity.this,
                            "Vui lòng nhập tên", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Thêm dữ liệu mới vào arraylist
                names.add(name);
                // Cập nhật dữ liệu mới lên giao diện
                adapter.notifyDataSetChanged();
                etName.setText("");
            }
        });

        // 5. Xử lý sự kiện chọn một phần tử trong ListView
        lvPerson.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                tvSelection.setText("position : " + position + " ; value = " + names.get(position));
            }
        });

        // 6. Xử lý sự kiện Long click → xoá phần tử
        lvPerson.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                String removed = names.remove(position);
                adapter.notifyDataSetChanged();
                Toast.makeText(ListViewArrayListActivity.this,
                        "Đã xoá: " + removed, Toast.LENGTH_SHORT).show();
                // return true = "đã xử lý xong", để Android KHÔNG gọi tiếp onItemClick
                return true;
            }
        });
    }
}
