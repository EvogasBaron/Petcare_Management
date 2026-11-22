package vn.edu.uit.lab02.th3;

/**
 * Lớp CHA (abstract) cho mọi nhân viên.
 * - abstract: không thể "new Employee()", chỉ new được lớp con.
 * - tinhLuong() là abstract: mỗi lớp con BẮT BUỘC tự cài đặt cách tính lương riêng.
 * - toString(): ArrayAdapter gọi hàm này để lấy chữ hiển thị trên mỗi dòng ListView.
 */
public abstract class Employee {
    private String id;
    private String name;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public abstract double tinhLuong();

    @Override
    public String toString() {
        return id + " - " + name;
    }
}
