package com.nt118.petcare.util;

/**
 * Khoảng cách đường tròn lớn giữa 2 tọa độ (km).
 *   a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2)
 *   d = 2R · atan2(√a, √(1−a))
 * Server dùng cùng công thức để xếp hạng phòng khám gần nhất; app dùng để
 * kiểm tra vị trí hiện tại có nằm trong vùng phục vụ (TP.HCM) không.
 */
public final class Haversine {
    public static final double EARTH_RADIUS_KM = 6371.0088;

    /** Trung tâm TP.HCM (Quận 1) – dùng khi không lấy được vị trí / vị trí ngoài vùng phục vụ */
    public static final double HCM_LAT = 10.7769;
    public static final double HCM_LNG = 106.7009;

    private Haversine() {}

    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
