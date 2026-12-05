// PWA 関連: Service Worker 登録、インストール、データの永続化

let deferredPrompt = null;
const listeners = new Set();
const notify = () => listeners.forEach(fn => fn());

export function initPwa() {
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(err => console.warn('Service Worker の登録に失敗', err));
    });
  }

  // Chrome（Android）がインストール可能と判断したときに届く。自前のボタンで出すため保留する。
  window.addEventListener('beforeinstallprompt', e => {
    e.preventDefault();
    deferredPrompt = e;
    notify();
  });

  window.addEventListener('appinstalled', () => {
    deferredPrompt = null;
    requestPersistence();
    notify();
  });
}

/** インストール可否が変わったときに呼ばれる */
export const onInstallStateChange = fn => listeners.add(fn);

export const canInstall = () => deferredPrompt !== null;

export const isInstalled = () =>
  matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;

/** インストール画面を表示。インストールされたら true */
export async function promptInstall() {
  const prompt = deferredPrompt;
  if (!prompt) return false;
  deferredPrompt = null;
  notify();
  prompt.prompt();
  const { outcome } = await prompt.userChoice;
  return outcome === 'accepted';
}

/**
 * ブラウザに「このサイトのデータを自動で消さない」よう依頼する。
 * Android の Chrome では、ホーム画面にインストールすると許可されやすい。
 * @returns {Promise<'granted' | 'denied' | 'unsupported'>}
 */
export async function requestPersistence() {
  if (!navigator.storage?.persist) return 'unsupported';
  try {
    if (await navigator.storage.persisted()) return 'granted';
    return (await navigator.storage.persist()) ? 'granted' : 'denied';
  } catch {
    return 'unsupported';
  }
}
