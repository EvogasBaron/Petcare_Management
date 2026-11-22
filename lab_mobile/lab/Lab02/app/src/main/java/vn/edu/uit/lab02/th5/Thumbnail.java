package vn.edu.uit.lab02.th5;

import vn.edu.uit.lab02.R;

/**
 * enum = tập giá trị CỐ ĐỊNH (chỉ có đúng 4 thumbnail). Mỗi giá trị mang theo tên + id ảnh drawable.
 * Thumbnail.values() trả về mảng 4 phần tử → đưa thẳng vào adapter của Spinner.
 */
public enum Thumbnail {
    Thumbnail1("Thumbnail 1", R.drawable.first_thumbnail),
    Thumbnail2("Thumbnail 2", R.drawable.second_thumbnail),
    Thumbnail3("Thumbnail 3", R.drawable.third_thumbnail),
    Thumbnail4("Thumbnail 4", R.drawable.fourth_thumbnail);

    private final String name;
    private final int img;

    Thumbnail(String name, int img) {
        this.name = name;
        this.img = img;
    }

    public String getName() {
        return name;
    }

    public int getImg() {
        return img;
    }
}
