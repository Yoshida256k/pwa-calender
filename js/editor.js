// 予定の入力画面

import { addDays, dayLabel, toKey } from './dates.js';
import { closeOnBackdropClick, openModal } from './modal.js';

/**
 * @param {{
 *   store: ReturnType<import('./store.js').createNoteStore>,
 *   onChange: () => void,
 *   onNavigate: (date: Date) => void,
 * }} deps
 */
export function createEditor({ store, onChange, onNavigate }) {
  const dialog = document.getElementById('editor');
  const title = document.getElementById('editorTitle');
  const text = document.getElementById('editorText');
  let current = new Date();

  function show(date) {
    current = date;
    title.textContent = dayLabel(date);
    text.value = store.get(toKey(date));
  }

  function navigate(days) {
    show(addDays(current, days));
    onNavigate(current);
  }

  function focusText() {
    text.focus();
    text.setSelectionRange(text.value.length, text.value.length);
  }

  text.addEventListener('input', () => {
    store.set(toKey(current), text.value);
    onChange();
  });

  document.getElementById('editorPrev').addEventListener('click', () => navigate(-1));
  document.getElementById('editorNext').addEventListener('click', () => navigate(1));

  document.getElementById('editorClear').addEventListener('click', () => {
    if (!text.value) return focusText();
    if (!confirm(`${dayLabel(current)}の予定を消去しますか？`)) return;
    text.value = '';
    store.set(toKey(current), '');
    onChange();
    focusText();
  });

  closeOnBackdropClick(dialog);

  return {
    open(date) {
      show(date);
      openModal(dialog);
      // 空の日はすぐ入力できるようにキーボードを出す。予定がある日はまず内容を見せる。
      if (!text.value) focusText();
      else dialog.focus();
    },
  };
}
