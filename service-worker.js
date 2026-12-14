/* ===== واتس مباشر — Service Worker v7 ===== */
const CACHE = 'whatsdirect-v7';

/* الأصول الأساسية: تُخزَّن عند التثبيت (لا يفشل التثبيت إن نقص ملف اختياري) */
const CORE = [
  './',
  './index.html',
  './manifest.json',
  './lang.js',
  './icon.png',
  './icon-192.png',
  './icon-512.png'
];

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE).then(cache =>
      Promise.all(CORE.map(url =>
        cache.add(url).catch(() => {})
      ))
    ).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', event => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return; // لا نتدخل في الخطوط الخارجية وغيرها

  // صفحات التطبيق: الشبكة أولًا لضمان أحدث نسخة، والكاش احتياطًا دون إنترنت
  if (req.mode === 'navigate') {
    event.respondWith(
      fetch(req)
        .then(res => {
          const copy = res.clone();
          caches.open(CACHE).then(cache => cache.put('./index.html', copy)).catch(() => {});
          return res;
        })
        .catch(() => caches.match('./index.html').then(hit => hit || caches.match('./')))
    );
    return;
  }

  // الأصول الثابتة: الكاش أولًا للسرعة والعمل دون إنترنت
  event.respondWith(
    caches.match(req).then(hit => hit || fetch(req).then(res => {
      if (res && res.ok) {
        const copy = res.clone();
        caches.open(CACHE).then(cache => cache.put(req, copy)).catch(() => {});
      }
      return res;
    }).catch(() => hit))
  );
});
