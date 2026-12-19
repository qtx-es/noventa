// Storage and file helpers the browser build calls: IndexedDB for the diary and the photos, plus pickers.
window.noventaDb = (() => {
  let opened;
  const db = () => opened ||= new Promise((resolve, reject) => {
    const request = indexedDB.open('noventa', 1);
    request.onupgradeneeded = () => { request.result.createObjectStore('kv'); request.result.createObjectStore('photos'); };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
  const run = async (store, mode, work) => {
    const d = await db();
    return new Promise((resolve, reject) => {
      const t = d.transaction(store, mode);
      const r = work(t.objectStore(store));
      t.oncomplete = () => resolve(r && 'result' in r ? r.result : null);
      t.onerror = () => reject(t.error);
      t.onabort = () => reject(t.error);
    });
  };
  const toBase64 = (buffer) => {
    let text = '';
    for (let i = 0; i < buffer.length; i += 0x8000) text += String.fromCharCode.apply(null, buffer.subarray(i, i + 0x8000));
    return btoa(text);
  };
  const bytesToBase64 = async (blob) => toBase64(new Uint8Array(await blob.arrayBuffer()));
  const choose = (accept) => new Promise((resolve) => {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = accept;
    input.onchange = () => resolve(input.files[0] || null);
    input.oncancel = () => resolve(null);
    input.click();
  });
  return {
    get: (key) => run('kv', 'readonly', s => s.get(key)),
    put: (key, value) => run('kv', 'readwrite', s => s.put(value, key)),
    remove: (key) => run('kv', 'readwrite', s => s.delete(key)),
    photoGet: (name) => run('photos', 'readonly', s => s.get(name)),
    photoPut: (name, base64) => run('photos', 'readwrite', s => s.put(base64, name)),
    photoDelete: (name) => run('photos', 'readwrite', s => s.delete(name)),
    photoClear: () => run('photos', 'readwrite', s => s.clear()),
    // Asks for a picture and gives it back as a JPEG of at most `max` pixels on its side, in base64; null if none was chosen.
    pickPhoto: async (max) => {
      const file = await choose('image/*');
      if (!file) return null;
      const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
      const scale = Math.min(1, max / Math.max(bitmap.width, bitmap.height));
      const canvas = document.createElement('canvas');
      canvas.width = Math.round(bitmap.width * scale);
      canvas.height = Math.round(bitmap.height * scale);
      canvas.getContext('2d').drawImage(bitmap, 0, 0, canvas.width, canvas.height);
      const blob = await new Promise(r => canvas.toBlob(r, 'image/jpeg', 0.88));
      return await bytesToBase64(blob);
    },
    // Asks for a text file; null if none was chosen or it is bigger than `limit` bytes.
    pickText: async (limit) => {
      const file = await choose('.json,application/json,text/plain,*/*');
      if (!file || file.size > limit) return null;
      return await file.text();
    },
    // One call to the user's server. Redirects are refused (they would carry the token elsewhere); cookies are never sent.
    request: async (method, url, token, hasBody, bodyBase64, type) => {
      const headers = {};
      if (token) headers['Authorization'] = 'Bearer ' + token;
      if (type) headers['Content-Type'] = type;
      const init = { method, headers, redirect: 'error', credentials: 'omit', cache: 'no-store', signal: AbortSignal.timeout(60000) };
      if (hasBody) init.body = Uint8Array.from(atob(bodyBase64), (c) => c.charCodeAt(0));
      const response = await fetch(url, init);
      return JSON.stringify({ s: response.status, b: toBase64(new Uint8Array(await response.arrayBuffer())) });
    },
    download: (name, text) => {
      const url = URL.createObjectURL(new Blob([text], { type: 'application/json' }));
      const link = document.createElement('a');
      link.href = url; link.download = name; link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    },
  };
})();

// Called by the app once its first screen is drawn.
window.noventaReady = () => { const s = document.getElementById('splash'); s.classList.add('done'); setTimeout(() => s.remove(), 500); };
// WebAssembly GC is what the app needs; without it nothing would draw.
const gc = () => { try { return WebAssembly.validate(new Uint8Array([0,97,115,109,1,0,0,0,1,5,1,95,1,120,0])); } catch (e) { return false; } };
const unsupported = () => { document.getElementById('splash').remove(); document.getElementById('unsupported').style.display = 'flex'; };
if (!gc()) unsupported();
else {
  const script = document.createElement('script');
  script.src = 'noventa.js';
  script.onerror = unsupported;
  document.head.appendChild(script);
}
// Offline use. Not on the development server, where a cache would only get in the way.
if ('serviceWorker' in navigator && (location.hostname !== 'localhost' || location.search.includes('sw'))) {
  navigator.serviceWorker.register('sw.js').then((registration) => {
    const offer = (worker) => {
      document.getElementById('update').style.display = 'flex';
      document.getElementById('reload').onclick = () => worker.postMessage('skip');
    };
    if (registration.waiting && navigator.serviceWorker.controller) offer(registration.waiting);
    registration.addEventListener('updatefound', () => {
      const worker = registration.installing;
      worker.addEventListener('statechange', () => { if (worker.state === 'installed' && navigator.serviceWorker.controller) offer(worker); });
    });
  });
  let reloading = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => { if (!reloading) { reloading = true; location.reload(); } });
}
