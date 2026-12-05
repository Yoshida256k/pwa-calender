// 予定データの保存（localStorage）
//
// 注意: NOTES_KEY とデータ形式 { "YYYY-MM-DD": "予定" } は初期版と同じです。
// 変更すると既に入力された予定が読めなくなるため、変えないでください。

const NOTES_KEY = 'my-month-calendar-v1';
const META_KEY = 'my-month-calendar-meta-v1';
const OFF_DAYS_KEY = 'my-month-calendar-offdays-v1';
const RESCUE_PREFIX = 'my-month-calendar-rescue-';

function readRaw(key) {
  try { return localStorage.getItem(key); } catch { return null; }
}

function isPlainObject(v) {
  return v !== null && typeof v === 'object' && !Array.isArray(v);
}

/**
 * 予定ストア。入力のたびに即座に保存します。
 * @param {{ onSaved?: () => void, onError?: (e: unknown) => void }} handlers
 */
export function createNoteStore({ onSaved, onError } = {}) {
  let notes = load();

  function load() {
    const raw = readRaw(NOTES_KEY);
    if (!raw) return {};
    try {
      const parsed = JSON.parse(raw);
      if (isPlainObject(parsed)) return parsed;
    } catch { /* 下で退避 */ }
    // 壊れたデータは上書きせずに別名で残しておく
    try { localStorage.setItem(RESCUE_PREFIX + Date.now(), raw); } catch { /* 容量不足など */ }
    return {};
  }

  function write() {
    try {
      localStorage.setItem(NOTES_KEY, JSON.stringify(notes));
      onSaved?.();
      return true;
    } catch (e) {
      onError?.(e);
      return false;
    }
  }

  return {
    get: key => notes[key] ?? '',

    set(key, text) {
      if (text.trim()) notes[key] = text;
      else delete notes[key];
      return write();
    },

    all: () => ({ ...notes }),

    count: () => Object.keys(notes).length,

    /** バックアップの内容を取り込む（同じ日付はバックアップ側で置き換え） */
    restore(incoming) {
      try { localStorage.setItem(RESCUE_PREFIX + 'before-restore', JSON.stringify(notes)); } catch { /* 続行 */ }
      notes = { ...notes, ...incoming };
      return write();
    },

    /** 他のタブ・アプリ窓で変更されたときに読み直す */
    reload() { notes = load(); },

    storageKey: NOTES_KEY,
  };
}

/**
 * 会社の休みの日。予定とは別のキーに ["YYYY-MM-DD", ...] の形で保存します。
 * @param {{ onSaved?: () => void, onError?: (e: unknown) => void }} handlers
 */
export function createOffDayStore({ onSaved, onError } = {}) {
  let days = load();

  function load() {
    try {
      const v = JSON.parse(readRaw(OFF_DAYS_KEY) || '[]');
      return new Set(Array.isArray(v) ? v.filter(k => typeof k === 'string') : []);
    } catch { return new Set(); }
  }

  function write() {
    try {
      localStorage.setItem(OFF_DAYS_KEY, JSON.stringify([...days].sort()));
      onSaved?.();
      return true;
    } catch (e) {
      onError?.(e);
      return false;
    }
  }

  return {
    has: key => days.has(key),

    set(key, off) {
      if (off) days.add(key);
      else days.delete(key);
      return write();
    },

    all: () => [...days].sort(),

    count: () => days.size,

    /** バックアップの内容を取り込む（今の休みに追加） */
    restore(incoming) {
      incoming.forEach(k => days.add(k));
      return write();
    },

    reload() { days = load(); },

    storageKey: OFF_DAYS_KEY,
  };
}

/** 予定以外の設定（最終バックアップ日時など） */
export const meta = {
  get() {
    try {
      const v = JSON.parse(readRaw(META_KEY) || '{}');
      return isPlainObject(v) ? v : {};
    } catch { return {}; }
  },
  update(patch) {
    try { localStorage.setItem(META_KEY, JSON.stringify({ ...meta.get(), ...patch })); } catch { /* 設定は失っても問題なし */ }
  },
};
