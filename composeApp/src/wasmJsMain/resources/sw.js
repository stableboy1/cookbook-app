// Offline support: every file of the app is kept in a cache. Online, the newest version is
// fetched first (so updates arrive right away); offline, the cached copy is used.
const CACHE = 'cookbook-app-v1';

// A newer worker waits until the app is closed. Taking over while the app is still loading through the
// old one breaks off its downloads on iPhone/iPad ("Load failed" on the first start after an update).
self.addEventListener('install', () => { if (!self.registration.active) self.skipWaiting(); });
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));

// From index.html after the first start: files the page loaded before this worker was running.
self.addEventListener('message', (event) => {
  const urls = event.data && event.data.keep;
  if (!Array.isArray(urls)) return;
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    for (const u of urls) {
      if (new URL(u).origin !== self.location.origin || await cache.match(u)) continue;
      try { const res = await fetch(u); if (res.ok) await cache.put(u, res); } catch (e) { /* next time */ }
    }
  })());
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  const url = new URL(req.url);
  if (req.method !== 'GET' || url.origin !== self.location.origin || url.pathname.startsWith('/api/') || url.searchParams.has('fresh')) return;
  if (!url.pathname.startsWith(new URL('./', self.registration.scope).pathname)) return;
  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
    try {
      const res = await fetch(req);
      if (res.ok) cache.put(req, res.clone());
      return res;
    } catch (e) {
      const hit = await cache.match(req, { ignoreSearch: true });
      if (hit) return hit;
      if (req.mode === 'navigate') {
        const index = await cache.match('./index.html') || await cache.match('./');
        if (index) return index;
      }
      throw e;
    }
  })());
});

// Push notifications from friends (likes, comments, messages): shown even when the app is closed.
self.addEventListener('push', (event) => {
  let p = {};
  try { p = event.data ? event.data.json() : {}; } catch (e) { p = { body: event.data ? event.data.text() : '' }; }
  event.waitUntil(self.registration.showNotification(p.title || 'Yummi', {
    body: p.body || '',
    icon: 'icon-192.png',
    tag: p.id || undefined,
    data: { open: p.open || 'notifications' },
  }));
});

// Tapped: bring the app forward (or open it) on the Feed.
self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const open = (event.notification.data && event.notification.data.open) || 'notifications';
  event.waitUntil((async () => {
    const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
    for (const w of windows) {
      if (w.url.startsWith(self.registration.scope)) {
        w.postMessage({ open });
        return w.focus();
      }
    }
    return self.clients.openWindow(new URL('./?open=' + encodeURIComponent(open), self.registration.scope).href);
  })());
});
