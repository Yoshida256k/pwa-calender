// 日本の祝日（「国民の祝日に関する法律」に基づき計算。ネット不要）
//
// 対応範囲: 2000〜2099 年。春分・秋分の日は天文計算の近似式で求めます
// （正式には前年 2 月の官報で決まりますが、この範囲では近似式と一致します）。
// 法改正で祝日が変わったときは fixedHolidays() を直してください。

import { addDays, toKey } from './dates.js';

const MIN_YEAR = 2000;
const MAX_YEAR = 2099;

/** その月の第 n 月曜日の日付 */
function nthMonday(year, month, n) {
  const first = new Date(year, month - 1, 1).getDay();
  return 1 + ((8 - first) % 7) + (n - 1) * 7;
}

const vernalEquinox = y => Math.floor(20.8431 + 0.242194 * (y - 1980) - Math.floor((y - 1980) / 4));
const autumnalEquinox = y => Math.floor(23.2488 + 0.242194 * (y - 1980) - Math.floor((y - 1980) / 4));

/** 振替休日・国民の休日を除いた、その年の祝日 [月, 日, 名前] */
function fixedHolidays(y) {
  const list = [
    [1, 1, '元日'],
    [1, nthMonday(y, 1, 2), '成人の日'],
    [2, 11, '建国記念の日'],
    [3, vernalEquinox(y), '春分の日'],
    [4, 29, y >= 2007 ? '昭和の日' : 'みどりの日'],
    [5, 3, '憲法記念日'],
    [5, 5, 'こどもの日'],
    [9, autumnalEquinox(y), '秋分の日'],
    [11, 3, '文化の日'],
    [11, 23, '勤労感謝の日'],
  ];

  if (y >= 2007) list.push([5, 4, 'みどりの日']);
  if (y >= 2020) list.push([2, 23, '天皇誕生日']);
  else if (y <= 2018) list.push([12, 23, '天皇誕生日']);

  // 東京オリンピック・パラリンピックに伴う特例（2020・2021 年）
  if (y === 2020) {
    list.push([7, 23, '海の日'], [7, 24, 'スポーツの日'], [8, 10, '山の日']);
  } else if (y === 2021) {
    list.push([7, 22, '海の日'], [7, 23, 'スポーツの日'], [8, 8, '山の日']);
  } else {
    list.push([7, nthMonday(y, 7, 3), '海の日']);
    list.push([10, nthMonday(y, 10, 2), y >= 2020 ? 'スポーツの日' : '体育の日']);
    if (y >= 2016) list.push([8, 11, '山の日']);
  }
  list.push([9, nthMonday(y, 9, 3), '敬老の日']);

  // 天皇の即位に伴う特例（2019 年）
  if (y === 2019) list.push([5, 1, '即位の日'], [10, 22, '即位礼正殿の儀']);

  return list;
}

const cache = new Map();

/** その年の祝日の一覧 Map<"YYYY-MM-DD", 名前> */
function holidaysOf(year) {
  if (cache.has(year)) return cache.get(year);

  const map = new Map();
  if (year >= MIN_YEAR && year <= MAX_YEAR) {
    for (const [m, d, name] of fixedHolidays(year)) map.set(toKey(new Date(year, m - 1, d)), name);

    const days = [...map.keys()].sort();

    // 国民の休日: 祝日にはさまれた平日
    for (const key of days) {
      const [y, m, d] = key.split('-').map(Number);
      const next = addDays(new Date(y, m - 1, d), 1);
      const after = addDays(next, 1);
      if (!map.has(toKey(next)) && map.has(toKey(after)) && next.getDay() !== 0) {
        map.set(toKey(next), '国民の休日');
      }
    }

    // 振替休日: 祝日が日曜なら、その後で最初の祝日でない日
    for (const key of days) {
      const [y, m, d] = key.split('-').map(Number);
      let date = new Date(y, m - 1, d);
      if (date.getDay() !== 0) continue;
      do date = addDays(date, 1); while (map.has(toKey(date)));
      map.set(toKey(date), '振替休日');
    }
  }

  cache.set(year, map);
  return map;
}

/** 祝日なら名前、そうでなければ空文字 */
export function holidayName(date) {
  return holidaysOf(date.getFullYear()).get(toKey(date)) ?? '';
}
