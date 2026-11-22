package vn.edu.uit.lab02.th5;

/**
 * Model món ăn. Constructor + getter/setter được sinh tự động bằng Android Studio:
 * chuột phải trong class → Generate... (Alt+Insert) → Constructor / Getter and Setter.
 */
public class Dish {
    private String name;
    private Thumbnail thumbnail;
    private boolean promotion;

    public Dish(String name, Thumbnail thumbnail, boolean promotion) {
        this.name = name;
        this.thumbnail = thumbnail;
        this.promotion = promotion;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Thumbnail getThumbnail() {
        return thumbnail;
    }

    public void setThumbnail(Thumbnail thumbnail) {
        this.thumbnail = thumbnail;
    }

    public boolean isPromotion() {
        return promotion;
    }

    public void setPromotion(boolean promotion) {
        this.promotion = promotion;
    }
}
