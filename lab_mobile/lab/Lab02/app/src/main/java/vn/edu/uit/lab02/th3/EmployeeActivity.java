package vn.edu.uit.lab02.th3;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;

/**
 * TRƯỜNG HỢP 3 – ArrayList chứa OBJECT bất kỳ (Employee).
 * ArrayAdapter<Employee> + simple_list_item_1 sẽ gọi employee.toString() để lấy chữ hiển thị.
 * Nhờ ĐA HÌNH (polymorphism): biến kiểu Employee nhưng toString()/tinhLuong() chạy theo lớp con thật sự.
 */
public class EmployeeActivity extends AppCompatActivity {

    private EditText etId, etName;
    private RadioGroup rgType;
    private Button btnAdd;
    private ListView lvEmployee;

    private ArrayList<Employee> employees;
    private ArrayAdapter<Employee> adapter;
    private Employee employee;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th3_employee);

        etId = findViewById(R.id.et_id);
        etName = findViewById(R.id.et_name);
        rgType = findViewById(R.id.rg_type);
        btnAdd = findViewById(R.id.btn_add);
        lvEmployee = findViewById(R.id.lv_employee);

        employees = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, employees);
        lvEmployee.setAdapter(adapter);

        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewEmployee();
            }
        });
    }

    public void addNewEmployee() {
        // Lấy ra đúng id của Radio Button được checked
        int radId = rgType.getCheckedRadioButtonId();
        String id = etId.getText().toString().trim();
        String name = etName.getText().toString().trim();

        if (id.isEmpty() || name.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập mã và tên nhân viên", Toast.LENGTH_SHORT).show();
            return;
        }

        if (radId == R.id.rd_chinhthuc) {
            // tạo instance là FullTime
            employee = new EmployeeFulltime();
        } else {
            // Tạo instance là Partime
            employee = new EmployeeParttime();
        }
        // FullTime hay Partime thì cũng là Employee nên có các hàm này là hiển nhiên
        employee.setId(id);
        employee.setName(name);
        // Đưa employee vào ArrayList
        employees.add(employee);
        // Cập nhập giao diện
        adapter.notifyDataSetChanged();

        etId.setText("");
        etName.setText("");
        etId.requestFocus();
    }
}
