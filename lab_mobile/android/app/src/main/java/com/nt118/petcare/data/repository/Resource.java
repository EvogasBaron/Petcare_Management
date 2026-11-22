package com.nt118.petcare.data.repository;

import androidx.annotation.Nullable;

/**
 * Bọc kết quả gọi API cho UI: đang tải / thành công / lỗi.
 * ViewModel phát Resource qua LiveData, Activity/Fragment quan sát để cập nhật giao diện.
 */
public class Resource<T> {
    public enum Status { LOADING, SUCCESS, ERROR }

    public final Status status;
    @Nullable public final T data;
    @Nullable public final String message;
    /** Mã HTTP khi lỗi (0 = lỗi mạng) – vd 409 khi slot vừa bị người khác đặt */
    public final int code;

    private Resource(Status status, @Nullable T data, @Nullable String message, int code) {
        this.status = status;
        this.data = data;
        this.message = message;
        this.code = code;
    }

    public static <T> Resource<T> loading() { return new Resource<>(Status.LOADING, null, null, 0); }
    public static <T> Resource<T> success(@Nullable T data) { return new Resource<>(Status.SUCCESS, data, null, 200); }
    public static <T> Resource<T> error(String msg, int code) { return new Resource<>(Status.ERROR, null, msg, code); }
}
