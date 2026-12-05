// 日付の計算と表示用の文字列

export const WEEKDAYS = ['日', '月', '火', '水', '木', '金', '土'];

const pad = n => String(n).padStart(2, '0');

/** Date → "YYYY-MM-DD"（保存データのキー） */
export const toKey = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

/** "YYYY-MM-DD" → Date */
export function fromKey(key) {
  const [y, m, d] = key.split('-').map(Number);
  return new Date(y, m - 1, d);
}

export const startOfMonth = d => new Date(d.getFullYear(), d.getMonth(), 1);
export const addMonths = (d, n) => new Date(d.getFullYear(), d.getMonth() + n, 1);
export const addDays = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);
export const isSameDay = (a, b) => toKey(a) === toKey(b);
export const isSameMonth = (a, b) => a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth();

export const monthLabel = d => `${d.getFullYear()}年 ${d.getMonth() + 1}月`;
export const dayLabel = d => `${d.getMonth() + 1}月${d.getDate()}日（${WEEKDAYS[d.getDay()]}）`;
export const fullDateLabel = d => `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`;

/** 日曜始まりで、その月を含む 6 週間（42 日）の日付 */
export function monthGrid(month) {
  const first = startOfMonth(month);
  const start = addDays(first, -first.getDay());
  return Array.from({ length: 42 }, (_, i) => addDays(start, i));
}
