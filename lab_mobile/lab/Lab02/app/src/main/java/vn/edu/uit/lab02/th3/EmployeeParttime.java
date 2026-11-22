package vn.edu.uit.lab02.th3;

/** Nhân viên THỜI VỤ: lương cố định 150. */
public class EmployeeParttime extends Employee {

    @Override
    public double tinhLuong() {
        return 150;
    }

    @Override
    public String toString() {
        return super.toString() + " -->PartTime=" + tinhLuong();
    }
}
