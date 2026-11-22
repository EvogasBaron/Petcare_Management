package vn.edu.uit.lab02.th3;

/** Nhân viên CHÍNH THỨC: lương cố định 500. */
public class EmployeeFulltime extends Employee {

    @Override
    public double tinhLuong() {
        return 500;
    }

    @Override
    public String toString() {
        // super.toString() = "id - name" (của lớp cha), rồi nối thêm phần riêng
        return super.toString() + " -->FullTime=" + tinhLuong();
    }
}
