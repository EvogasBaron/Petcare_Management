package vn.edu.uit.lab02.th7;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import vn.edu.uit.lab02.R;
import vn.edu.uit.lab02.th4.Employee;

/**
 * BÀI 7 – Viết lại EmployeeAdapter (bài 4) cho RecyclerView.
 * So sánh với EmployeeAdapter (ListView):
 *   getView(position, convertView, parent)  ─tách thành→  onCreateViewHolder() + onBindViewHolder()
 *   "if (convertView == null) inflate"       ─→ RecyclerView tự lo, chỉ gọi onCreateViewHolder khi cần
 *   findViewById mỗi lần getView            ─→ chỉ 1 lần trong constructor ViewHolder
 * Dùng LẠI y nguyên item_employee.xml và model th4.Employee.
 */
public class EmployeeRecyclerAdapter extends RecyclerView.Adapter<EmployeeRecyclerAdapter.ViewHolder> {

    private final Context context;
    private final ArrayList<Employee> employees;

    public EmployeeRecyclerAdapter(Context context, ArrayList<Employee> employees) {
        this.context = context;
        this.employees = employees;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_employee, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Employee employee = employees.get(position);

        holder.tvFullName.setText(employee.getFullName() != null ? employee.getFullName() : "");

        // Manager → hiện icon; ngược lại hiện chữ "Staff"
        if (employee.isManager()) {
            holder.ivManager.setVisibility(View.VISIBLE);
            holder.tvPosition.setVisibility(View.GONE);
        } else {
            holder.ivManager.setVisibility(View.GONE);
            holder.tvPosition.setVisibility(View.VISIBLE);
            holder.tvPosition.setText(context.getString(R.string.staff));
        }

        // 2 dòng liên tiếp có màu nền khác nhau
        holder.llParent.setBackgroundResource(position % 2 == 0 ? R.color.white : R.color.light_blue);
    }

    @Override
    public int getItemCount() {
        return employees.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvFullName;
        final TextView tvPosition;
        final ImageView ivManager;
        final LinearLayout llParent;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFullName = itemView.findViewById(R.id.item_employee_tv_fullname);
            tvPosition = itemView.findViewById(R.id.item_employee_tv_position);
            ivManager = itemView.findViewById(R.id.item_employee_iv_manager);
            llParent = itemView.findViewById(R.id.item_employee_ll_parent);
        }
    }
}
