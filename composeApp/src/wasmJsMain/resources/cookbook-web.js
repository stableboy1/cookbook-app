// Browser helpers for the cookbook web app (iPhone/iPad). The Kotlin code calls these through
// globalThis.cookbookWeb. Bytes cross the boundary as base64 strings; everything slow returns a Promise.
(function () {
  'use strict';

  const MAX_SIDE = 1600;
  const MAX_PHOTO_BYTES = 8 * 1024 * 1024;
  const MAX_TEXT_BYTES = 3 * 1024 * 1024;
  const MAX_ZIP_BYTES = 300 * 1024 * 1024;

  // ---------- base64 ----------
  function toB64(bytes) {
    let s = '';
    for (let i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
    return btoa(s);
  }
  function fromB64(b64) {
    const s = atob(b64);
    const out = new Uint8Array(s.length);
    for (let i = 0; i < s.length; i++) out[i] = s.charCodeAt(i);
    return out;
  }
  const newName = () => (crypto.randomUUID ? crypto.randomUUID() : (Date.now() + '-' + Math.random().toString(36).slice(2))) + '.jpg';

  // ---------- photos in IndexedDB ----------
  let dbPromise = null;
  function db() {
    if (!dbPromise) {
      dbPromise = new Promise((resolve, reject) => {
        const req = indexedDB.open('cookbook-photos', 1);
        req.onupgradeneeded = () => req.result.createObjectStore('photos');
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
      });
    }
    return dbPromise;
  }
  async function tx(mode, fn) {
    const d = await db();
    return new Promise((resolve, reject) => {
      const t = d.transaction('photos', mode);
      const result = fn(t.objectStore('photos'));
      t.oncomplete = () => resolve(result && 'result' in result ? result.result : undefined);
      t.onerror = () => reject(t.error);
      t.onabort = () => reject(t.error);
    });
  }
  // Stored as { bytes: ArrayBuffer, time: epoch ms } (ArrayBuffer, not Blob: older iOS had Blob-in-IDB bugs).
  const putBytes = (name, bytes) => tx('readwrite', (s) => s.put({ bytes: bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), time: Date.now() }, name));
  async function getBytes(name) {
    const v = await tx('readonly', (s) => s.get(name));
    return v && v.bytes ? new Uint8Array(v.bytes) : null;
  }

  // ---------- images ----------
  async function decode(bytes) {
    const blob = new Blob([bytes]);
    if (self.createImageBitmap) {
      try { return await createImageBitmap(blob, { imageOrientation: 'from-image' }); } catch (e) { /* fall back */ }
    }
    const url = URL.createObjectURL(blob);
    try {
      const img = new Image();
      img.src = url;
      await img.decode();
      return img;
    } finally {
      URL.revokeObjectURL(url);
    }
  }
  const sizeOf = (img) => ({ w: img.naturalWidth || img.width, h: img.naturalHeight || img.height });

  function canvasJpeg(canvas, quality) {
    return new Promise((resolve, reject) =>
      canvas.toBlob((b) => (b ? b.arrayBuffer().then((a) => resolve(new Uint8Array(a)), reject) : reject(new Error('encode'))), 'image/jpeg', quality));
  }

  /** Draws [sx, sy, sw, sh] of the image scaled so its longest side is at most maxSide; returns JPEG bytes. */
  async function render(img, sx, sy, sw, sh, maxSide, quality) {
    const scale = Math.min(1, maxSide / Math.max(sw, sh));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(sw * scale));
    canvas.height = Math.max(1, Math.round(sh * scale));
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#fff';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.drawImage(img, sx, sy, sw, sh, 0, 0, canvas.width, canvas.height);
    const out = await canvasJpeg(canvas, quality);
    canvas.width = canvas.height = 0; // frees memory on iOS
    return out;
  }

  /** Loads a script once (for parts of the app that are only needed now and then). */
  function loadScript(src) {
    return new Promise((resolve, reject) => {
      const el = document.createElement('script');
      el.src = src;
      el.onload = resolve;
      el.onerror = () => { el.remove(); reject(new Error('Could not load ' + src)); };
      document.head.appendChild(el);
    });
  }

  /** Any picture (jpeg/png/webp/heic as far as the browser reads it) -> stored JPEG of at most 1600 px. */
  async function storePicture(bytes, maxSide) {
    if (!bytes || bytes.length === 0 || bytes.length > 40 * 1024 * 1024) throw new Error('size');
    const img = await decode(bytes);
    const { w, h } = sizeOf(img);
    const jpeg = await render(img, 0, 0, w, h, maxSide || MAX_SIDE, 0.85);
    if (img.close) img.close();
    const name = newName();
    await putBytes(name, jpeg);
    return name;
  }

  // ---------- file pickers ----------
  // Must be called straight from a tap (browsers only open pickers for a user action).
  function pick(accept, multiple, capture) {
    return new Promise((resolve) => {
      const input = document.createElement('input');
      input.type = 'file';
      input.accept = accept;
      input.multiple = !!multiple;
      if (capture) input.setAttribute('capture', 'environment');
      input.style.display = 'none';
      let done = false;
      const finish = (files) => {
        if (done) return;
        done = true;
        input.remove();
        resolve(files);
      };
      input.addEventListener('change', () => finish(Array.from(input.files || [])));
      input.addEventListener('cancel', () => finish([]));
      document.body.appendChild(input);
      input.click();
    });
  }

  // ---------- zip (stored entries out; stored + deflate in) ----------
  const CRC_TABLE = (() => {
    const t = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
      t[n] = c >>> 0;
    }
    return t;
  })();
  function crc32(bytes) {
    let c = 0xffffffff;
    for (let i = 0; i < bytes.length; i++) c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  }

  function zip(entries) {
    const enc = new TextEncoder();
    const parts = [];
    const central = [];
    let offset = 0;
    for (const { name, bytes } of entries) {
      const nameBytes = enc.encode(name);
      const crc = crc32(bytes);
      const local = new DataView(new ArrayBuffer(30));
      local.setUint32(0, 0x04034b50, true);
      local.setUint16(4, 20, true);
      local.setUint16(6, 0x0800, true); // UTF-8 names
      local.setUint32(14, crc, true);
      local.setUint32(18, bytes.length, true);
      local.setUint32(22, bytes.length, true);
      local.setUint16(26, nameBytes.length, true);
      parts.push(new Uint8Array(local.buffer), nameBytes, bytes);
      const c = new DataView(new ArrayBuffer(46));
      c.setUint32(0, 0x02014b50, true);
      c.setUint16(4, 20, true);
      c.setUint16(6, 20, true);
      c.setUint16(8, 0x0800, true);
      c.setUint32(16, crc, true);
      c.setUint32(20, bytes.length, true);
      c.setUint32(24, bytes.length, true);
      c.setUint16(28, nameBytes.length, true);
      c.setUint32(42, offset, true);
      central.push(new Uint8Array(c.buffer), nameBytes);
      offset += 30 + nameBytes.length + bytes.length;
    }
    const centralSize = central.reduce((n, p) => n + p.length, 0);
    const end = new DataView(new ArrayBuffer(22));
    end.setUint32(0, 0x06054b50, true);
    end.setUint16(8, entries.length, true);
    end.setUint16(10, entries.length, true);
    end.setUint32(12, centralSize, true);
    end.setUint32(16, offset, true);
    return new Blob([...parts, ...central, new Uint8Array(end.buffer)], { type: 'application/zip' });
  }

  async function inflateRaw(bytes, limit) {
    if (!self.DecompressionStream) throw new Error('unzip');
    const stream = new Blob([bytes]).stream().pipeThrough(new DecompressionStream('deflate-raw'));
    const reader = stream.getReader();
    const chunks = [];
    let total = 0;
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.length;
      if (total > limit) { reader.cancel(); throw new Error('too large'); }
      chunks.push(value);
    }
    const out = new Uint8Array(total);
    let at = 0;
    for (const c of chunks) { out.set(c, at); at += c.length; }
    return out;
  }

  /** Reads a zip through its central directory (works for zips written with data descriptors). */
  async function unzip(bytes, wanted) {
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
    let eocd = -1;
    for (let i = bytes.length - 22; i >= Math.max(0, bytes.length - 22 - 65535); i--) {
      if (view.getUint32(i, true) === 0x06054b50) { eocd = i; break; }
    }
    if (eocd < 0) throw new Error('not a zip');
    const count = view.getUint16(eocd + 10, true);
    let p = view.getUint32(eocd + 16, true);
    const dec = new TextDecoder();
    const out = [];
    for (let i = 0; i < count; i++) {
      if (view.getUint32(p, true) !== 0x02014b50) throw new Error('bad zip');
      const method = view.getUint16(p + 10, true);
      const compSize = view.getUint32(p + 20, true);
      const size = view.getUint32(p + 24, true);
      const nameLen = view.getUint16(p + 28, true);
      const extraLen = view.getUint16(p + 30, true);
      const commentLen = view.getUint16(p + 32, true);
      const localOffset = view.getUint32(p + 42, true);
      const name = dec.decode(bytes.subarray(p + 46, p + 46 + nameLen));
      p += 46 + nameLen + extraLen + commentLen;
      if (name.endsWith('/') || !wanted(name)) continue;
      const limit = name.endsWith('.json') ? MAX_TEXT_BYTES * 10 : MAX_PHOTO_BYTES;
      if (size > limit) continue;
      const lNameLen = view.getUint16(localOffset + 26, true);
      const lExtraLen = view.getUint16(localOffset + 28, true);
      const start = localOffset + 30 + lNameLen + lExtraLen;
      const data = bytes.subarray(start, start + compSize);
      if (method === 0) out.push({ name, bytes: data });
      else if (method === 8) out.push({ name, bytes: await inflateRaw(data, limit) });
    }
    return out;
  }

  // ---------- saving and sharing files ----------
  function download(blob, fileName) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 60000);
  }

  async function shareFiles(files, title, text) {
    if (navigator.canShare && navigator.share && navigator.canShare({ files })) {
      try {
        await navigator.share({ files, title, text });
        return 'shared';
      } catch (e) {
        return e && e.name === 'AbortError' ? 'cancelled' : 'failed';
      }
    }
    return 'unsupported';
  }

  async function exportZip(recipesJson, photosJson) {
    const enc = new TextEncoder();
    const entries = [{ name: 'recipes.json', bytes: enc.encode(recipesJson) }];
    const photos = JSON.parse(photosJson); // zip entry -> stored photo name
    for (const entry of Object.keys(photos)) {
      const bytes = await getBytes(photos[entry]);
      if (bytes) entries.push({ name: entry, bytes });
    }
    return zip(entries);
  }

  // ---------- timer sound (Web Audio; unlocked by the first tap) ----------
  let audio = null;
  let ringing = null;
  function unlockAudio() {
    try {
      if (!audio) audio = new (self.AudioContext || self.webkitAudioContext)();
      if (audio.state === 'suspended') audio.resume();
    } catch (e) { /* no sound then */ }
  }
  document.addEventListener('pointerdown', unlockAudio, { capture: true, passive: true });
  function beep() {
    if (!audio) return;
    const t = audio.currentTime;
    for (let i = 0; i < 3; i++) {
      const o = audio.createOscillator();
      const g = audio.createGain();
      o.frequency.value = 880;
      g.gain.setValueAtTime(0.0001, t + i * 0.25);
      g.gain.exponentialRampToValueAtTime(0.4, t + i * 0.25 + 0.02);
      g.gain.exponentialRampToValueAtTime(0.0001, t + i * 0.25 + 0.18);
      o.connect(g).connect(audio.destination);
      o.start(t + i * 0.25);
      o.stop(t + i * 0.25 + 0.2);
    }
  }

  let wakeLock = null;
  let wantWake = false;
  async function requestWake() {
    try {
      if (wantWake && navigator.wakeLock && document.visibilityState === 'visible') wakeLock = await navigator.wakeLock.request('screen');
    } catch (e) { /* not allowed now */ }
  }
  document.addEventListener('visibilitychange', () => { if (wantWake && !wakeLock) requestWake(); });

  // ---------- text boxes ----------
  // Text fields are real browser text boxes (see AppTextField.web.kt); give them the app's font.
  try {
    const dir = 'composeResources/io.github.stableboy1.cookbook.resources/font/';
    const css = [400, 600, 700, 800].map((w) =>
      `@font-face{font-family:CookbookSans;font-weight:${w};font-display:swap;src:url(${dir}nunito_${w}.ttf) format('truetype')}`).join('');
    const st = document.createElement('style');
    st.textContent = css + 'input[data-cookbook-field]::placeholder,textarea[data-cookbook-field]::placeholder{color:transparent}';
    document.head.appendChild(st);
  } catch (e) { /* default font */ }

  // Text boxes let touches pass through to the app (so swipes scroll), which means the browser never
  // focuses them itself. A tap (finger down and up without moving) on a text box focuses it here,
  // inside the touch event, the only moment iOS agrees to open the keyboard.
  (function () {
    const SLOP = 10;
    let start = null;
    const fields = () => [...document.querySelectorAll('[data-cookbook-field]')];
    // The text box the app saw pressed during this touch (a dialog on top gets the press instead).
    function pressedSince(at) {
      let best = null, bestAt = 0;
      for (const f of fields()) {
        const t = +(f.dataset.pressAt || 0);
        if (!f.disabled && t >= at - 20 && t > bestAt) { best = f; bestAt = t; }
      }
      return best;
    }
    addEventListener('touchstart', (e) => {
      const t = e.touches.length === 1 ? e.touches[0] : null;
      start = t ? { x: t.clientX, y: t.clientY, at: Date.now() } : null;
    }, { capture: true, passive: true });
    addEventListener('touchmove', (e) => {
      const t = e.touches[0];
      if (start && t && Math.hypot(t.clientX - start.x, t.clientY - start.y) > SLOP) start = null;
    }, { capture: true, passive: true });
    addEventListener('touchend', (e) => {
      const s = start; start = null;
      if (!s || Date.now() - s.at > 1000) return;
      const f = pressedSince(s.at);
      if (!f || f === document.activeElement) return; // a tap in the focused box: the browser places the cursor
      f.focus({ preventScroll: true });
      // No follow-up mouse events: their default would move focus back to the app's frame.
      e.preventDefault();
    }, { capture: true, passive: false });
    // Mouse (desktop browsers): same, on mouse up.
    addEventListener('mousedown', (e) => { start = e.sourceCapabilities && e.sourceCapabilities.firesTouchEvents ? null : { x: e.clientX, y: e.clientY, at: Date.now(), mouse: true }; }, true);
    addEventListener('mouseup', (e) => {
      const s = start; if (!s || !s.mouse) return; start = null;
      if (Math.hypot(e.clientX - s.x, e.clientY - s.y) > SLOP) return;
      const f = pressedSince(s.at);
      if (f && f !== document.activeElement) setTimeout(() => f.focus({ preventScroll: true }), 0);
    }, true);
  })();

  // The database worker says when it could only keep recipes in memory.
  try {
  // A full-screen message with one or two buttons (above the app, which can't be used meanwhile).
  function notice(t, onGo, onOther) {
    document.getElementById('cookbook-notice')?.remove();
    const box = document.createElement('div');
    box.id = 'cookbook-notice';
    box.setAttribute('role', 'alertdialog');
    box.style.cssText = 'position:fixed;inset:0;z-index:20;display:flex;align-items:center;justify-content:center;padding:24px;' +
      'background:rgba(20,24,20,.55);font:16px -apple-system,system-ui,sans-serif';
    const card = document.createElement('div');
    card.style.cssText = 'max-width:22em;background:#FEF8E2;color:#1f2a1f;border-radius:20px;padding:22px;box-shadow:0 10px 30px rgba(0,0,0,.25)';
    const h = document.createElement('h2'); h.textContent = t.title; h.style.cssText = 'margin:0 0 8px;font-size:20px';
    const p = document.createElement('p'); p.textContent = t.body; p.style.cssText = 'margin:0 0 18px;line-height:1.45';
    const go = document.createElement('button'); go.textContent = t.go;
    go.style.cssText = 'display:block;width:100%;min-height:48px;border:0;border-radius:24px;background:#6B8A66;color:#fff;font-weight:600;font-size:16px;font-family:inherit';
    go.onclick = onGo;
    card.append(h, p);
    if (t.detail) {
      const d = document.createElement('p'); d.textContent = t.detail;
      d.style.cssText = 'margin:-10px 0 16px;font-size:12px;color:#5b6b58;word-break:break-word';
      card.append(d);
    }
    card.append(go);
    if (t.other) {
      const o = document.createElement('button'); o.textContent = t.other;
      o.style.cssText = 'display:block;width:100%;min-height:44px;margin-top:8px;border:0;background:none;color:#4E6E4B;font-size:15px;font-family:inherit;text-decoration:underline';
      o.onclick = onOther;
      card.append(o);
    }
    box.append(card);
    document.documentElement.appendChild(box);
  }

    const storageChannel = new BroadcastChannel('cookbook-storage');
    addEventListener('pagehide', () => {
      if (globalThis.cookbookInstance) storageChannel.postMessage({ closeOwn: true, instance: globalThis.cookbookInstance });
    });
    addEventListener('pageshow', (e) => { if (e.persisted) location.reload(); });
    storageChannel.onmessage = (e) => {
      const m = e.data || {};
      if (m.instance && m.instance !== globalThis.cookbookInstance) return; // about another copy of the app
      const nl = /^nl/.test(navigator.language);
      if (m.memoryOnly && !document.getElementById('storage-warning')) {
        const div = document.createElement('div');
        div.id = 'storage-warning';
        div.setAttribute('role', 'alert');
        div.textContent = nl
          ? 'Deze browser kan je recepten niet bewaren (bv. Privénavigatie). Wat je nu toevoegt, verdwijnt.'
          : 'This browser can’t keep your recipes (Private Browsing?). Anything you add now will be lost.';
        div.style.cssText = 'position:fixed;left:8px;right:8px;bottom:8px;z-index:10;padding:12px 14px;border-radius:14px;' +
          'background:#7a2e1f;color:#fff;font:15px -apple-system,system-ui,sans-serif;box-shadow:0 4px 16px rgba(0,0,0,.25)';
        div.onclick = () => div.remove();
        document.documentElement.appendChild(div); // body holds Compose's shadow root, so its children don't show
      }
      if (m.locked) {
        // Never start empty: explain and ask. "stuck" = no other copy runs, but Safari still holds the files.
        if (m.reason) console.warn('cookbook storage: ' + m.reason + (m.stuck ? ' (stuck)' : ''));
        const detail = m.reason ? (nl ? 'Details: ' : 'Details: ') + m.reason : '';
        notice(m.stuck
          ? (nl
            ? { title: 'Safari houdt je recepten nog vast', body: 'Een eerder geopende versie heeft de receptbestanden niet vrijgegeven. Sluit Safari helemaal (veeg het weg in de appkiezer), open het kookboek opnieuw en tik op Opnieuw proberen. Je recepten zijn niet weg.', go: 'Opnieuw proberen', other: 'Verder zonder opslaan', detail }
            : { title: 'Safari is still holding your recipes', body: 'An earlier copy didn’t let go of the recipe files. Close Safari completely (swipe it away in the app switcher), open the cookbook again and tap Try again. Your recipes are not lost.', go: 'Try again', other: 'Continue without saving', detail })
          : (nl
            ? { title: 'Je recepten zijn nog open in een ander venster', body: 'Sluit andere tabbladen met het kookboek (of veeg de oude app weg in de appkiezer) en tik op Opnieuw proberen.', go: 'Opnieuw proberen', other: 'Verder zonder opslaan', detail }
            : { title: 'Your recipes are still open in another window', body: 'Close other tabs with the cookbook (or swipe the old app away in the app switcher), then tap Try again.', go: 'Try again', other: 'Continue without saving', detail }),
          () => location.reload(),
          () => { try { sessionStorage.setItem('cookbook-memory', '1'); } catch (x) {} location.reload(); });
      }
      if (m.movedAway) {
        notice(nl
          ? { title: 'Het kookboek is in een ander venster geopend', body: 'Je recepten zijn daar nu. Tik hieronder om hier verder te gaan.', go: 'Hier verdergaan' }
          : { title: 'The cookbook was opened in another window', body: 'Your recipes are there now. Tap below to continue here instead.', go: 'Continue here' },
          () => location.reload());
      }
    };
  } catch (e) { /* old browser */ }

  function fail(e) {
    console.warn('cookbookWeb', e);
    return null;
  }

  // ---------- updates ----------
  // An iPhone/iPad keeps a Home Screen app in memory for days, so a new version used to need a force
  // close (sometimes two). The app now asks the site for the newest build itself, at the start and each
  // time you come back to it. Still loading: it restarts with the new files. In use: a bar with one button.
  const buildOf = (v) => parseInt((/(\d+)$/.exec(String(v || '')) || [])[1], 10);
  // Past the browser's own cache for the files with a fixed name (the rest have a new name in each build).
  function applyUpdate() {
    const files = ['./', 'index.html', 'version.js', 'cookbook-web.js', 'cookbook.js', 'db-worker.mjs'];
    return Promise.all(files.map((f) => fetch(f, { cache: 'reload' }).then((r) => r.arrayBuffer()))).then(() => location.reload());
  }
  function updateBar(build) {
    document.getElementById('cookbook-update')?.remove();
    const nl = /^nl/i.test(navigator.language);
    const bar = document.createElement('div');
    bar.id = 'cookbook-update';
    bar.setAttribute('role', 'status');
    bar.style.cssText = 'position:fixed;left:12px;right:12px;top:calc(env(safe-area-inset-top, 0px) + 8px);z-index:12;max-width:30em;margin:0 auto;' +
      'display:flex;align-items:center;gap:8px;padding:8px 8px 8px 16px;border-radius:20px;background:#3E5A3B;color:#fff;' +
      'font:15px -apple-system,system-ui,sans-serif;box-shadow:0 6px 20px rgba(0,0,0,.25)';
    const text = document.createElement('span');
    text.textContent = nl ? 'Er is een nieuwe versie van Yummi.' : 'There’s a new version of Yummi.';
    text.style.cssText = 'flex:1;line-height:1.3';
    const go = document.createElement('button');
    go.textContent = nl ? 'Bijwerken' : 'Update';
    go.style.cssText = 'min-height:44px;padding:0 18px;border:0;border-radius:22px;background:#FEF8E2;color:#22351F;font:600 15px -apple-system,system-ui,sans-serif';
    go.onclick = () => {
      go.disabled = true;
      go.textContent = '…';
      applyUpdate().catch(() => updateBar(build)); // no connection: the button comes back
    };
    const close = document.createElement('button');
    close.textContent = '✕';
    close.setAttribute('aria-label', 'Later');
    close.style.cssText = 'width:44px;min-height:44px;padding:0;border:0;background:none;color:#fff;font-size:17px';
    close.onclick = () => { bar.remove(); laterBuild = build; };
    bar.append(text, go, close);
    document.documentElement.appendChild(bar);
  }
  let laterBuild = 0, checkedAt = 0;
  async function checkForUpdate(retry) {
    const mine = buildOf(globalThis.cookbookVersion);
    if (!mine || Date.now() - checkedAt < 30000 && !retry) return;
    checkedAt = Date.now();
    try {
      const res = await fetch('version.js?fresh=' + Date.now(), { cache: 'no-store' });
      const newest = res.ok ? buildOf((/"([^"]+)"/.exec(await res.text()) || [])[1]) : 0;
      if (!(newest > mine) || newest === laterBuild) return;
      // Once per build: if the restart still shows old files, the bar takes over instead of a loop.
      const key = 'cookbook-updated-to';
      if (!globalThis.cookbookStarted && sessionStorage.getItem(key) !== String(newest)) {
        sessionStorage.setItem(key, String(newest));
        await applyUpdate();
      } else updateBar(newest);
    } catch (e) {
      // Just back from the background the connection can need a moment.
      if (!retry) setTimeout(() => checkForUpdate(true), 5000);
    }
  }
  checkForUpdate();
  addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') checkForUpdate(); });
  addEventListener('focus', () => checkForUpdate());

  // ---------- push notifications (Web Push; on iPhone/iPad only from the Home Screen) ----------
  // Which screen a tapped notification asked for: from the address (new window) or the worker.
  let pendingOpen = null;
  try { pendingOpen = new URLSearchParams(location.search).get('open'); } catch (e) { /* none */ }
  try {
    navigator.serviceWorker.addEventListener('message', (e) => { if (e.data && e.data.open) pendingOpen = String(e.data.open); });
  } catch (e) { /* no workers */ }
  let pushAsk = null;
  function b64urlBytes(s) {
    const b64 = (s + '==='.slice((s.length + 3) % 4)).replace(/-/g, '+').replace(/_/g, '/');
    return fromB64(b64);
  }
  const isApple = () => /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.maxTouchPoints > 1 && /Mac/.test(navigator.userAgent));
  const standalone = () => navigator.standalone === true || (window.matchMedia && matchMedia('(display-mode: standalone)').matches);

  globalThis.cookbookWeb = {
    // Photos
    photoGet: (name) => getBytes(name).then((b) => (b ? toB64(b) : null), fail),
    photoDelete: (name) => tx('readwrite', (s) => s.delete(name)).then(() => true, fail),
    /** Deletes photos not named in keepJson (a JSON array) that are older than olderThanMs. */
    photoCleanUp: async (keepJson, olderThanMs) => {
      try {
        const keep = new Set(JSON.parse(keepJson));
        const cutoff = Date.now() - olderThanMs;
        await tx('readwrite', (s) => {
          const req = s.openCursor();
          req.onsuccess = () => {
            const c = req.result;
            if (!c) return;
            if (!keep.has(c.key) && !(c.value && c.value.time > cutoff)) c.delete();
            c.continue();
          };
        });
        return true;
      } catch (e) { return fail(e); }
    },
    /** Opens the camera or the photo library; resolves the stored photo's name, '' when cancelled, null on failure. */
    pickPhoto: async (camera, maxSide) => {
      const files = await pick('image/*', false, camera);
      if (!files.length) return '';
      try { return await storePicture(new Uint8Array(await files[0].arrayBuffer()), maxSide); } catch (e) { return fail(e); }
    },
    /** A picture as base64 (e.g. downloaded from a recipe page) -> stored photo name, or null. */
    photoStore: (b64) => storePicture(fromB64(b64)).catch(fail),
    photoCrop: async (name, left, top, width, height) => {
      try {
        const bytes = await getBytes(name);
        if (!bytes) return null;
        const img = await decode(bytes);
        const { w, h } = sizeOf(img);
        const sx = Math.round(left * w), sy = Math.round(top * h);
        const jpeg = await render(img, sx, sy, Math.max(1, Math.round(width * w)), Math.max(1, Math.round(height * h)), MAX_SIDE, 0.85);
        const out = newName();
        await putBytes(out, jpeg);
        return out;
      } catch (e) { return fail(e); }
    },
    /**
     * Reads the printed text in a stored photo (a cookbook page) with Tesseract.js, on this device.
     * Its files (~9 MB: English + Dutch) are in app/ocr and only downloaded the first time.
     * Resolves JSON [{l, t, r, b, lines: [{text, l, r}]}] (one entry per paragraph), or null on failure.
     */
    readText: async (name) => {
      let worker = null;
      try {
        const bytes = await getBytes(name);
        if (!bytes) return null;
        if (!globalThis.Tesseract) await loadScript(new URL('ocr/tesseract.min.js', document.baseURI).href);
        worker = await globalThis.Tesseract.createWorker(['eng', 'nld'], 1, {
          workerPath: new URL('ocr/worker.min.js', document.baseURI).href,
          corePath: new URL('ocr/', document.baseURI).href,
          langPath: new URL('ocr/lang', document.baseURI).href,
          workerBlobURL: false,
          cacheMethod: 'none', // the service worker keeps the files for offline use
        });
        const { data } = await worker.recognize(new Blob([bytes], { type: 'image/jpeg' }), {}, { text: false, blocks: true });
        const out = [];
        // Tesseract can run one line across two columns (facing pages, or ingredients beside the steps):
        // a line is cut where the space between two words is much wider than the text is high.
        // Every piece goes back as its own block; the app puts them in columns and paragraphs again.
        for (const block of data.blocks || []) {
          for (const p of block.paragraphs || []) {
            for (const line of p.lines || []) {
              const words = (line.words || []).filter((w) => (w.text || '').trim());
              const height = Math.max(8, line.bbox.y1 - line.bbox.y0);
              let piece = [];
              const flush = () => {
                if (!piece.length) return;
                const l = piece[0].bbox.x0, r = piece[piece.length - 1].bbox.x1;
                const text = piece.map((w) => w.text.trim()).join(' ');
                out.push({ l, t: line.bbox.y0, r, b: line.bbox.y1, lines: [{ text, l, r }] });
                piece = [];
              };
              for (const w of words) {
                if (piece.length && w.bbox.x0 - piece[piece.length - 1].bbox.x1 > height * 2.5) flush();
                piece.push(w);
              }
              flush();
            }
          }
        }
        return JSON.stringify(out);
      } catch (e) {
        return fail(e);
      } finally {
        // Frees its memory right away (iPhone/iPad close pages that use too much).
        if (worker) worker.terminate().catch(() => {});
      }
    },
    /** The photo as a JPEG (base64) of at most maxSide px and maxBytes, or null. */
    photoJpeg: async (name, maxSide, maxBytes) => {
      try {
        const bytes = await getBytes(name);
        if (!bytes) return null;
        const img = await decode(bytes);
        const { w, h } = sizeOf(img);
        if (bytes.length <= maxBytes && Math.max(w, h) <= maxSide) return toB64(bytes);
        for (const q of [0.85, 0.7, 0.55]) {
          const jpeg = await render(img, 0, 0, w, h, maxSide, q);
          if (jpeg.length <= maxBytes) return toB64(jpeg);
        }
        return null;
      } catch (e) { return fail(e); }
    },

    // Files
    /** Picks text files (HTML exports, saved pages); resolves a JSON array of {name, text}. */
    pickTextFiles: async (accept) => {
      const files = await pick(accept, true, false);
      const out = [];
      for (const f of files) {
        if (f.size > MAX_TEXT_BYTES) continue;
        try { out.push({ name: f.name, text: await f.text() }); } catch (e) { /* skip */ }
      }
      return JSON.stringify(out);
    },
    /**
     * Picks a backup (.zip with recipes.json + photos/, or a .json). Photos are stored right away.
     * Resolves JSON {json, photos: {entry: storedName}}, '' when cancelled, null when unreadable.
     */
    pickBackup: async () => {
      const files = await pick('.zip,.json,application/zip,application/json', false, false);
      if (!files.length) return '';
      const f = files[0];
      try {
        if (f.size > MAX_ZIP_BYTES) return null;
        const bytes = new Uint8Array(await f.arrayBuffer());
        const isZip = bytes.length > 4 && bytes[0] === 0x50 && bytes[1] === 0x4b;
        if (!isZip) return JSON.stringify({ json: new TextDecoder().decode(bytes), photos: {} });
        const entries = await unzip(bytes, (n) => n === 'recipes.json' || n.startsWith('photos/'));
        const json = entries.find((e) => e.name === 'recipes.json');
        if (!json) return null;
        const photos = {};
        for (const e of entries) {
          if (!e.name.startsWith('photos/')) continue;
          try { photos[e.name] = await storePicture(e.bytes); } catch (err) { /* skip that photo */ }
        }
        return JSON.stringify({ json: new TextDecoder().decode(json.bytes), photos });
      } catch (e) { return fail(e); }
    },
    /** Saves a backup zip: the share sheet on phones ("Save to Files"), else a download. 'shared'|'downloaded'|'cancelled'|null. */
    saveBackup: async (fileName, recipesJson, photosJson, preferShare) => {
      try {
        const blob = await exportZip(recipesJson, photosJson);
        if (preferShare) {
          const r = await shareFiles([new File([blob], fileName, { type: 'application/zip' })], fileName, '');
          if (r === 'shared' || r === 'cancelled') return r;
        }
        download(blob, fileName);
        return 'downloaded';
      } catch (e) { return fail(e); }
    },
    /** Opens the share sheet with text and maybe a photo and a recipe file. 'shared'|'cancelled'|'copied'|null. */
    shareRecipe: async (title, text, photoName, zipName, recipesJson, photosJson) => {
      try {
        const files = [];
        if (photoName) {
          const bytes = await getBytes(photoName);
          if (bytes) files.push(new File([bytes], 'recipe.jpg', { type: 'image/jpeg' }));
        }
        if (zipName) files.push(new File([await exportZip(recipesJson, photosJson)], zipName, { type: 'application/zip' }));
        if (files.length) {
          const r = await shareFiles(files, title, text);
          if (r === 'shared' || r === 'cancelled') return r;
        }
        if (navigator.share) {
          try {
            await navigator.share({ title, text });
            return 'shared';
          } catch (e) {
            if (e && e.name === 'AbortError') return 'cancelled';
          }
        }
        await navigator.clipboard.writeText(text);
        return 'copied';
      } catch (e) { return fail(e); }
    },

    // Link import, through the site's own /api/fetch (same safety rules as the Android app).
    fetchPage: async (url) => {
      try {
        const r = await fetch('/api/fetch?url=' + encodeURIComponent(url), { credentials: 'omit' });
        const problem = r.headers.get('X-Problem');
        if (!r.ok) return 'ERR:' + (problem || 'FAILED');
        return 'OK:' + (await r.text());
      } catch (e) { return 'ERR:NO_CONNECTION'; }
    },
    /** A file that ships with the app (e.g. a font) as base64, or null. */
    appFile: async (path) => {
      try {
        const r = await fetch(new URL(path, document.baseURI));
        return r.ok ? toB64(new Uint8Array(await r.arrayBuffer())) : null;
      } catch (e) { return null; }
    },
    fetchPhoto: async (url) => {
      try {
        const r = await fetch('/api/fetch?photo=1&url=' + encodeURIComponent(url), { credentials: 'omit' });
        if (!r.ok) return null;
        return await storePicture(new Uint8Array(await r.arrayBuffer()));
      } catch (e) { return fail(e); }
    },

    // Phone things
    keepScreenOn: (on) => {
      wantWake = on;
      if (on) requestWake();
      else if (wakeLock) { wakeLock.release().catch(() => {}); wakeLock = null; }
    },
    alarmStart: (sound, vibrate) => {
      if (ringing) return;
      // iPhones can't vibrate from a web page, so "vibrate" falls back to the beep there.
      const canVibrate = typeof navigator.vibrate === 'function';
      const ring = () => {
        if (sound || (vibrate && !canVibrate)) beep();
        if (vibrate && navigator.vibrate) navigator.vibrate([300, 200, 300]);
      };
      ring();
      ringing = setInterval(ring, 1500);
    },
    alarmStop: () => {
      if (ringing) clearInterval(ringing);
      ringing = null;
    },
    todayEpochDay: () => {
      const d = new Date();
      return Math.floor((d.getTime() - d.getTimezoneOffset() * 60000) / 86400000);
    },
    /** Asks the browser not to clear the app's storage (recipes live only here). */
    persistStorage: async () => {
      try {
        if (navigator.storage && navigator.storage.persist) return (await navigator.storage.persisted()) || (await navigator.storage.persist());
      } catch (e) { /* ignore */ }
      return false;
    },
    /** Makes Compose resources use the app's own language (en/nl) instead of the browser's. */
    setLanguage: (code) => {
      try {
        Object.defineProperty(navigator, 'languages', { configurable: true, get: () => [code] });
        Object.defineProperty(navigator, 'language', { configurable: true, get: () => code });
      } catch (e) { /* keep the browser's */ }
    },
    // Push notifications. '' = works here, else ADD_TO_HOME_SCREEN or NOT_SUPPORTED.
    pushProblem: () => {
      const ok = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;
      if (isApple() && !standalone()) return 'ADD_TO_HOME_SCREEN';
      return ok ? '' : 'NOT_SUPPORTED';
    },
    // Called inside the tap: Safari only asks when the question starts from a tap.
    pushStartPermission: () => {
      try { if (Notification.permission === 'default') pushAsk = Notification.requestPermission(); } catch (e) { /* old Safari */ }
    },
    // The subscription as JSON, or 'ERR:BLOCKED' / 'ERR:FAILED'.
    pushRegister: async (ask, key) => {
      try {
        let perm = Notification.permission;
        if (perm === 'default' && ask) perm = await (pushAsk || Notification.requestPermission());
        pushAsk = null;
        if (perm !== 'granted') return 'ERR:BLOCKED';
        const reg = await navigator.serviceWorker.ready;
        let sub = await reg.pushManager.getSubscription();
        if (!sub) {
          if (!key) return 'ERR:FAILED';
          sub = await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: b64urlBytes(key) });
        }
        return JSON.stringify(sub.toJSON());
      } catch (e) {
        console.warn('cookbookWeb push', e);
        return 'ERR:FAILED';
      }
    },
    pushTakeOpened: () => { const v = pendingOpen; pendingOpen = null; return v || ''; },
    version: () => String(globalThis.cookbookVersion || ''),
    isPhone: () => /iPhone|iPad|iPod|Android/.test(navigator.userAgent) || (navigator.maxTouchPoints > 1 && /Mac/.test(navigator.userAgent)),
    // For tests
    _zip: zip,
    _unzip: unzip,
    _toB64: toB64,
    _fromB64: fromB64,
  };
})();
