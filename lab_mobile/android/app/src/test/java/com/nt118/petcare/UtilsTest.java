package com.nt118.petcare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.nt118.petcare.util.DateUtils;
import com.nt118.petcare.util.Haversine;

import org.junit.Test;

import java.time.LocalDate;

public class UtilsTest {

    @Test
    public void haversine_samePoint_isZero() {
        assertEquals(0.0, Haversine.distanceKm(10.7769, 106.7009, 10.7769, 106.7009), 1e-9);
    }

    @Test
    public void haversine_q1ToQ3_about1_4km() {
        // Quận 1 → Quận 3 (server cũng trả 1.41 km cho cặp tọa độ này)
        double d = Haversine.distanceKm(10.7769, 106.7009, 10.7765, 106.6880);
        assertEquals(1.41, d, 0.02);
    }

    @Test
    public void haversine_hcmToHanoi_about1140km() {
        double d = Haversine.distanceKm(10.7769, 106.7009, 21.0285, 105.8542);
        assertTrue(d > 1100 && d < 1180);
    }

    @Test
    public void time_convertsUtcToVietnamTime() {
        assertEquals("08:00", DateUtils.time("2026-11-17T01:00:00.000Z"));
        assertEquals("08:00, 17/11/2026", DateUtils.dateTime("2026-11-17T01:00:00.000Z"));
        // 23:30 UTC = 06:30 sáng hôm sau ở VN
        assertEquals("06:30, 18/11/2026", DateUtils.dateTime("2026-11-17T23:30:00.000Z"));
    }

    @Test
    public void age_readable() {
        LocalDate today = LocalDate.of(2026, 11, 15);
        assertEquals("3 tuổi 8 tháng", DateUtils.age("2023-03-12", today));
        assertEquals("5 tháng", DateUtils.age("2026-06-01", today));
        assertEquals("10 ngày", DateUtils.age("2026-11-05", today));
        assertEquals("", DateUtils.age(null, today));
        assertEquals("", DateUtils.age("2027-01-01", today));
    }

    @Test
    public void shortWeekday() {
        assertEquals("T2", DateUtils.shortWeekday(LocalDate.of(2026, 11, 16)));
        assertEquals("CN", DateUtils.shortWeekday(LocalDate.of(2026, 11, 15)));
    }
}
