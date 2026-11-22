/**
 * Tìm phòng khám gần nhất – tự cài đặt, không dùng Google Places API.
 *
 *  Bước 1 (lọc thô bằng chỉ mục): bounding box quanh điểm người dùng
 *          → WHERE lat BETWEEN ... AND lng BETWEEN ...  (dùng index (lat, lng))
 *  Bước 2 (lọc tinh): tính khoảng cách đường tròn lớn bằng công thức Haversine,
 *          loại điểm ngoài bán kính (các góc của hình vuông), sắp xếp tăng dần.
 */
const EARTH_RADIUS_KM = 6371.0088;
const toRad = (deg) => (deg * Math.PI) / 180;

/**
 * Haversine:
 *   a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2)
 *   d = 2R · atan2(√a, √(1−a))
 */
function haversineKm(lat1, lng1, lat2, lng2) {
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

/** Hình chữ nhật (theo độ) bao trọn hình tròn bán kính radiusKm */
function boundingBox(lat, lng, radiusKm) {
  const dLat = (radiusKm / EARTH_RADIUS_KM) * (180 / Math.PI);
  // 1 độ kinh tuyến co lại theo cos(vĩ độ)
  const dLng = dLat / Math.max(Math.cos(toRad(lat)), 1e-6);
  return {
    minLat: lat - dLat,
    maxLat: lat + dLat,
    minLng: lng - dLng,
    maxLng: lng + dLng,
  };
}

module.exports = { haversineKm, boundingBox, EARTH_RADIUS_KM };
