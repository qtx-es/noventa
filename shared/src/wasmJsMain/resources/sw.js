// Offline use: what the app is made of is kept the first time it is loaded, and served from there.
const CACHE = 'noventa-__BUILD__';
const BASE = ['app.css', 'loader.js', 'install.js', 'i18n.js', './', 'index.html', 'noventa.js', 'manifest.webmanifest', 'favicon.svg', 'icon-192.png', 'icon-512.png'];

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(BASE.map((u) => new Request(u, { cache: 'reload' })))));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k)))).then(() => self.clients.claim()),
  );
});

// The page asks for the new version when the person agrees.
self.addEventListener('message', (event) => { if (event.data === 'skip') self.skipWaiting(); });

self.addEventListener('fetch', (event) => {
  const request = event.request;
  const url = new URL(request.url);
  // Only the app's own files; the user's server (sync) always goes to the network.
  if (request.method !== 'GET' || url.origin !== self.location.origin) return;
  // The presentation site shares the address; it is not part of the app.
  if (url.pathname.startsWith('/info/') || url.pathname.startsWith('/app/')) return;
  event.respondWith(
    caches.open(CACHE).then(async (cache) => {
      const hit = await cache.match(request, { ignoreSearch: true });
      if (hit) return hit;
      const response = await fetch(request);
      if (response.ok) cache.put(request, response.clone());
      return response;
    }).catch(() => caches.match('index.html')),
  );
});
