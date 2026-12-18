// The cookbook's database for the web app: SQLite (WebAssembly) in a Web Worker, stored in the
// browser's private file system (OPFS) with the "opfs-sahpool" VFS. That VFS needs no special
// server headers (no SharedArrayBuffer) and works in Safari 16.4+.
// It answers the message protocol of androidx.sqlite's WebWorkerSQLiteDriver: open, prepare, step, close.
import sqlite3InitModule from './sqlite/index.mjs';

let sqlite3 = null;
let pool = null;
let startError = null;
const databases = new Map();
const statements = new Map();
let nextDatabaseId = 1;
let nextStatementId = 1;

const reply = (id, data) => postMessage({ id, data });
const fail = (id, error) => postMessage({ id, error: String(error && error.message || error) });

let memoryDb = null; // shared by every connection when there is no file storage

function open(id, req) {
    const db = pool
        ? new pool.OpfsSAHPoolDb('/' + req.fileName)
        : (memoryDb = memoryDb || new sqlite3.oo1.DB(':memory:'));
    const databaseId = nextDatabaseId++;
    databases.set(databaseId, db);
    reply(id, { databaseId });
}

function prepare(id, req) {
    const db = databases.get(req.databaseId);
    if (!db) return fail(id, 'Invalid database ID: ' + req.databaseId);
    const stmt = db.prepare(req.sql);
    const statementId = nextStatementId++;
    statements.set(statementId, stmt);
    const columnNames = [];
    for (let i = 0; i < stmt.columnCount; i++) columnNames.push(sqlite3.capi.sqlite3_column_name(stmt, i));
    reply(id, { statementId, parameterCount: stmt.parameterCount, columnNames });
}

function step(id, req) {
    const stmt = statements.get(req.statementId);
    if (!stmt) return fail(id, 'Invalid statement ID: ' + req.statementId);
    const rows = [];
    const columnTypes = [];
    try {
        stmt.reset();
        stmt.clearBindings();
        const bindings = req.bindings || [];
        for (let i = 0; i < bindings.length; i++) stmt.bind(i + 1, bindings[i]);
        while (stmt.step()) {
            if (!columnTypes.length) {
                for (let i = 0; i < stmt.columnCount; i++) columnTypes.push(sqlite3.capi.sqlite3_column_type(stmt, i));
            }
            rows.push(stmt.get([]));
        }
    } finally {
        try { stmt.reset(); } catch (e) { /* keep the first error */ }
    }
    reply(id, { rows, columnTypes });
}

function close(id, req) {
    // One-way: no answer on success.
    if (req.statementId != null && statements.has(req.statementId)) {
        statements.get(req.statementId).finalize();
        statements.delete(req.statementId);
    }
    if (req.databaseId != null && databases.has(req.databaseId)) {
        const db = databases.get(req.databaseId);
        databases.delete(req.databaseId);
        if (db !== memoryDb) db.close();
    }
}

const commands = { open, prepare, step, close };

function handle(e) {
    const msg = e.data || {};
    const req = msg.data;
    if (!req || !req.cmd) return fail(msg.id, "Invalid request, missing 'cmd'.");
    const command = commands[req.cmd];
    if (!command) return fail(msg.id, "Unknown command: '" + req.cmd + "'.");
    if (startError && req.cmd === 'open') return fail(msg.id, startError);
    try {
        command(msg.id, req);
    } catch (error) {
        if (req.cmd !== 'close') fail(msg.id, error);
    }
}

const queue = [];
onmessage = (e) => (sqlite3 ? handle(e) : queue.push(e));

const installPool = (instance) =>
    instance.installOpfsSAHPoolVfs({ name: 'cookbook', directory: '/cookbook-db', initialCapacity: 8 });

// Which page this worker belongs to (set by main.kt), and whether that page chose to go on without saving.
const params = new URL(self.location.href).searchParams;
const instance = params.get('i') || '';
const memoryChosen = params.get('m') === '1';
const status = (() => { try { return new BroadcastChannel('cookbook-storage'); } catch (e) { return null; } })();
const tell = (msg) => { try { status && status.postMessage(Object.assign({ instance }, msg)); } catch (e) { /* old browser */ } };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// Only one copy of the app can hold the recipe files at a time. When a newer copy starts (after an
// update, or a second tab), it asks the older one to let go: that one closes its files cleanly and
// tells its page, which offers to continue there instead.
function letGo() {
    if (!pool) return;
    for (const stmt of statements.values()) { try { stmt.finalize(); } catch (e) { /* closing anyway */ } }
    statements.clear();
    for (const db of databases.values()) { try { db.close(); } catch (e) { /* closing anyway */ } }
    databases.clear();
    try { pool.pauseVfs && pool.pauseVfs(); } catch (e) { /* closing anyway */ }
    pool = null;
    startError = 'moved to another window';
    tell({ movedAway: true });
    self.close(); // ends this worker, which frees the files for the new copy
}
if (status) status.onmessage = (e) => { if (e.data && e.data.release && e.data.instance !== instance) letGo(); };

const noOpfs = (error) => /OPFS|getDirectory|SecurityError/i.test(String(error && (error.name + ' ' + error.message) || error));

sqlite3InitModule()
    .then(async (sqlite) => {
        if (!memoryChosen) {
            tell({ release: true });
            // The older copy (or iOS still finishing with it) can need a moment: keep trying for a while.
            let delay = 250;
            const until = Date.now() + 20000;
            let lastError = null;
            while (!pool && Date.now() < until) {
                try {
                    pool = await installPool(sqlite);
                } catch (error) {
                    lastError = error;
                    if (noOpfs(error)) break;
                    await sleep(delay);
                    delay = Math.min(delay * 2, 2000);
                    tell({ release: true });
                }
            }
            if (!pool && lastError && !noOpfs(lastError)) {
                // Never quietly start empty: the page asks to close the other copy and try again.
                console.warn('cookbook storage busy', lastError);
                startError = 'storage busy';
                tell({ locked: true, reason: String(lastError && lastError.message || lastError) });
            } else if (!pool) {
                // No private file storage at all (e.g. Private Browsing): keep the app usable in memory, with a warning.
                console.warn('cookbook storage unavailable', lastError);
                tell({ memoryOnly: true, reason: String(lastError && lastError.message || lastError) });
            }
        } else {
            tell({ memoryOnly: true, reason: 'chosen' });
        }
        sqlite3 = sqlite;
    })
    .catch((error) => {
        startError = 'sqlite: ' + (error && error.message || error);
        sqlite3 = { capi: null };
    })
    .finally(() => {
        while (queue.length) handle(queue.shift());
    });
