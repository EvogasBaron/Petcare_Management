package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Một khung giờ trống do Smart Booking Engine (★1) trên server sinh ra. */
public class Slot {
    @SerializedName("start_at") public String startAt;
    @SerializedName("end_at") public String endAt;
    /** Các bác sĩ còn rảnh ở khung giờ này */
    public List<Clinic.Doctor> doctors;

    public static class Response {
        public String date;
        public int durationMin;
        public long price;
        public List<Slot> slots;
    }
}
