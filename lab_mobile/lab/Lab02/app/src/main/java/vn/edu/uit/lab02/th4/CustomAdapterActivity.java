package vn.edu.uit.lab02.th4;

import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;

/** TRƯỜNG HỢP 4 – ListView dùng Custom Adapter (EmployeeAdapter + item_employee.xml). */
public class CustomAdapterActivity extends AppCompatActivity {

    private EditText etId, etFullName;
    private CheckBox cbManager;
    private ArrayList<Employee> employees;
    private EmployeeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_th4_custom_adapter);

        etId = findViewById(R.id.et_id);
        etFullName = findViewById(R.id.et_full_name);
        cbManager = findViewById(R.id.cb_manager);
        Button btnAdd = findViewById(R.id.btn_add);
        ListView lvEmployee = findViewById(R.id.lv_employee);

        employees = new ArrayList<>();
        adapter = new EmployeeAdapter(this, R.layout.item_employee, employees);
        lvEmployee.setAdapter(adapter);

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
        adapter.notifyDataSetChanged();

        // Reset form
        etId.setText("");
        etFullName.setText("");
        cbManager.setChecked(false);
        etId.requestFocus();
    }
}
