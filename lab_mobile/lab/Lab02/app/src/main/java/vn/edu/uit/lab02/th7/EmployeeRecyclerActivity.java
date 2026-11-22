package vn.edu.uit.lab02.th7;

import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;
import vn.edu.uit.lab02.th4.Employee;

/** BÀI 7 – Trường hợp 4 làm lại bằng RecyclerView. */
public class EmployeeRecyclerActivity extends AppCompatActivity {

    private EditText etId, etFullName;
    private CheckBox cbManager;
    private RecyclerView rvEmployee;
    private ArrayList<Employee> employees;
    private EmployeeRecyclerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th7_recycler);

        etId = findViewById(R.id.et_id);
        etFullName = findViewById(R.id.et_full_name);
        cbManager = findViewById(R.id.cb_manager);
        Button btnAdd = findViewById(R.id.btn_add);
        rvEmployee = findViewById(R.id.rv_employee);

        employees = new ArrayList<>();
        adapter = new EmployeeRecyclerAdapter(this, employees);
        rvEmployee.setAdapter(adapter);
        rvEmployee.setLayoutManager(new LinearLayoutManager(this)); // BẮT BUỘC với RecyclerView

        btnAdd.setOnClickListener(v -> addEmployee());
    }

    private void addEmployee() {
        String id = etId.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        if (id.isEmpty() || fullName.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập ID và Full Name", Toast.LENGTH_SHORT).show();
            return;
        }

        employees.add(new Employee(id, fullName, cbManager.isChecked()));
        // RecyclerView có hàm báo thay đổi CHI TIẾT hơn notifyDataSetChanged():
        // chỉ vẽ lại đúng dòng mới + có hiệu ứng (animation) thêm dòng.
        adapter.notifyItemInserted(employees.size() - 1);
        rvEmployee.scrollToPosition(employees.size() - 1);

        etId.setText("");
        etFullName.setText("");
        cbManager.setChecked(false);
        etId.requestFocus();
    }
}
