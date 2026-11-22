package vn.edu.uit.lab02.th4;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.List;

import vn.edu.uit.lab02.R;

/**
 * CUSTOM ADAPTER: tự quyết định MỖI DÒNG trông như thế nào (dùng item_employee.xml)
 * thay vì layout có sẵn simple_list_item_1 (chỉ 1 dòng chữ).
 *
 * ListView gọi getView(position, ...) cho từng dòng đang HIỆN trên màn hình.
 * convertView: dòng cũ vừa cuộn ra khỏi màn hình → tái sử dụng để khỏi inflate lại (tiết kiệm).
 */
public class EmployeeAdapter extends ArrayAdapter<Employee> {
    private final Activity context;

    public EmployeeAdapter(Activity context, int layoutID, List<Employee> objects) {
        super(context, layoutID, objects);
        this.context = context;
    }

    @NonNull
    @Override
    public View getView(final int position, View convertView, @NonNull ViewGroup parent) {
        // Chỉ inflate (đọc XML → tạo View) khi chưa có view để tái sử dụng
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_employee, parent, false);
        }

        // Get item
        Employee employee = getItem(position);

        // Get view
        TextView tvFullName = convertView.findViewById(R.id.item_employee_tv_fullname);
        TextView tvPosition = convertView.findViewById(R.id.item_employee_tv_position);
        ImageView ivManager = convertView.findViewById(R.id.item_employee_iv_manager);
        LinearLayout llParent = convertView.findViewById(R.id.item_employee_ll_parent);

        // Set fullname
        if (employee != null && employee.getFullName() != null) {
            tvFullName.setText(employee.getFullName());
        } else {
            tvFullName.setText("");
        }

        // If this is a manager -> show icon manager. Otherwise, show Staff in tvPosition
        // LƯU Ý: phải set CẢ 2 nhánh (VISIBLE và GONE) vì convertView có thể là dòng cũ
        //        đã bị set trạng thái khác trước đó.
        if (employee != null && employee.isManager()) {
            ivManager.setVisibility(View.VISIBLE);
            tvPosition.setVisibility(View.GONE);
        } else {
            ivManager.setVisibility(View.GONE);
            tvPosition.setVisibility(View.VISIBLE);
            tvPosition.setText(context.getString(R.string.staff));
        }

        // Show different color backgrounds for 2 continuous employees
        if (position % 2 == 0) {
            llParent.setBackgroundResource(R.color.white);
        } else {
            llParent.setBackgroundResource(R.color.light_blue);
        }

        return convertView;
    }
}
