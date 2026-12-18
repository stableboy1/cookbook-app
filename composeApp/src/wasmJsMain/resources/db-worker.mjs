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

sqlite3InitModule()
    .then(async (instance) => {
        // One pool per browser profile; a second open tab can't use it at the same time, so retry once.
        try {
            pool = await installPool(instance);
        } catch (first) {
            await new Promise((r) => setTimeout(r, 1500));
            try {
                pool = await installPool(instance);
            } catch (error) {
                // No private file storage (Private Browsing, or another tab has it): keep the app usable in
                // memory and let the page warn that recipes won't be kept.
                console.warn('cookbook storage unavailable', error);
                try { new BroadcastChannel('cookbook-storage').postMessage({ memoryOnly: true, reason: String(error && error.message || error) }); } catch (e) { /* old browser */ }
            }
        }
        sqlite3 = instance;
    })
    .catch((error) => {
        startError = 'sqlite: ' + (error && error.message || error);
        sqlite3 = { capi: null };
    })
    .finally(() => {
        while (queue.length) handle(queue.shift());
    });
