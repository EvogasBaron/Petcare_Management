/**
 * Các phép toán trên KHOẢNG THỜI GIAN nửa mở [start, end) – đơn vị: mili-giây.
 * Đây là phần lõi thuật toán của Smart Booking Engine (★1).
 *
 * Interval = { start: number, end: number }  với start < end
 */

/**
 * Gộp các khoảng chồng lấn hoặc nối tiếp nhau.
 * Thuật toán: sắp xếp theo start rồi quét một lượt.  Độ phức tạp O(n log n).
 *
 *   [1,3) [2,5) [5,6) [8,9)  →  [1,6) [8,9)
 */
function mergeIntervals(intervals) {
  const sorted = intervals
    .filter((iv) => iv.start < iv.end)
    .map((iv) => ({ start: iv.start, end: iv.end }))
    .sort((a, b) => a.start - b.start);

  const merged = [];
  for (const cur of sorted) {
    const last = merged[merged.length - 1];
    if (last && cur.start <= last.end) {
      last.end = Math.max(last.end, cur.end); // chồng lấn → nới rộng khoảng trước
    } else {
      merged.push(cur);
    }
  }
  return merged;
}

/**
 * Lấy hiệu tập hợp:  base \ remove.
 * Cả hai đầu vào được gộp + sắp xếp trước, sau đó dùng HAI CON TRỎ.
 * Độ phức tạp O(n + m) sau khi sắp xếp.
 *
 *   base   = [8h,12h) [13h,17h)
 *   remove = [9h,10h) [11h30,14h)
 *   kết quả = [8h,9h) [10h,11h30) [14h,17h)
 */
function subtractIntervals(base, remove) {
  const a = mergeIntervals(base);
  const b = mergeIntervals(remove);
  const result = [];
  let j = 0;

  for (const iv of a) {
    let cursor = iv.start;
    // bỏ qua các khoảng remove nằm hoàn toàn trước iv
    while (j < b.length && b[j].end <= cursor) j++;

    let k = j;
    while (k < b.length && b[k].start < iv.end) {
      if (b[k].start > cursor) result.push({ start: cursor, end: b[k].start });
      cursor = Math.max(cursor, b[k].end);
      if (cursor >= iv.end) break;
      k++;
    }
    if (cursor < iv.end) result.push({ start: cursor, end: iv.end });
  }
  return result;
}

/** Hai khoảng nửa mở có giao nhau không:  a.start < b.end && b.start < a.end */
function overlaps(a, b) {
  return a.start < b.end && b.start < a.end;
}

/** Khoảng inner có nằm trọn trong một khoảng nào của danh sách outer không */
function isContained(inner, outerList) {
  return outerList.some((o) => o.start <= inner.start && inner.end <= o.end);
}

module.exports = { mergeIntervals, subtractIntervals, overlaps, isContained };
