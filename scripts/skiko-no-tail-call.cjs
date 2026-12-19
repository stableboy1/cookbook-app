// Safari 27.2 workaround (WebKit bug 329421, JetBrains CMP-10986): a JS tail call into WebAssembly
// can turn float arguments 0 and 1 into NaN, so Skia draws nothing (a white screen). Skiko reaches
// every Skia function through `(...a) => (X = loadedWasm._["X"])(...a)`, a tail call. Putting the
// call inside `try` makes it a normal call. Remove once supported Safari versions have the fix.
// Used as a webpack loader (webpack.config.d) and as a check/patch tool: node skiko-no-tail-call.cjs <dir>
const WRAPPER = /\(\.\.\.a\) => \((\w+) = loadedWasm\._\["(\w+)"\]\)\(\.\.\.a\)/g;

function patch(src) {
    let n = 0;
    const out = src.replace(WRAPPER, (m, v, k) => {
        n++;
        return `(...a) => { try { return (${v} = loadedWasm._["${k}"])(...a); } catch (e) { throw e; } }`;
    });
    return { out, n };
}

module.exports = function (source) {
    const { out, n } = patch(source);
    if (n === 0) throw new Error('skiko-no-tail-call: no Skiko wrappers found (did Skiko change?)');
    return out;
};

if (require.main === module) {
    const fs = require('fs'), path = require('path');
    const dir = process.argv[2];
    let patched = 0, safe = 0;
    for (const f of fs.readdirSync(dir)) {
        if (!/\.(m?js)$/.test(f)) continue;
        const file = path.join(dir, f);
        const src = fs.readFileSync(file, 'utf8');
        const { out, n } = patch(src);
        if (n) { fs.writeFileSync(file, out); patched += n; }
        safe += (out.match(/try\s*\{\s*return\s*\(\w+\s*=\s*\w+\._(\.\w+|\["\w+"\])\)\(\.\.\.\w+\)/g) || []).length;
    }
    console.log(`skiko-no-tail-call: patched ${patched} here, ${safe} safe wrappers in ${dir}`);
    if (safe < 900) { console.log(`::error::Safari 27.2 fix missing: only ${safe} safe Skiko wrappers`); process.exit(1); }
}
