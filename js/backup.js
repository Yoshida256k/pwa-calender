// バックアップファイルの書き出し・読み込み

import { toKey } from './dates.js';

const DATE_KEY = /^\d{4}-\d{2}-\d{2}$/;

function serialize(notes) {
  return JSON.stringify(
    { app: 'my-calendar', version: 1, exportedAt: new Date().toISOString(), notes },
    null,
    2,
  );
}

const fileName = ext => `calendar-backup-${toKey(new Date())}.${ext}`;

/** 端末の「ダウンロード」に .json として保存 */
export function downloadBackup(notes) {
  const url = URL.createObjectURL(new Blob([serialize(notes)], { type: 'application/json' }));
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName('json');
  document.body.append(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

// Android の共有機能は .json を送れないため、共有時は .txt にする（中身は同じ JSON）
const shareFile = notes => new File([serialize(notes)], fileName('txt'), { type: 'text/plain' });

export function canShareBackup() {
  try {
    return Boolean(navigator.canShare?.({ files: [new File(['test'], 'test.txt', { type: 'text/plain' })] }));
  } catch {
    return false;
  }
}

/** Googleドライブ・LINE などへ共有。キャンセル時は false */
export async function shareBackup(notes) {
  try {
    await navigator.share({ files: [shareFile(notes)], title: 'カレンダーのバックアップ' });
    return true;
  } catch (e) {
    if (e?.name === 'AbortError') return false;
    throw e;
  }
}

/**
 * バックアップの中身を検証して予定データを返す。
 * 新形式 { notes: {...} } と、初期版の生データ { "YYYY-MM-DD": "..." } の両方に対応。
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
  return notes;
}
