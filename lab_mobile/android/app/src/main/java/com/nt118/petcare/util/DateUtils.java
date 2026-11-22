package com.nt118.petcare.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Xử lý ngày giờ. Server trả thời điểm dạng ISO-8601 UTC ("2026-11-17T01:00:00.000Z"),
 * app hiển thị theo giờ Việt Nam.
 */
public final class DateUtils {
    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Locale VI = new Locale("vi", "VN");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy");

    private DateUtils() {}

    public static ZonedDateTime parseIso(String iso) {
        return Instant.parse(iso).atZone(VN);
    }

    /** "2026-11-17T01:00:00.000Z" → "08:00" */
    public static String time(String iso) {
        return parseIso(iso).format(TIME);
    }

    /** "2026-11-17T01:00:00.000Z" → "08:00, 17/11/2026" */
    public static String dateTime(String iso) {
        return parseIso(iso).format(DATE_TIME);
    }

    /** "2026-11-17" → "17/11/2026" */
    public static String displayDate(String yyyyMMdd) {
        if (yyyyMMdd == null || yyyyMMdd.isEmpty()) return "";
        return LocalDate.parse(yyyyMMdd).format(DATE);
    }

    /** Hôm nay theo giờ VN, dạng yyyy-MM-dd (để gửi API) */
    public static LocalDate today() {
        return LocalDate.now(VN);
    }

    /** "T2", "T3", ..., "CN" */
    public static String shortWeekday(LocalDate d) {
        int v = d.getDayOfWeek().getValue(); // 1 = Thứ 2 ... 7 = Chủ nhật
        return v == 7 ? "CN" : "T" + (v + 1);
    }

    public static String monthName(LocalDate d) {
        return d.getMonth().getDisplayName(TextStyle.SHORT, VI);
    }

    /** Tuổi thú cưng dễ đọc: "1 tuổi 8 tháng", "5 tháng" */
    public static String age(String birthDate, LocalDate today) {
        if (birthDate == null || birthDate.isEmpty()) return "";
        LocalDate b = LocalDate.parse(birthDate);
        if (b.isAfter(today)) return "";
        java.time.Period p = java.time.Period.between(b, today);
        if (p.getYears() == 0 && p.getMonths() == 0) return p.getDays() + " ngày";
        if (p.getYears() == 0) return p.getMonths() + " tháng";
        return p.getYears() + " tuổi" + (p.getMonths() > 0 ? " " + p.getMonths() + " tháng" : "");
    }
}
