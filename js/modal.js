// ダイアログの開閉。Android の「戻る」操作でダイアログが閉じるよう履歴を1つ積みます。

/** @param {HTMLDialogElement} dialog */
export function openModal(dialog) {
  if (dialog.open) return;
  dialog.showModal();
  history.pushState({ modal: dialog.id }, '');

  const onPopState = () => { if (dialog.open) dialog.close(); };
  window.addEventListener('popstate', onPopState);

  dialog.addEventListener('close', () => {
    window.removeEventListener('popstate', onPopState);
    // ボタンで閉じた場合は、積んだ履歴を取り除く
    if (history.state?.modal === dialog.id) history.back();
  }, { once: true });
}

/** 背景（暗い部分）をタップしたら閉じる */
export function closeOnBackdropClick(dialog) {
  dialog.addEventListener('click', e => {
    if (e.target !== dialog) return;
    const r = dialog.getBoundingClientRect();
    const inside = e.clientX >= r.left && e.clientX <= r.right && e.clientY >= r.top && e.clientY <= r.bottom;
    if (!inside) dialog.close();
  });
}
