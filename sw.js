// Service Worker: オフラインでも開けるようにアプリのファイルを保存しておく
//
// 方針: ネット優先。つながれば最新版を表示してキャッシュも更新し、
// つながらない・遅い（3 秒以上）ときは保存済みのファイルで表示する。
// ファイルを追加・削除したら APP_FILES を直し、CACHE_VERSION を上げること。

const CACHE_VERSION = 'v5';
const CACHE_PREFIX = 'my-calendar-pwa-';
const CACHE = CACHE_PREFIX + CACHE_VERSION;
const NETWORK_TIMEOUT_MS = 3000;

const APP_FILES = [
  './',
  './index.html',
  './manifest.webmanifest',
  './css/style.css',
  './js/app.js',
  './js/backup.js',
  './js/calendar-view.js',
  './js/dates.js',
  './js/editor.js',
  './js/holidays.js',
  './js/menu.js',
  './js/modal.js',
  './js/pwa.js',
  './js/store.js',
  './js/swipe.js',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-192.png',
  './icons/icon-maskable-512.png',
];

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE)
      .then(cache => cache.addAll(APP_FILES.map(url => new Request(url, { cache: 'reload' }))))
      .then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(
        keys.filter(k => k.startsWith(CACHE_PREFIX) && k !== CACHE).map(k => caches.delete(k)),
      ))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', event => {
  const { request } = event;
  const url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== self.location.origin) return;
  // アプリ版のダウンロードページと APK はキャッシュしない
  if (url.pathname.includes('/download/')) return;
  event.respondWith(networkFirst(request));
});

async function networkFirst(request) {
  const cache = await caches.open(CACHE);
  const isPage = request.mode === 'navigate';
  const cacheKey = isPage ? './index.html' : request;

  const network = fetch(isPage ? request.url : request, { cache: 'no-cache' }).then(response => {
    if (response.ok) cache.put(cacheKey, response.clone());
    return response;
  });
  network.catch(() => { /* オフライン時はキャッシュで対応 */ });

  const timeout = new Promise(resolve => setTimeout(resolve, NETWORK_TIMEOUT_MS, null));
  try {
    const response = await Promise.race([network, timeout]);
    if (response) return response;
  } catch { /* オフライン */ }

  const cached = await cache.match(cacheKey, { ignoreSearch: true });
  return cached || network;
}
