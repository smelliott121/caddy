// Caddy offline support. The app itself is cached so it opens with no signal on the course;
// weather and map data still need a connection, and Caddy falls back to what it last saved.
const VERSION = "caddy-v3";
const SHELL = ["./", "index.html", "oga-core.js", "manifest.webmanifest", "icons/caddy-192.png", "icons/caddy-512.png", "icons/apple-touch-icon.png"];
const LIBS = /^https:\/\/(cdnjs\.cloudflare\.com|fonts\.googleapis\.com|fonts\.gstatic\.com)\//;
const TILES = /^https:\/\/server\.arcgisonline\.com\//;
const MAX_TILES = 600;

self.addEventListener("install", e => {
  e.waitUntil(caches.open(VERSION).then(c => c.addAll(SHELL.map(u => new Request(u, {cache: "reload"})))).then(() => self.skipWaiting()));
});

self.addEventListener("activate", e => {
  e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== VERSION && k !== "caddy-tiles").map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

// Network first for the app, with a short timeout so weak signal on the course doesn't leave you waiting.
async function networkFirst(req){
  const cache = await caches.open(VERSION);
  try {
    const res = await Promise.race([fetch(req, {cache: "no-cache"}), new Promise((_, no) => setTimeout(() => no(new Error("slow")), 3500))]);
    if (res && res.ok) cache.put(req, res.clone());
    return res;
  } catch(e){
    return (await cache.match(req, {ignoreSearch: true})) || (await cache.match("index.html")) || Response.error();
  }
}

async function staleWhileRevalidate(req, name){
  const cache = await caches.open(name);
  const hit = await cache.match(req);
  const net = fetch(req).then(res => { if (res && (res.ok || res.type === "opaque")) cache.put(req, res.clone()); return res; }).catch(() => null);
  return hit || (await net) || Response.error();
}

async function tile(req){
  const cache = await caches.open("caddy-tiles");
  const hit = await cache.match(req);
  if (hit) return hit;
  try {
    const res = await fetch(req);
    if (res && (res.ok || res.type === "opaque")){
      await cache.put(req, res.clone());
      const keys = await cache.keys();
      for (let i = 0; i < keys.length - MAX_TILES; i++) await cache.delete(keys[i]);
    }
    return res;
  } catch(e){ return Response.error(); }
}

self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET") return;
  const url = req.url;
  if (url.startsWith(self.registration.scope)) e.respondWith(networkFirst(req));
  else if (LIBS.test(url)) e.respondWith(staleWhileRevalidate(req, VERSION));
  else if (TILES.test(url)) e.respondWith(tile(req));
  // Weather, elevation and OpenStreetMap calls go straight to the network.
});
