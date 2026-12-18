// Opens the built web app in Chromium and in WebKit (Safari's engine, as an iPhone) and saves
// screenshots plus the browser console, so web problems show up in CI.
// Usage: node scripts/web-smoke.js <dist folder> <output folder>
const http = require('http');
const fs = require('fs');
const path = require('path');
const { chromium, webkit, devices } = require('playwright');

const [distArg, out] = process.argv.slice(2);
const dist = path.resolve(distArg);
fs.mkdirSync(out, { recursive: true });
const types = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript', '.wasm': 'application/wasm',
  '.png': 'image/png', '.json': 'application/json', '.css': 'text/css', '.xml': 'text/xml', '.ttf': 'font/ttf', '.webmanifest': 'application/manifest+json' };

const server = http.createServer((req, res) => {
  let p = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  if (!p.startsWith('/app/')) { res.writeHead(302, { Location: '/app/' }); return res.end(); }
  p = p.slice('/app/'.length) || 'index.html';
  const file = path.join(dist, path.normalize(p));
  if (!file.startsWith(path.resolve(dist)) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) { res.writeHead(404); return res.end(); }
  res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
  fs.createReadStream(file).pipe(res);
});

async function run(name, browserType, contextOptions) {
  const log = [];
  let browser;
  try {
    // A persistent profile, like a real browser: private (incognito-style) contexts may have no file storage.
    const profile = fs.mkdtempSync(path.join(require('os').tmpdir(), `${name}-`));
    browser = await browserType.launchPersistentContext(profile, contextOptions);
    const page = browser.pages()[0] || await browser.newPage();
    page.on('console', (m) => log.push(`[${m.type()}] ${m.text()}`));
    page.on('pageerror', (e) => log.push(`[pageerror] ${e.message}`));
    page.on('requestfailed', (r) => log.push(`[requestfailed] ${r.url()} ${r.failure() && r.failure().errorText}`));
    page.on('response', (r) => { if (r.status() >= 400) log.push(`[http ${r.status()}] ${r.url()}`); });
    const base = `http://localhost:${server.address().port}/app/`;
    if (contextOptions.isMobile) {
      // iPhone/iPad in a browser tab first see how to add the app to the Home Screen.
      await page.goto(base);
      await page.waitForTimeout(1500);
      await page.screenshot({ path: path.join(out, `${name}-install.png`) });
    }
    await page.goto(base + '?noinstall');
    let started = true;
    try {
      // main() sets this once the app is on screen (a missing page would also have no #loading).
      await page.waitForFunction(() => globalThis.cookbookStarted === true, null, { timeout: 60000 });
    } catch (e) {
      started = false;
      log.push('[smoke] the app did not start within 60 s');
    }
    await page.waitForTimeout(6000);
    await page.screenshot({ path: path.join(out, `${name}-home.png`) });
    log.push(`[smoke] started=${started}`);
    return started;
  } catch (e) {
    log.push(`[smoke] ${e.stack || e}`);
    return false;
  } finally {
    fs.writeFileSync(path.join(out, `${name}-console.txt`), log.join('\n') + '\n');
    if (browser) await browser.close();
  }
}

server.listen(0, async () => {
  const results = {
    chromium: await run('chromium', chromium, { viewport: { width: 412, height: 915 }, deviceScaleFactor: 2 }),
    'webkit-iphone': await run('webkit-iphone', webkit, { ...devices['iPhone 15'] }),
    'webkit-ipad': await run('webkit-ipad', webkit, { ...devices['iPad Pro 11 landscape'] }),
  };
  fs.writeFileSync(path.join(out, 'results.json'), JSON.stringify(results, null, 2));
  console.log(results);
  server.close();
  process.exit(Object.values(results).every(Boolean) ? 0 : 1);
});
