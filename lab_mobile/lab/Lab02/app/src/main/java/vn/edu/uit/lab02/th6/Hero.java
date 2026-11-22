package vn.edu.uit.lab02.th6;

/** Bước 2: model chứa dữ liệu – tên + id ảnh (R.drawable.xxx). */
public class Hero {
    private String mName;
    private int mImage;

    public Hero(String mName, int mImage) {
        this.mName = mName;
        this.mImage = mImage;
    }

    public String getName() {
        return mName;
    }

    public void setName(String mName) {
        this.mName = mName;
    }

    public int getImage() {
        return mImage;
    }

    public void setImage(int mImage) {
        this.mImage = mImage;
    }
}
