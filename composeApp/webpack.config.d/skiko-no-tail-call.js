// See scripts/skiko-no-tail-call.cjs (Safari 27.2 white screen).
;(function () {
    const path = require('path'), fs = require('fs');
    let dir = __dirname, loader = null;
    for (let i = 0; i < 8 && !loader; i++, dir = path.dirname(dir)) {
        const f = path.join(dir, 'scripts', 'skiko-no-tail-call.cjs');
        if (fs.existsSync(f)) loader = f;
    }
    if (!loader) throw new Error('skiko-no-tail-call.cjs not found from ' + __dirname);
    config.module.rules.push({ test: /skiko\.mjs$/, use: [{ loader }] });
})();
