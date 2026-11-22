package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Clinic {
    public long id;
    public String name;
    public String address;
    public String phone;
    public String description;
    @SerializedName("image_url") public String imageUrl;
    public double lat;
    public double lng;
    @SerializedName("rating_avg") public double ratingAvg;
    @SerializedName("rating_count") public int ratingCount;
    /** Chỉ có khi tìm theo vị trí (server tính bằng Haversine) */
    @SerializedName("distance_km") public Double distanceKm;

    /** Có khi gọi chi tiết phòng khám */
    public List<Doctor> doctors;
    public List<Service> services;

    public static class Doctor {
        public long id;
        public String name;
        public String specialty;

        @Override public String toString() { return name; }
    }

    public static class Service {
        public long id;
        public String name;
        public long price;
        @SerializedName("duration_min") public int durationMin;
    }
}
