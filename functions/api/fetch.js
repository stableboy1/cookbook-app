// Cloudflare Pages Function: /api/fetch?url=https://...  (and &photo=1 for a recipe picture)
// Lets the web app read a recipe page, which browsers block across sites. Same rules as the
// Android app: https only, no private or local addresses, no odd ports, size limits, every
// redirect checked again, only pages (or jpeg/png/webp pictures). Nothing on the page is run.

const MAX_PAGE = 3 * 1024 * 1024;
const MAX_PHOTO = 8 * 1024 * 1024;
const PAGE_TYPES = ['text/html', 'application/xhtml+xml', 'text/plain', 'application/json']; // json: TikTok's oEmbed caption
const PHOTO_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

function problem(code, status = 400) {
  return new Response(code, { status, headers: { 'X-Problem': code, 'Cache-Control': 'no-store' } });
}

function privateHost(host) {
  const h = host.toLowerCase().replace(/^\[|\]$/g, '');
  if (h === 'localhost' || h.endsWith('.local') || h.endsWith('.internal') || h.endsWith('.localhost') || !h.includes('.') && !h.includes(':')) return true;
  const m = h.match(/^(\d+)\.(\d+)\.(\d+)\.(\d+)$/);
  if (m) {
    const [a, b] = [Number(m[1]), Number(m[2])];
    return a === 0 || a === 10 || a === 127 || a >= 224 || (a === 169 && b === 254) || (a === 172 && b >= 16 && b <= 31) ||
      (a === 192 && b === 168) || (a === 100 && b >= 64 && b <= 127);
  }
  if (h.includes(':')) return true; // IPv6 literals: not needed for recipe sites
  return false;
}

function allowed(link) {
  let u;
  try { u = new URL(link); } catch (e) { return null; }
  if (u.protocol !== 'https:' || u.username || u.password) return null;
  if (u.port && u.port !== '443') return null;
  if (privateHost(u.hostname)) return null;
  return u;
}

async function readLimited(body, max) {
  const reader = body.getReader();
  const chunks = [];
  let total = 0;
  for (;;) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.length;
    if (total > max) { await reader.cancel(); return null; }
    chunks.push(value);
  }
  const out = new Uint8Array(total);
  let at = 0;
  for (const c of chunks) { out.set(c, at); at += c.length; }
  return out;
}

export async function onRequestGet({ request }) {
  const site = request.headers.get('Sec-Fetch-Site');
  if (site && site !== 'same-origin') return problem('FAILED', 403);
  const params = new URL(request.url).searchParams;
  const photo = params.get('photo') === '1';
  let target = allowed(params.get('url') || '');
  if (!target) return problem('INVALID_LINK');
  for (let hop = 0; hop < 5; hop++) {
    let res;
    try {
      res = await fetch(target.toString(), {
        redirect: 'manual',
        headers: {
          'User-Agent': 'Mozilla/5.0 (compatible; SeppesCookbook/1.0; recipe import)',
          'Accept': photo ? 'image/jpeg,image/png,image/webp' : 'text/html,application/xhtml+xml,application/json',
        },
        cf: { cacheTtl: 0 },
      });
    } catch (e) {
      return problem('NO_CONNECTION', 502);
    }
    if (res.status >= 300 && res.status < 400) {
      const location = res.headers.get('Location');
      if (!location) return problem('FAILED', 502);
      target = allowed(new URL(location, target).toString());
      if (!target) return problem('INVALID_LINK');
      continue;
    }
    if (res.status < 200 || res.status > 299) return problem('FAILED', 502);
    const type = (res.headers.get('Content-Type') || '').split(';')[0].trim().toLowerCase();
    if (!(photo ? PHOTO_TYPES : PAGE_TYPES).includes(type)) return problem('NOT_A_PAGE', 415);
    const max = photo ? MAX_PHOTO : MAX_PAGE;
    if (Number(res.headers.get('Content-Length') || 0) > max) return problem('TOO_LARGE', 413);
    const bytes = res.body ? await readLimited(res.body, max) : new Uint8Array();
    if (!bytes) return problem('TOO_LARGE', 413);
    return new Response(bytes, {
      headers: {
        'Content-Type': photo ? type : 'text/html; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
        'Content-Security-Policy': "default-src 'none'; sandbox",
      },
    });
  }
  return problem('FAILED', 502);
}
