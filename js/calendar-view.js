// 月間カレンダーの描画

import { WEEKDAYS, isSameDay, monthGrid, toKey } from './dates.js';
import { holidayName } from './holidays.js';

/**
 * @param {HTMLElement} container
 * @param {Date} month 表示する月（1日）
 * @param {{ getNote: (key: string) => string, isOffDay: (key: string) => boolean, today: Date }} options
 */
export function renderMonth(container, month, { getNote, isOffDay, today }) {
  const frag = document.createDocumentFragment();

  for (const date of monthGrid(month)) {
    const key = toKey(date);
    const note = getNote(key);
    const holiday = holidayName(date);
    const off = isOffDay(key);

    const cell = document.createElement('button');
    cell.type = 'button';
    cell.className = 'day';
    cell.dataset.date = key;
    if (date.getMonth() !== month.getMonth()) cell.classList.add('other');
    if (date.getDay() === 0) cell.classList.add('sun');
    if (date.getDay() === 6) cell.classList.add('sat');
    if (holiday) cell.classList.add('holiday');
    if (off) cell.classList.add('off');
    if (isSameDay(date, today)) {
      cell.classList.add('today');
      cell.setAttribute('aria-current', 'date');
    }
    cell.setAttribute(
      'aria-label',
      `${date.getMonth() + 1}月${date.getDate()}日 ${WEEKDAYS[date.getDay()]}曜日、${holiday ? `${holiday}、` : ''}${off ? '会社の休み、' : ''}${note ? `予定: ${note}` : '予定なし'}`,
    );

    const num = document.createElement('span');
    num.className = 'num';
    num.textContent = date.getDate();

    const text = document.createElement('span');
    text.className = 'note';
    text.textContent = note;

    cell.append(num);
    if (holiday) {
      const name = document.createElement('span');
      name.className = 'hname';
      name.textContent = holiday;
      cell.append(name);
    }
    cell.append(text);
    frag.append(cell);
  }

  container.replaceChildren(frag);
}
