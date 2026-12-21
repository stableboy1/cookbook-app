// Sends one in-app notification as a push notification to the recipient's devices.
// Called by the notification_push trigger with {"id": "<notification id>"}, and by the
// problem_report_push trigger with {"report": "<report id>"} (sent to the admins); GET returns the
// public Web Push key for the web app. Deployed by .github/workflows/supabase.yml.
//
// Secrets (Supabase > Edge Functions > Secrets, set by the workflow):
//   VAPID_PUBLIC_KEY / VAPID_PRIVATE_KEY  Web Push keys (made once by the workflow)
//   FCM_SERVICE_ACCOUNT                   Firebase service account JSON, base64 (Android)
// SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are provided by Supabase.
//
// Safe to call by anyone: it only sends notifications that already exist, each once,
// and only within ten minutes of being written.

import { createClient } from "npm:@supabase/supabase-js@2.49.4";
import webpush from "npm:web-push@3.6.7";

const db = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, {
  auth: { persistSession: false },
});
const VAPID_PUBLIC = Deno.env.get("VAPID_PUBLIC_KEY") ?? "";
const VAPID_PRIVATE = Deno.env.get("VAPID_PRIVATE_KEY") ?? "";
if (VAPID_PUBLIC && VAPID_PRIVATE) {
  webpush.setVapidDetails("https://seppes-cookbook.pages.dev", VAPID_PUBLIC, VAPID_PRIVATE);
}

type Lang = "en" | "nl";
const TEXTS: Record<Lang, Record<string, string>> = {
  en: {
    like: "{a} liked “{t}”",
    comment: "{a} commented on “{t}”",
    reply: "{a} replied to your comment",
    made_it: "{a} made “{t}”!",
    comment_heart: "{a} liked your comment",
    friend_request: "{a} wants to be friends",
    friend_accepted: "{a} accepted your friend request",
    post: "{a} shared “{t}” on the Feed",
    share: "{a} sent you “{t}”",
    message: "{a} sent you a message",
    fallback: "your recipe",
  },
  nl: {
    like: "{a} vindt “{t}” leuk",
    comment: "{a} reageerde op “{t}”",
    reply: "{a} antwoordde op je reactie",
    made_it: "{a} maakte “{t}”!",
    comment_heart: "{a} vindt je reactie leuk",
    friend_request: "{a} wil vrienden worden",
    friend_accepted: "{a} aanvaardde je vriendschapsverzoek",
    post: "{a} deelde “{t}” op de Feed",
    share: "{a} stuurde je “{t}”",
    message: "{a} stuurde je een bericht",
    fallback: "je recept",
  },
};

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json", "Access-Control-Allow-Origin": "*" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response(null, { headers: { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "*" } });
  }
  if (req.method === "GET") return json({ vapidPublicKey: VAPID_PUBLIC });
  if (req.method !== "POST") return json({ error: "method" }, 405);

  let id = "";
  let report = "";
  try {
    const body = await req.json();
    id = String(body.id ?? "");
    report = String(body.report ?? "");
  } catch { /* below */ }
  if (/^[0-9a-f-]{36}$/.test(report)) return await pushReport(report);
  if (!/^[0-9a-f-]{36}$/.test(id)) return json({ error: "id" }, 400);

  // Claim it: only one call ever sends a notification, and only while it's fresh.
  const since = new Date(Date.now() - 10 * 60 * 1000).toISOString();
  const { data: rows, error } = await db.from("notifications")
    .update({ pushed_at: new Date().toISOString() })
    .eq("id", id).is("pushed_at", null).gt("created_at", since)
    .select("id, recipient, actor, kind, post_id");
  if (error) return json({ error: error.message }, 500);
  const n = rows?.[0];
  if (!n) return json({ sent: 0 });

  const { data: devices } = await db.from("push_devices").select("token, platform, subscription, lang").eq("user_id", n.recipient);
  if (!devices?.length) return json({ sent: 0 });

  const { data: actor } = await db.from("profiles").select("display_name, username").eq("id", n.actor).maybeSingle();
  const name = actor?.display_name?.trim() || (actor ? "@" + actor.username : "Yummi");
  let title = "";
  if (n.post_id) {
    const { data: post } = await db.from("posts").select("title").eq("id", n.post_id).maybeSingle();
    title = post?.title ?? "";
  }
  let preview = "";
  if (n.kind === "message") {
    const { data: msg } = await db.from("messages").select("body")
      .eq("sender", n.actor).eq("recipient", n.recipient).order("created_at", { ascending: false }).limit(1).maybeSingle();
    preview = (msg?.body ?? "").slice(0, 140);
  }
  // What the app opens when the notification is tapped.
  const open = n.kind === "message" ? "chats" : n.kind.startsWith("friend_") ? "friends" : "notifications";

  let sent = 0;
  for (const d of devices) {
    const t = TEXTS[(d.lang as Lang) in TEXTS ? (d.lang as Lang) : "en"];
    const line = (t[n.kind] ?? t.message).replace("{a}", name).replace("{t}", title || t.fallback);
    const msg = n.kind === "message" && preview ? { title: name, body: preview } : { title: "Yummi", body: line };
    try {
      const gone = d.platform === "android"
        ? await sendFcm(d.token, { ...msg, kind: n.kind, open, id: n.id })
        : await sendWeb(d.subscription, { ...msg, kind: n.kind, open, id: n.id });
      if (gone) await db.from("push_devices").delete().eq("token", d.token);
      else sent++;
    } catch (e) {
      console.error("push failed", d.platform, String(e));
    }
  }
  return json({ sent });
});

