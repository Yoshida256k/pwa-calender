// エントリーポイント: 各部品をつなぐ

import { renderMonth } from './calendar-view.js';
import { addMonths, fromKey, isSameMonth, monthLabel, startOfMonth } from './dates.js';
import { createEditor } from './editor.js';
import { setupMenu } from './menu.js';
import { canInstall, initPwa, isInstalled, onInstallStateChange, promptInstall, requestPersistence } from './pwa.js';
import { createNoteStore, createOffDayStore, meta } from './store.js';
import { onHorizontalSwipe } from './swipe.js';

const $ = id => document.getElementById(id);
const els = {
  calendar: $('calendar'),
  title: $('monthTitle'),
  status: $('status'),
  todayBtn: $('todayBtn'),
  installBar: $('installBar'),
};

// ---------- ステータス表示 ----------
const HINT = '日付をタップして予定を入力';
let statusTimer = 0;

function showStatus(message, { error = false } = {}) {
  clearTimeout(statusTimer);
  els.status.textContent = message;
  els.status.classList.toggle('error', error);
  if (!error) statusTimer = setTimeout(() => { els.status.textContent = HINT; }, 2500);
}

// ---------- データ ----------
const store = createNoteStore({
  onSaved: () => showStatus('保存しました ✓'),
  onError: () => showStatus('保存できませんでした。端末の空き容量を確認してください', { error: true }),
});

const offDays = createOffDayStore({
  onSaved: () => showStatus('保存しました ✓'),
  onError: () => showStatus('保存できませんでした。端末の空き容量を確認してください', { error: true }),
});

// ---------- カレンダー ----------
let shownMonth = startOfMonth(new Date());

function render() {
  const today = new Date();
  els.title.textContent = monthLabel(shownMonth);
  els.todayBtn.disabled = isSameMonth(shownMonth, today);
  renderMonth(els.calendar, shownMonth, { getNote: store.get, isOffDay: offDays.has, today });
}

function goToMonth(month) {
  shownMonth = startOfMonth(month);
  render();
}

const editor = createEditor({
  store,
  offDays,
  onChange: render,
  // 入力画面で前日・翌日へ移動して月をまたいだら、背景のカレンダーも追従
  onNavigate(date) {
    if (isSameMonth(date, shownMonth)) return;
    shownMonth = startOfMonth(date);
    render();
  },
});

els.calendar.addEventListener('click', e => {
  const cell = e.target.closest('.day');
  if (cell) editor.open(fromKey(cell.dataset.date));
});

$('prevMonth').addEventListener('click', () => goToMonth(addMonths(shownMonth, -1)));
$('nextMonth').addEventListener('click', () => goToMonth(addMonths(shownMonth, 1)));
els.todayBtn.addEventListener('click', () => goToMonth(new Date()));
onHorizontalSwipe(els.calendar, {
  onLeft: () => goToMonth(addMonths(shownMonth, 1)),
  onRight: () => goToMonth(addMonths(shownMonth, -1)),
});

// アプリに戻ってきたとき: 日付が変わっていれば「今日」を更新、別の窓での変更も反映
document.addEventListener('visibilitychange', () => {
  if (document.visibilityState === 'visible') { store.reload(); offDays.reload(); render(); }
});
window.addEventListener('storage', e => {
  if (e.key === store.storageKey || e.key === offDays.storageKey) { store.reload(); offDays.reload(); render(); }
});

// ---------- インストール案内 ----------
const INSTALL_BAR_SNOOZE_MS = 7 * 24 * 60 * 60 * 1000;

function updateInstallBar() {
  const snoozedUntil = meta.get().installBarSnoozedUntil ?? 0;
  els.installBar.hidden = !(canInstall() && !isInstalled() && Date.now() > snoozedUntil);
}

$('installBarBtn').addEventListener('click', async () => {
  if (await promptInstall()) showStatus('ホーム画面に追加しました');
  updateInstallBar();
});
$('installBarClose').addEventListener('click', () => {
  meta.update({ installBarSnoozedUntil: Date.now() + INSTALL_BAR_SNOOZE_MS });
  updateInstallBar();
});
onInstallStateChange(updateInstallBar);

// ---------- 起動 ----------
setupMenu({ store, offDays, onRestored: render, showStatus });
initPwa();
requestPersistence();
render();
els.status.textContent = HINT;
