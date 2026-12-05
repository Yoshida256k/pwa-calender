// メニュー（インストール・データ保護・バックアップ）

import { canShareBackup, downloadBackup, parseBackup, shareBackup } from './backup.js';
import { fullDateLabel } from './dates.js';
import { closeOnBackdropClick, openModal } from './modal.js';
import { canInstall, isInstalled, onInstallStateChange, promptInstall, requestPersistence } from './pwa.js';
import { meta } from './store.js';

const $ = id => document.getElementById(id);

function setText(el, text, tone) {
  el.textContent = text;
  el.className = tone ?? '';
}

/**
 * @param {{
 *   store: ReturnType<import('./store.js').createNoteStore>,
 *   offDays: ReturnType<import('./store.js').createOffDayStore>,
 *   onRestored: () => void,
 *   showStatus: (msg: string, opts?: { error?: boolean }) => void,
 * }} deps
 */
export function setupMenu({ store, offDays, onRestored, showStatus }) {
  const dialog = $('menu');

  function refreshInstall() {
    const installBtn = $('menuInstallBtn');
    installBtn.hidden = true;
    if (isInstalled()) {
      setText($('installState'), 'インストール済みです ✓', 'ok');
    } else if (canInstall()) {
      setText($('installState'), '下のボタンを押すと、ホーム画面にアプリとして追加されます。');
      installBtn.hidden = false;
    } else {
      setText($('installState'),
        'Chrome の右上「︙」メニューから「アプリをインストール」または「ホーム画面に追加」を選んでください。');
    }
  }

  async function refreshProtection() {
    const persist = await requestPersistence();
    if (persist === 'granted') {
      setText($('persistState'), '保護されています ✓ 端末が自動で予定を消すことはありません。', 'ok');
    } else if (persist === 'denied') {
      setText($('persistState'),
        'まだ保護されていません。ホーム画面にインストールすると保護されやすくなります。念のためバックアップもおすすめします。', 'warn');
    } else {
      setText($('persistState'), 'この端末では保護の状態を確認できません。定期的なバックアップをおすすめします。');
    }

    const { lastBackupAt } = meta.get();
    const count = store.count();
    setText($('backupState'),
      `保存中の予定: ${count}日分・会社の休み: ${offDays.count()}日 ／ 前回のバックアップ: ${lastBackupAt ? fullDateLabel(new Date(lastBackupAt)) : 'まだありません'}`);
  }

  function refresh() {
    refreshInstall();
    refreshProtection();
    $('shareBtn').hidden = !canShareBackup();
  }

  const backupData = () => ({ notes: store.all(), offDays: offDays.all() });

  const markBackedUp = () => { meta.update({ lastBackupAt: Date.now() }); refreshProtection(); };

  $('menuBtn').addEventListener('click', () => { refresh(); openModal(dialog); });
  closeOnBackdropClick(dialog);
  onInstallStateChange(() => { if (dialog.open) refreshInstall(); });

  $('menuInstallBtn').addEventListener('click', async () => {
    if (await promptInstall()) showStatus('ホーム画面に追加しました');
    refresh();
  });

  $('exportBtn').addEventListener('click', () => {
    downloadBackup(backupData());
    markBackedUp();
    showStatus('バックアップを「ダウンロード」に保存しました');
  });

  $('shareBtn').addEventListener('click', async () => {
    try {
      if (await shareBackup(backupData())) {
        markBackedUp();
        showStatus('バックアップを送りました');
      }
    } catch {
      showStatus('共有できませんでした。「ファイルに保存」をお試しください', { error: true });
    }
  });

  const fileInput = $('importFile');
  $('importBtn').addEventListener('click', () => fileInput.click());
  fileInput.addEventListener('change', async () => {
    const file = fileInput.files?.[0];
    fileInput.value = '';
    if (!file) return;
    try {
      const { notes, offDays: offList } = parseBackup(await file.text());
      const days = Object.keys(notes).length;
      if (days === 0 && offList.length === 0) throw new Error('バックアップに予定が入っていません');
      const summary = `${days}日分の予定${offList.length ? `と会社の休み${offList.length}日` : ''}`;
      const ok = confirm(
        `${summary}を復元します。\n同じ日に今の予定がある場合は、バックアップの内容に置き換わります。\nよろしいですか？`,
      );
      if (!ok) return;
      if (days && !store.restore(notes)) throw new Error('保存できませんでした');
      if (offList.length && !offDays.restore(offList)) throw new Error('保存できませんでした');
      onRestored();
      refreshProtection();
      showStatus(`${summary}を復元しました`);
    } catch (e) {
      showStatus(e instanceof Error ? e.message : '復元できませんでした', { error: true });
    }
  });
}