/** A new problem report, pushed once to every admin device. */
async function pushReport(reportId: string): Promise<Response> {
  const since = new Date(Date.now() - 10 * 60 * 1000).toISOString();
  const { data: rows, error } = await db.from("problem_reports")
    .update({ pushed_at: new Date().toISOString() })
    .eq("id", reportId).is("pushed_at", null).gt("created_at", since)
    .select("id, message");
  if (error) return json({ error: error.message }, 500);
  const r = rows?.[0];
  if (!r) return json({ sent: 0 });
  const { data: admins } = await db.from("app_admins").select("user_id");
  const ids = (admins ?? []).map((a) => a.user_id);
  if (!ids.length) return json({ sent: 0 });
  const { data: devices } = await db.from("push_devices").select("token, platform, subscription, lang").in("user_id", ids);
  let sent = 0;
  for (const d of devices ?? []) {
    const title = d.lang === "nl" ? "Nieuw probleem gemeld" : "New problem report";
    const p = { title, body: String(r.message).slice(0, 140), kind: "report", open: "reports", id: r.id };
    try {
      const gone = d.platform === "android" ? await sendFcm(d.token, p) : await sendWeb(d.subscription, p);
      if (gone) await db.from("push_devices").delete().eq("token", d.token);
      else sent++;
    } catch (e) {
      console.error("report push failed", d.platform, String(e));
    }
  }
  return json({ sent });
}

type Payload = { title: string; body: string; kind: string; open: string; id: string };

/** Web Push. Returns true if the subscription is gone (the device should be forgotten). */
async function sendWeb(subscription: unknown, p: Payload): Promise<boolean> {
  if (!VAPID_PRIVATE || !subscription) return false;
  try {
    await webpush.sendNotification(subscription as any, JSON.stringify(p), { TTL: 24 * 3600, urgency: "high" });
    return false;
  } catch (e) {
    const status = (e as { statusCode?: number }).statusCode;
    if (status === 404 || status === 410) return true;
    throw e;
  }
}

// ---- Firebase Cloud Messaging (HTTP v1) ----

type ServiceAccount = { project_id: string; client_email: string; private_key: string };
let account: ServiceAccount | null | undefined;
let accessToken: { value: string; until: number } | null = null;

function serviceAccount(): ServiceAccount | null {
  if (account !== undefined) return account;
  const raw = Deno.env.get("FCM_SERVICE_ACCOUNT") ?? "";
  try {
    account = raw ? JSON.parse(raw.trim().startsWith("{") ? raw : atob(raw)) : null;
  } catch {
    console.error("FCM_SERVICE_ACCOUNT is not valid JSON");
    account = null;
  }
  return account;
}

const b64url = (bytes: Uint8Array | string) =>
  btoa(typeof bytes === "string" ? bytes : String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");

async function googleAccessToken(sa: ServiceAccount): Promise<string> {
  if (accessToken && accessToken.until > Date.now() + 60_000) return accessToken.value;
  const now = Math.floor(Date.now() / 1000);
  const header = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = b64url(JSON.stringify({
    iss: sa.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  }));
  const pem = sa.private_key.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const der = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(`${header}.${claims}`)));
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${header}.${claims}.${b64url(sig)}`,
    }),
  });
  const body = await res.json();
  if (!res.ok) throw new Error("Google token: " + JSON.stringify(body));
  accessToken = { value: body.access_token, until: Date.now() + body.expires_in * 1000 };
  return accessToken.value;
}

/** Data message (the app builds the notification itself). True if the token is gone. */
async function sendFcm(token: string, p: Payload): Promise<boolean> {
  const sa = serviceAccount();
  if (!sa) return false;
  const res = await fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${await googleAccessToken(sa)}` },
    body: JSON.stringify({ message: { token, data: p, android: { priority: "high", ttl: "86400s" } } }),
  });
  if (res.ok) return false;
  const text = await res.text();
  if (res.status === 404 || text.includes("UNREGISTERED")) return true;
  throw new Error(`FCM ${res.status}: ${text.slice(0, 300)}`);
}
