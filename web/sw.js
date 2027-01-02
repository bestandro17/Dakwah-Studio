const CACHE_NAME = "tks-studio-stable-v2-72-0";
const APP_SHELL = [
  "./",
  "./index.html",
  "./css/app.css",
  "./js/storage-safe.js",
  "./js/constants.js",
  "./js/app.js",
  "./js/orps-seed.js",
  "./js/engine-governance.js",
  "./manifest.json",
  "./versions.json"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(APP_SHELL))
      .catch((err) => { console.warn("[TKS SW] Cache preload gagal:", err); })
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  event.respondWith(
    fetch(req)
      .then((resp) => {
        if (resp && resp.ok && resp.type === "basic") {
          const clone = resp.clone();
          caches.open(CACHE_NAME)
            .then((cache) => cache.put(req, clone))
            .catch((err) => { console.warn("[TKS SW] Cache update gagal:", err); });
        }
        return resp;
      })
      .catch(() => caches.match(req).then((cached) => cached || caches.match("./index.html")))
  );
});
