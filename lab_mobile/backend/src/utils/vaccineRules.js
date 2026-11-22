/**
 * Tự tính ngày tiêm nhắc lại dựa trên tên vaccine + ngày tiêm.
 * Quy tắc đơn giản hóa theo khuyến cáo phổ biến (WSAVA): mũi cơ bản cách 3–4 tuần,
 * mũi nhắc hằng năm. Người dùng luôn có thể sửa lại ngày.
 */
const RULES = [
  { match: /d[ạa]i|rabies/i, days: 365 },
  { match: /(5|7)\s*b[ệe]nh|dhpp|dhppi|dapp/i, days: 28 },
  { match: /4\s*b[ệe]nh|fvrcp|tricat/i, days: 28 },
  { match: /giun|s[áa]n|deworm/i, days: 90 },
  { match: /ve|r[ậa]n|flea|tick/i, days: 30 },
];
const DEFAULT_DAYS = 365;

function addDays(dateStr, days) {
  const d = new Date(`${dateStr}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
}

function suggestNextDue(vaccineName, givenOn) {
  const rule = RULES.find((r) => r.match.test(vaccineName));
  return addDays(givenOn, rule ? rule.days : DEFAULT_DAYS);
}

module.exports = { suggestNextDue, addDays };
