// バックアップファイルの書き出し・読み込み

import { toKey } from './dates.js';

const DATE_KEY = /^\d{4}-\d{2}-\d{2}$/;

// data: { notes: { "YYYY-MM-DD": "予定" }, offDays: ["YYYY-MM-DD", ...] }
function serialize({ notes, offDays }) {
  return JSON.stringify(
    { app: 'my-calendar', version: 1, exportedAt: new Date().toISOString(), notes, offDays },
    null,
    2,
  );
}

const fileName = ext => `calendar-backup-${toKey(new Date())}.${ext}`;

/** 端末の「ダウンロード」に .json として保存 */
export function downloadBackup(data) {
  const url = URL.createObjectURL(new Blob([serialize(data)], { type: 'application/json' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName('json');
  document.body.append(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

// Android の共有機能は .json を送れないため、共有時は .txt にする（中身は同じ JSON）
const shareFile = data => new File([serialize(data)], fileName('txt'), { type: 'text/plain' });

export function canShareBackup() {
  try {
    return Boolean(navigator.canShare?.({ files: [new File(['test'], 'test.txt', { type: 'text/plain' })] }));
  } catch {
    return false;
  }
}

/** Googleドライブ・LINE などへ共有。キャンセル時は false */
export async function shareBackup(data) {
  try {
    await navigator.share({ files: [shareFile(data)], title: 'カレンダーのバックアップ' });
    return true;
  } catch (e) {
    if (e?.name === 'AbortError') return false;
    throw e;
  }
}

/**
 * バックアップの中身を検証して { notes, offDays } を返す。
 * 新形式 { notes: {...}, offDays: [...] } と、初期版の生データ { "YYYY-MM-DD": "..." } の両方に対応。
 */
export function parseBackup(text) {
  let data;
  try {
    data = JSON.parse(text);
  } catch {
    throw new Error('バックアップファイルではないようです');
  }
  const source = data && typeof data.notes === 'object' ? data.notes : data;
  if (!source || typeof source !== 'object' || Array.isArray(source)) {
    throw new Error('バックアップファイルの形式が違います');
  }
  const notes = {};
  for (const [key, value] of Object.entries(source)) {
    if (DATE_KEY.test(key) && typeof value === 'string' && value.trim()) notes[key] = value;
  }
  const offDays = Array.isArray(data.offDays)
    ? data.offDays.filter(k => typeof k === 'string' && DATE_KEY.test(k))
    : [];
  return { notes, offDays };
}
