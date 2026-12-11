#!/usr/bin/env node
/*
 * Connecteur MCP pour ListUp : permet à Claude de lire et de modifier les listes de Pascal.
 * Node 22+, aucune dépendance.
 *
 * Le connecteur se comporte comme la version PC (docs/pc/core.js) : il est « relié » au téléphone
 * (QR code scanné depuis Listes › icône PC › Relier un PC), agit sous la même identité que le téléphone
 * et a toutes ses listes. Il parle aux téléphones par les relais Nostr, chiffré avec la clé de chaque liste.
 * Aucun serveur central : le connecteur n'est qu'un appareil de plus, qui n'existe que tant qu'il tourne.
 *
 * Tout est dérivé d'un jeton secret (32+ caractères) : identifiant de transport, clé Nostr, canal personnel.
 *   - en ligne (HTTP) : l'adresse du connecteur est https://<hôte>/mcp/<jeton>
 *     (le même lien ouvert dans un navigateur affiche le QR code à scanner avec le téléphone) ;
 *     le serveur ne garde aucun secret : sans le jeton, on ne peut rien faire ;
 *   - en local (stdio, Claude Desktop / Claude Code) : node listup-mcp.mjs --stdio --token <jeton>
 *
 *   PORT (7860 par défaut)   LISTUP_DATA (dossier où garder une copie des journaux, facultatif)
 *   LISTUP_TOKENS (jetons séparés par des virgules à relier dès le démarrage, facultatif)
 */
import crypto from "node:crypto";
import fs from "node:fs";
import http from "node:http";
import path from "node:path";

// derrière un proxy HTTPS, le WebSocket de Node doit être relancé avec NODE_USE_ENV_PROXY=1
if ((process.env.HTTPS_PROXY || process.env.https_proxy) && !process.env.NODE_USE_ENV_PROXY) {
  const { spawnSync } = await import("node:child_process");
  const r = spawnSync(process.execPath, process.argv.slice(1), { stdio: "inherit", env: { ...process.env, NODE_USE_ENV_PROXY: "1", NODE_NO_WARNINGS: "1" } });
  process.exit(r.status ?? 1);
}

// WebSocket intégré à Node 22+ ; sinon (certains hébergeurs) le module « ws »
if (!globalThis.WebSocket) { try { globalThis.WebSocket = (await import("ws")).default; } catch {} }
const VERSION = "MCP 1.0";
const UA = "Assistant IA";
const RELAYS = process.env.LISTUP_RELAYS ? process.env.LISTUP_RELAYS.split(",") : ["wss://nos.lol", "wss://relay.primal.net", "wss://relay.damus.io"];
const KIND = 25050, PIECE = 16000, CHUNK_OPS = 50;
const INVITE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/rejoindre#";
const DOWNLOAD = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/";
const QRLIB = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/pc/qrcode.js";
const DATA = process.env.LISTUP_DATA || "";
const STDIO = process.argv.includes("--stdio");
// hébergement « sans serveur » (Vercel) : l'instance peut être gelée entre deux demandes
const SERVERLESS = !!process.env.VERCEL;
const LISTUP_KEEP = new Set((process.env.LISTUP_TOKENS || "").split(",").map(x => x.trim()).filter(Boolean));
const logErr = (...a) => console.error(new Date().toISOString(), ...a); // jamais sur stdout (réservé au MCP en stdio)

// ------------------------------------------------------------ outils
const sha = (...parts) => { const h = crypto.createHash("sha256"); parts.forEach(p => h.update(p)); return h.digest(); };
const hex = b => Buffer.from(b).toString("hex");
const newId = n => crypto.randomBytes(n).toString("hex").slice(0, n);
const hmac = (k, s) => crypto.createHmac("sha256", k).update(s).digest("hex");

// ------------------------------------------------------------ Schnorr BIP-340 (comme Nostr.kt)
const P = 0xFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2Fn;
const N = 0xFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141n;
const G = [0x79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798n, 0x483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8n];
const mod = (a, m = P) => ((a % m) + m) % m;
function inv(a, m = P) { let [x, y, r0, r1] = [1n, 0n, mod(a, m), m]; while (r1) { const q = r0 / r1; [r0, r1] = [r1, r0 - q * r1]; [x, y] = [y, x - q * y]; } return mod(x, m); }
function padd(a, b) {
  if (!a) return b; if (!b) return a;
  if (a[0] === b[0] && a[1] !== b[1]) return null;
  const l = a[0] === b[0] ? mod(3n * a[0] * a[0] * inv(2n * a[1])) : mod((b[1] - a[1]) * inv(b[0] - a[0]));
  const x = mod(l * l - a[0] - b[0]);
  return [x, mod(l * (a[0] - x) - a[1])];
}
function pmul(p, k) { let r = null, q = p; while (k > 0n) { if (k & 1n) r = padd(r, q); q = padd(q, q); k >>= 1n; } return r; }
const big = b => BigInt("0x" + (hex(b) || "0"));
const b32 = x => Buffer.from(x.toString(16).padStart(64, "0"), "hex");
const tagged = (tag, ...parts) => { const t = sha(Buffer.from(tag)); return sha(t, t, ...parts); };
const pubKey = privHex => hex(b32(pmul(G, BigInt("0x" + privHex))[0]));
function sign(privHex, msg, aux = crypto.randomBytes(32)) {
  let d = BigInt("0x" + privHex); const pp = pmul(G, d); if (pp[1] & 1n) d = N - d;
  const ta = tagged("BIP0340/aux", aux);
  const t = Buffer.from(b32(d).map((v, i) => v ^ ta[i]));
  const k0 = mod(big(tagged("BIP0340/nonce", t, b32(pp[0]), msg)), N);
  const R = pmul(G, k0); const k = R[1] & 1n ? N - k0 : k0;
  const e = mod(big(tagged("BIP0340/challenge", b32(R[0]), b32(pp[0]), msg)), N);
  return hex(Buffer.concat([b32(R[0]), b32(mod(k + e * d, N))]));
}

// ------------------------------------------------------------ chiffrement avec la clé de liste
const aesKey = k => sha(Buffer.from("lcp-key:" + k));
function encrypt(key, plain) {
  const iv = crypto.randomBytes(12); const c = crypto.createCipheriv("aes-256-gcm", aesKey(key), iv);
  return Buffer.concat([iv, c.update(plain, "utf8"), c.final(), c.getAuthTag()]).toString("base64url");
}
function decrypt(key, enc) {
  try {
    const all = Buffer.from(enc, "base64url"); const c = crypto.createDecipheriv("aes-256-gcm", aesKey(key), all.subarray(0, 12));
    c.setAuthTag(all.subarray(all.length - 16));
    return Buffer.concat([c.update(all.subarray(12, all.length - 16)), c.final()]).toString("utf8");
  } catch { return null; }
}
const topic = (id, key) => hex(sha(Buffer.from(`lcp-topic:${id}:${key}`))).slice(0, 32);

// ------------------------------------------------------------ journal d'une liste (comme ListDoc.kt / core.js)
function opsSorted(ops) {
  const cmp = (a, b) => (a < b ? -1 : a > b ? 1 : 0);
  return [...ops].sort((a, b) => (a.c || 0) - (b.c || 0) || cmp(String(a.dev || ""), String(b.dev || "")) || cmp(String(a.id), String(b.id)));
}
function readQty(op, q, u) {
  const code = op.unit ?? u; const n = op.qty != null ? Number(op.qty) : q;
  if (code === "g" || code === "ml") return [n / 1000, code === "g" ? "kg" : "l"];
  return [n, ["piece", "kg", "l"].includes(code) ? code : "piece"];
}
const STATUSES = ["todo", "cart", "later"];
function state(L) {
  let name = "Liste", kind = "shop", creator = "", text = "", createdAt = 0, createdBy = "";
  const items = new Map(), deleted = new Set(), removed = new Map(), members = new Map(), questions = new Map(), tickets = new Map(), goneT = new Set();
  for (const op of opsSorted(L.ops)) {
    const i = op.i, who = op.who || "", at = op.at || 0;
    switch (op.t) {
      case "name": name = op.name ?? name; if (!creator) { creator = op.dev || ""; createdAt = at; createdBy = who; } break;
      case "kind": kind = op.kind ?? kind; break;
      case "text": text = op.text ?? ""; break;
      case "add": if (!items.has(i) && !deleted.has(i)) {
        const [q, u] = readQty(op, 1, "piece");
        items.set(i, { id: i, name: op.name || "", brand: op.brand || "", qty: q, unit: u, status: STATUSES.includes(op.s) ? op.s : "todo", statusBy: who, statusAt: at, order: op.c || 0, addedBy: who, ray: op.ray || "", to: op.to || "", prio: op.prio ?? 2, due: op.due || 0, req: op.req || "", addedAt: op.born > 0 ? op.born : at, asked: op.asked || 0 });
      } break;
      case "edit": { const x = items.get(i); if (x) { const [q, u] = op.unit != null ? readQty(op, x.qty, x.unit) : [op.qty != null ? Number(op.qty) : x.qty, x.unit]; Object.assign(x, { name: op.name ?? x.name, brand: op.brand ?? x.brand, qty: q, unit: u, to: op.to ?? x.to, prio: op.prio ?? x.prio, due: op.due ?? x.due, req: op.req ?? x.req, asked: op.asked ?? x.asked }); } break; }
      case "del": if (items.has(i)) removed.set(i, items.get(i)); items.delete(i); deleted.add(i); break;
      case "restore": { const x = removed.get(i); if (x && !items.has(i)) { items.set(i, Object.assign({}, x, { status: op.s || x.status, statusBy: who, statusAt: at })); deleted.delete(i); } break; }
      case "status": { const x = items.get(i); if (x) Object.assign(x, { status: STATUSES.includes(op.s) ? op.s : "todo", statusBy: who, statusAt: at }); break; }
      case "member": members.set(op.target, { dev: op.target, name: op.name || "", active: op.state !== "removed" }); break;
      case "ask": if (!questions.has(i)) questions.set(i, { id: i, who, at, text: op.text || "", item: op.item || null, answers: [] }); break;
      case "answer": { const q = questions.get(i); if (q) q.answers.push({ who, at, text: op.text || "" }); break; }
      case "unticket": tickets.delete(i); goneT.add(i); break;
      case "ticket": if (!tickets.has(i) && !goneT.has(i)) tickets.set(i, { id: i, who, at, mime: op.mime || "", file: op.file || "", item: op.item || "" }); break;
    }
  }
  return {
    id: L.id, name, kind, creator, isTodo: kind === "todo" || kind === "action", isAction: kind === "action", isNote: kind === "note", text, createdAt, createdBy,
    // To do / Action liste (appli 2.5.2+) : plus d'état « reporté », les anciens reportés restent à faire
    items: [...items.values()].map(x => (kind === "todo" || kind === "action") && x.status === "later" ? { ...x, status: "todo" } : x).sort((a, b) => a.order - b.order),
    members: [...members.values()], questions: [...questions.values()], tickets: [...tickets.values()],
  };
}
const normalize = s => String(s).toLowerCase().trim().replace(/œ/g, "oe").replace(/æ/g, "ae").normalize("NFD").replace(/[̀-ͯ]/g, "");

// ------------------------------------------------------------ une session = un appareil relié (un jeton)
class Session {
  constructor(token) {
    this.token = token;
    this.tid = "zzpc" + hmac(token, "tid").slice(0, 8);
    this.priv = hmac(token, "priv"); // < N avec une probabilité écrasante
    this.pid = hmac(token, "pid").slice(0, 16);
    this.pkey = hmac(token, "pkey").slice(0, 32);
    this.PUB = pubKey(this.priv);
    this.file = DATA ? path.join(DATA, "listup-" + hmac(token, "file").slice(0, 16) + ".json") : "";
    this.S = { ident: null, lists: {}, gone: {}, names: {}, prod: {}, synced: {} };
    if (this.file) try { Object.assign(this.S, JSON.parse(fs.readFileSync(this.file, "utf8"))); this.S.synced = {}; } catch {}
    this.sockets = new Map(); this.seenEv = new Set(); this.peers = new Map(); this.pendingOps = new Map(); this.outbox = [];
    this.phoneSeen = 0; this.started = false; this.waiters = [];
  }
  diag() { return `[diagnostic : relais ouverts ${this.sockets.size}/${RELAYS.length}, Node ${process.version}, WebSocket ${globalThis.WebSocket ? "oui" : "non"}${this.wsError ? ", erreur " + this.wsError : ""}, téléphone vu ${this.phoneSeen ? Math.round((Date.now() - this.phoneSeen) / 1000) + " s" : "jamais"}]`; }
  get qr() { return `listup-pc:${this.pid}.${this.pkey}`; }
  save() {
    if (!this.file) return;
    clearTimeout(this.saveT);
    this.saveT = setTimeout(() => { try { fs.mkdirSync(DATA, { recursive: true }); const { synced, ...rest } = this.S; fs.writeFileSync(this.file, JSON.stringify(rest)); } catch (e) { logErr("sauvegarde", e.message); } }, 500);
  }
  wake() { const w = this.waiters; this.waiters = []; w.forEach(f => f()); }

  stop() {
    this.started = false; this.stopped = true;
    clearInterval(this.pump); clearInterval(this.tick); clearInterval(this.gapTick);
    for (const ws of this.sockets.values()) { ws.onclose = null; ws.close(); }
    this.sockets.clear(); this.peers.clear();
  }
  start() {
    this.used = Date.now();
    if (this.started) return; this.started = true; this.stopped = false;
    RELAYS.forEach(u => this.connect(u));
    this.pump = setInterval(() => { const x = this.outbox.shift(); if (x) try { this.publish(x[0], x[1]); } catch (e) { logErr(e); } }, 200);
    this.gapTick = setInterval(() => {
      for (const p of this.peers.values()) if (p.gap && Date.now() - p.gap > 4000 && p.ready.size) { p.in = Math.min(...p.ready.keys()); this.deliver(p); }
    }, 2000);
    this.tick = setInterval(() => {
      this.sayHi(); this.announce();
      const now = Date.now();
      for (const p of this.peers.values()) {
        if (p.gap && now - p.gap > 10000 && p.ready.size) { p.in = Math.min(...p.ready.keys()); this.deliver(p); }
        if (now - (p.last || 0) > 75000) this.peers.delete(p.dev);
      }
    }, 20000);
  }

  // --- relais
  selfChan() { return { id: "self:" + this.pid, key: this.pkey }; }
  topics() {
    const m = {};
    for (const L of Object.values(this.S.lists)) m[topic(L.id, L.key)] = L;
    const sc = this.selfChan(); m[topic(sc.id, sc.key)] = sc;
    return m;
  }
  publish(L, payload) {
    const tp = topic(L.id, L.key), content = encrypt(L.key, JSON.stringify(payload)), created = Math.floor(Date.now() / 1000);
    const ser = `[0,"${this.PUB}",${created},${KIND},[["t","${tp}"]],"${content}"]`;
    const id = sha(Buffer.from(ser));
    const msg = JSON.stringify(["EVENT", { id: hex(id), pubkey: this.PUB, created_at: created, kind: KIND, tags: [["t", tp]], content, sig: sign(this.priv, id) }]);
    for (const ws of this.sockets.values()) if (ws.readyState === 1) ws.send(msg);
  }
  queue(L, p) { this.outbox.push([L, p]); }
  connect(url) {
    let ws;
    try { ws = new WebSocket(url); } catch (e) { this.wsError = String(e && e.message || e); return setTimeout(() => !this.stopped && this.connect(url), 15000); }
    ws.onopen = () => { this.sockets.set(url, ws); this.subscribe(ws); if (this.sockets.size === 1) this.sayHi(); this.announce(); };
    ws.onmessage = e => { try { const a = JSON.parse(e.data); if (a[0] === "EVENT") this.onEvent(a[2]); } catch {} };
    ws.onerror = e => { this.wsError = String((e && (e.message || e.error?.message)) || "erreur de connexion"); };
    ws.onclose = () => { this.sockets.delete(url); if (!this.stopped) setTimeout(() => !this.stopped && this.connect(url), 15000); };
  }
  subscribe(ws) { ws.send(JSON.stringify(["REQ", "lcp", { kinds: [KIND], "#t": Object.keys(this.topics()), since: Math.floor(Date.now() / 1000) - 60 }])); }
  resubscribe() { for (const ws of this.sockets.values()) if (ws.readyState === 1) this.subscribe(ws); }
  me() { return { dev: this.tid, name: this.S.ident ? this.S.ident.name : "", of: this.S.ident ? this.S.ident.dev : "", ver: VERSION }; }
  announce() { if (this.S.ident) Object.values(this.S.lists).forEach(L => this.queue(L, Object.assign(this.me(), { k: "p" }))); }
  listRefs() { return Object.values(this.S.lists).map(L => ({ id: L.id, key: L.key, name: state(L).name })); }
  sayHi() {
    const gone = Object.keys(this.S.gone).filter(id => Date.now() - this.S.gone[id] < 30 * 86400000).map(id => ({ id, at: this.S.gone[id] }));
    this.queue(this.selfChan(), { k: "hi", tid: this.tid, ver: VERSION, ua: UA, lists: this.S.ident ? this.listRefs() : [], gone });
  }
  listsChanged() { this.resubscribe(); this.announce(); this.sayHi(); for (const p of this.peers.values()) this.send(p, this.hello(false)); }

  // --- échanges avec les téléphones (comme SyncHub.kt)
  peer(dev, name, L, of, ver) {
    let p = this.peers.get(dev);
    if (!p) { p = { dev, name, L, of: of || "", ver: ver || "", out: 0, in: 0, ready: new Map(), parts: new Map(), common: new Set(), last: Date.now() }; this.peers.set(dev, p); this.send(p, this.hello(false)); }
    if (of) p.of = of; if (ver) p.ver = ver; if (name) p.name = name;
    return p;
  }
  send(p, obj) {
    const text = JSON.stringify(obj), seq = p.out++, n = newId(8), pieces = text.match(new RegExp(`[\\s\\S]{1,${PIECE}}`, "g")) || [""];
    pieces.forEach((d, i) => this.queue(p.L, Object.assign(this.me(), { k: "m", to: p.dev, s: seq, n, i, c: pieces.length, d })));
  }
  hello(reply) { return { t: "hello", reply, lists: Object.keys(this.S.lists) }; }
  sendFull(p, L) {
    const ops = L.ops, parts = []; for (let i = 0; i < ops.length; i += CHUNK_OPS) parts.push(ops.slice(i, i + CHUNK_OPS));
    if (!parts.length) parts.push([]);
    parts.forEach((part, i) => this.send(p, { t: "ops", l: L.id, part: i, of: parts.length, ops: part }));
  }
  removedFrom(L, dev) { return state(L).members.some(x => x.dev === dev && !x.active); }
  broadcast(L, ops) { for (const p of this.peers.values()) if (p.common.has(L.id) && !this.removedFrom(L, p.dev)) ops.forEach(o => this.send(p, { t: "op", l: L.id, op: o })); }
  merge(L, ops) {
    const ids = new Set(L.ops.map(o => o.id)); let n = 0;
    for (const o of ops) if (o && o.id && !ids.has(o.id)) {
      L.ops.push(o); ids.add(o.id); n++;
      if (o.t === "member" && this.S.ident && o.target === this.S.ident.dev && o.state === "removed") setTimeout(() => this.S.lists[L.id] && this.deleteLocal(L.id), 0);
    }
    if (n) this.save();
    return n;
  }
  onMessage(p, text) {
    let m; try { m = JSON.parse(text); } catch { return; }
    const L = this.S.lists[m.l];
    switch (m.t) {
      case "hello": {
        const common = (m.lists || []).filter(id => this.S.lists[id] && !this.removedFrom(this.S.lists[id], p.dev));
        p.common = new Set(common);
        if (!m.reply) this.send(p, this.hello(true));
        common.forEach(id => this.sendFull(p, this.S.lists[id]));
        break;
      }
      case "ops": {
        if (!L || this.removedFrom(L, p.dev)) return;
        const key = p.dev + "|" + m.l; const buf = this.pendingOps.get(key) || { of: m.of, parts: new Map() };
        if (buf.of !== m.of) { buf.of = m.of; buf.parts.clear(); }
        buf.parts.set(m.part, m.ops || []); this.pendingOps.set(key, buf);
        if (buf.parts.size === buf.of) { this.pendingOps.delete(key); this.merge(L, [...buf.parts.values()].flat()); p.common.add(L.id); this.S.synced[L.id] = Date.now(); this.wake(); }
        break;
      }
      case "op": if (L && m.op && !this.removedFrom(L, p.dev)) this.merge(L, [m.op]); break;
    }
  }
  deliver(p) { while (p.ready.has(p.in)) { const t = p.ready.get(p.in); p.ready.delete(p.in); p.in++; this.onMessage(p, t); } p.gap = p.ready.size ? (p.gap || Date.now()) : 0; }
  onRelayed(p, m) {
    const c = m.c, i = m.i; if (!(c >= 1 && c <= 200 && i >= 0 && i < c)) return;
    const buf = p.parts.get(m.n) || new Array(c).fill(null); buf[i] = m.d; p.parts.set(m.n, buf);
    if (buf.some(x => x === null)) return;
    p.parts.delete(m.n);
    if (m.s === 0 && p.in > 0) { p.in = 0; p.ready.clear(); }
    // premier message d'un appareil qui nous connaissait déjà (connecteur redémarré) : partir de son numéro
    if (!p.got) { p.got = true; if (p.in === 0 && m.s > 0) p.in = m.s; }
    if (m.s < p.in) return;
    p.ready.set(m.s, buf.join(""));
    this.deliver(p);
  }
  onEvent(ev) {
    if (!ev || this.seenEv.has(ev.id)) return; this.seenEv.add(ev.id);
    if (this.seenEv.size > 4000) this.seenEv.delete(this.seenEv.values().next().value);
    if (ev.pubkey === this.PUB) return;
    const tp = (ev.tags || []).find(t => t[0] === "t")?.[1]; const L = this.topics()[tp]; if (!L) return;
    const plain = decrypt(L.key, ev.content); if (!plain) return;
    let m; try { m = JSON.parse(plain); } catch { return; }
    if (L.id.startsWith("self:")) return this.onSelf(m);
    if (!m.dev || m.dev === this.tid || !this.S.ident) return;
    if (this.removedFrom(L, m.dev)) return;
    const p0 = this.peers.get(m.dev); if (p0) p0.last = Date.now();
    if (m.k === "p") this.peer(m.dev, m.name, L, m.of, m.ver).last = Date.now();
    else if (m.k === "m" && m.to === this.tid) { const q = this.peer(m.dev, m.name, L, m.of, m.ver); q.last = Date.now(); this.onRelayed(q, m); }
  }

  // --- canal personnel avec le téléphone (comme PcLink.kt)
  onSelf(m) {
    if (m.k === "bye") { logErr("délié par le téléphone"); this.S = { ident: null, lists: {}, gone: {}, names: {}, prod: {}, synced: {} }; this.save(); this.resubscribe(); return; }
    if (m.k !== "id" || !m.dev) return;
    if (this.S.ident && this.S.ident.dev !== m.dev) return;
    const first = !this.S.ident;
    this.S.ident = { dev: m.dev, name: m.name || (this.S.ident && this.S.ident.name) || "" };
    if (m.org && m.org.prod) this.S.prod = m.org.prod;
    // notes verrouillées par un code sur le téléphone (2.7.4, clés « lock:liste » parmi les couleurs) : leur texte reste caché ici
    if (m.col) this.S.locks = Object.keys(m.col).filter(k => k.startsWith("lock:") && m.col[k] && m.col[k].c).map(k => k.slice(5));
    this.phoneSeen = Date.now();
    let added = false;
    const goneIds = (m.gone || []).map(g => (typeof g === "string" ? g : g && g.id));
    for (const id of goneIds) if (id && this.S.lists[id]) { delete this.S.lists[id]; this.S.gone[id] = Date.now(); added = true; }
    for (const r of m.lists || []) {
      if (!r.id || !r.key || this.S.lists[r.id] || goneIds.includes(r.id)) continue;
      if (this.S.gone[r.id] && Date.now() - this.S.gone[r.id] < 60000) continue;
      delete this.S.gone[r.id];
      this.S.lists[r.id] = { id: r.id, key: r.key, ops: [] }; this.S.names[r.id] = r.name || ""; added = true;
    }
    this.save(); this.wake();
    if (added || first) this.listsChanged();
    // le téléphone (même identifiant de transport que son « dev ») : se présenter tout de suite,
    // sans attendre sa prochaine annonce (jusqu'à 20 s)
    const L0 = Object.values(this.S.lists)[0];
    if (L0 && !this.peers.has(m.dev)) this.peer(m.dev, this.S.ident.name, L0, "", "");
  }

  // --- attendre d'être à jour
  waitFor(cond, ms) {
    return new Promise(ok => {
      const end = Date.now() + ms;
      const check = () => { if (cond()) return ok(true); if (Date.now() >= end) return ok(false); this.waiters.push(check); setTimeout(check, Math.min(1000, end - Date.now())); };
      check();
    });
  }
  /** Relie si besoin, puis attend le journal complet de chaque liste (au plus ~25 s). */
  async ready() {
    this.start();
    if (!this.S.ident) await this.waitFor(() => this.S.ident, 25000);
    if (!this.S.ident) return false;
    if (Date.now() - this.phoneSeen > 45000) { this.sayHi(); await this.waitFor(() => Date.now() - this.phoneSeen < 5000, 12000); }
    await this.waitFor(() => Object.keys(this.S.lists).every(id => this.S.synced[id]), 20000);
    return true;
  }
  async flush() { await this.waitFor(() => !this.outbox.length, 30000); await new Promise(r => setTimeout(r, 800)); }

  // --- opérations (comme Repo.kt)
  op(listId, t, item, fill) {
    const L = this.S.lists[listId];
    const c = L.ops.reduce((m, o) => Math.max(m, o.c || 0), 0) + 1;
    const o = Object.assign({ id: newId(16), c, dev: this.S.ident.dev, who: this.S.ident.name, at: Date.now(), t }, item ? { i: item } : {}, fill || {});
    L.ops.push(o); this.save();
    this.broadcast(L, [o]);
    return o;
  }
  deleteLocal(listId) { delete this.S.lists[listId]; this.S.gone[listId] = Date.now(); this.save(); this.listsChanged(); }
}

const sessions = new Map();
function session(token) {
  if (!/^[A-Za-z0-9_-]{24,128}$/.test(token || "")) return null;
  let s = sessions.get(token);
  // gelée depuis plus de 20 s : elle a pu manquer des changements, on repart d'une session neuve
  if (s && SERVERLESS && Date.now() - s.used > 20000) { s.stop(); sessions.delete(token); s = null; }
  if (!s) { s = new Session(token); sessions.set(token, s); }
  s.start();
  return s;
}
// une adresse inutilisée depuis 24 h se déconnecte des relais (elle se reconnecte à la demande suivante)
setInterval(() => { for (const [t, s] of sessions) if (Date.now() - s.used > 86400000 && !LISTUP_KEEP.has(t)) { s.stop(); sessions.delete(t); } }, 3600000).unref();

// ------------------------------------------------------------ outils MCP
const KINDS = { shop: "Shopping list", todo: "To do list", action: "Action liste", note: "Note" };
const STATUS_LABEL = { shop: { todo: "à prendre", cart: "pris", later: "reporté" }, todo: { todo: "à faire", cart: "fait", later: "reporté" } };
const STATUS_IN = { a_faire: "todo", a_prendre: "todo", todo: "todo", fait: "cart", pris: "cart", caddie: "cart", cart: "cart", reporte: "later", later: "later" };
const PRIO = { 1: "basse", 2: "normale", 3: "haute" };
const PRIO_IN = { basse: 1, normale: 2, haute: 3, 1: 1, 2: 2, 3: 3 };
const UNIT_IN = { piece: "piece", pieces: "piece", "pièce": "piece", "pièces": "piece", kg: "kg", l: "l", litre: "l", litres: "l" };
const day = ms => { const d = new Date(ms); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; };
const parseDue = s => {
  if (s === undefined || s === null) return undefined;
  if (s === "" || s === "aucune") return 0;
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(s).trim()); if (!m) throw new Error("Date attendue au format AAAA-MM-JJ : " + s);
  return new Date(+m[1], +m[2] - 1, +m[3], 12).getTime();
};

const T = (name, description, properties = {}, required = []) => ({ name, description, inputSchema: { type: "object", properties, required, additionalProperties: false } });
const LISTE = { type: "string", description: "Nom de la liste (ou son début, sans tenir compte des majuscules/accents) ou son id" };
const ELEM = { type: "string", description: "Nom du produit/de la tâche (ou son début) ou son id" };
const ITEM_FIELDS = {
  nom: { type: "string", description: "Nom du produit ou titre de la tâche (majuscule initiale ajoutée)" },
  description: { type: "string", description: "Marque / précisions (produit) ou description (tâche)" },
  quantite: { type: "number", description: "Shopping list : quantité (1 par défaut)" },
  unite: { type: "string", enum: ["piece", "kg", "l"], description: "Shopping list : unité (piece par défaut)" },
  responsable: { type: "string", description: "To do list : prénom d'un participant de la liste ; Action liste : nom libre. Vide = le créateur de la liste" },
  demandeur: { type: "string", description: "To do / Action liste : nom libre de la personne qui demande (\"\" pour l'enlever)" },
  date_demande: { type: "string", description: "Action liste : date de la demande AAAA-MM-JJ (par défaut le jour de l'ajout)" },
  priorite: { type: "string", enum: ["basse", "normale", "haute"], description: "To do / Action liste" },
  echeance: { type: "string", description: "To do / Action liste : date d'objectif AAAA-MM-JJ (\"\" pour l'enlever)" },
};
const TOOLS = [
  T("listup_etat", "État du connecteur ListUp : relié ou non au téléphone, téléphones joignables, nombre de listes. À appeler d'abord si un autre outil échoue."),
  T("listup_listes", "Toutes les listes ListUp (Shopping, To do, Action) avec leur type, le nombre d'éléments par état, les participants et les messages."),
  T("listup_voir_liste", "Contenu détaillé d'une liste : éléments (état, quantité, description, demandeur, responsable, priorité, échéance, catégorie), participants, messages.", { liste: LISTE }, ["liste"]),
  T("listup_ajouter", "Ajoute un ou plusieurs produits (Shopping list) ou tâches (To do / Action liste) à une liste.", {
    liste: LISTE,
    elements: { type: "array", minItems: 1, items: { type: "object", properties: ITEM_FIELDS, required: ["nom"], additionalProperties: false } },
  }, ["liste", "elements"]),
  T("listup_modifier", "Modifie un élément existant (seuls les champs donnés changent).", { liste: LISTE, element: ELEM, ...ITEM_FIELDS }, ["liste", "element"]),
  T("listup_changer_etat", "Change l'état d'un ou plusieurs éléments : a_faire (= à prendre), fait (= pris, dans le caddie) ou reporte (Shopping list seulement ; dans une To do / Action liste, reporter = changer échéance et priorité avec listup_modifier).", {
    liste: LISTE, elements: { type: "array", minItems: 1, items: ELEM }, etat: { type: "string", enum: ["a_faire", "fait", "reporte"] },
  }, ["liste", "elements", "etat"]),
  T("listup_supprimer", "Supprime un ou plusieurs éléments d'une liste.", { liste: LISTE, elements: { type: "array", minItems: 1, items: ELEM } }, ["liste", "elements"]),
  T("listup_message", "Écrit dans la messagerie d'une liste : nouveau message à tous (éventuellement à propos d'un élément) ou réponse à un message existant.", {
    liste: LISTE, texte: { type: "string" },
    element: { type: "string", description: "Facultatif : élément concerné par le message" },
    repondre_a: { type: "string", description: "Facultatif : id du message auquel répondre (voir listup_voir_liste)" },
  }, ["liste", "texte"]),
  T("listup_creer_liste", "Crée une nouvelle liste (elle apparaît aussi sur le téléphone). Type note : une note seule (titre = nom, texte dans « texte »).", { nom: { type: "string" }, type: { type: "string", enum: ["shop", "todo", "action", "note"], description: "shop = Shopping list, todo = To do list, action = Action liste, note = Note (titre + texte)" }, texte: { type: "string", description: "Note seulement : son texte" } }, ["nom", "type"]),
  T("listup_ecrire_note", "Remplace le texte d'une note (type note) ; elle repasse « à lire » chez les autres participants. Mise en forme (ListUp 2.7.9) en Markdown léger, montrée mise en forme dans l'appli : **gras**, *italique*, __souligné__ (pas du gras ici), ~~barré~~, ==surligné==, [texte](https://adresse) ; en début de ligne : \"# \" titre, \"- \" puce, \"1. \" numéro, \"- [ ] \" case à cocher, \"- [x] \" case cochée. Pas d'autre Markdown (pas de tableaux ni de ##).", { liste: { type: "string", description: "Titre (ou id) de la note" }, texte: { type: "string", description: "Texte complet de la note, en Markdown léger (voir la description)" } }, ["liste", "texte"]),
  T("listup_renommer_liste", "Renomme une liste (pour tous ses participants).", { liste: LISTE, nom: { type: "string" } }, ["liste", "nom"]),
  T("listup_invitation", "Texte d'invitation (lien) à envoyer par WhatsApp ou e-mail pour faire rejoindre une liste.", { liste: LISTE }, ["liste"]),
];

const cap = s => { s = String(s || "").trim(); return s ? s[0].toUpperCase() + s.slice(1) : s; };
function findList(se, q) {
  const ls = Object.values(se.S.lists); const n = normalize(q);
  const l = ls.find(l => l.id === q) || ls.find(l => normalize(state(l).name) === n) || ls.find(l => normalize(state(l).name).startsWith(n)) || ls.find(l => normalize(state(l).name).includes(n));
  if (!l) throw new Error(`Liste introuvable : « ${q} ». Listes : ${ls.map(l => state(l).name).join(", ") || "aucune"}`);
  return l;
}
function findItem(st, q) {
  const n = normalize(q);
  const x = st.items.find(x => x.id === q) || st.items.find(x => normalize(x.name) === n) || st.items.find(x => normalize(x.name).startsWith(n)) || st.items.find(x => normalize(x.name).includes(n));
  if (!x) throw new Error(`Élément introuvable dans « ${st.name} » : « ${q} »`);
  return x;
}
function memberName(st, dev) { return st.members.find(m => m.dev === dev)?.name || ""; }
function resolveTo(st, who) {
  if (who === undefined) return undefined;
  if (st.isAction || !who) return String(who || "").trim();
  const n = normalize(who); const act = st.members.filter(m => m.active);
  const m = act.find(m => normalize(m.name) === n) || act.find(m => normalize(m.name).startsWith(n));
  if (!m) throw new Error(`« ${who} » n'est pas participant de « ${st.name} » (participants : ${act.map(m => m.name).join(", ")})`);
  return m.dev;
}
function todoFill(st, a, base) {
  const f = {};
  const to = resolveTo(st, a.responsable); if (to !== undefined) f.to = to; else if (base) f.to = base.to; else f.to = "";
  if (a.priorite !== undefined) { if (!PRIO_IN[a.priorite]) throw new Error("Priorité : basse, normale ou haute"); f.prio = PRIO_IN[a.priorite]; } else f.prio = base ? base.prio : 2;
  const due = parseDue(a.echeance); f.due = due !== undefined ? due : base ? base.due : 0;
  f.req = a.demandeur !== undefined ? cap(a.demandeur) : base ? (base.req || "") : "";
  if (st.isAction && a.date_demande) { const t = parseDue(a.date_demande); if (t) f.asked = t; }
  return f;
}
function itemView(se, st, x) {
  const kindKey = st.isTodo ? "todo" : "shop";
  const v = { id: x.id, nom: x.name, etat: STATUS_LABEL[kindKey][x.status] };
  if (x.brand) v.description = x.brand;
  if (!st.isTodo) {
    if (!(x.qty === 1 && x.unit === "piece")) v.quantite = `${x.qty} ${x.unit === "piece" ? "pièce(s)" : x.unit === "kg" ? "kg" : "L"}`;
    const cat = se.S.prod[normalize(x.name)] || x.ray; if (cat) v.categorie = cat;
  } else {
    v.responsable = st.isAction ? (x.to || memberName(st, st.creator)) : memberName(st, x.to || st.creator);
    if (x.req) v.demandeur = x.req;
    if (st.isAction) { const t = x.asked > 0 ? x.asked : x.asked < 0 ? 0 : (x.addedAt ? (d => Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()))(new Date(x.addedAt)) : 0); if (t) v.date_demande = day(t); }
    v.priorite = PRIO[x.prio] || "normale";
    if (x.due) v.echeance = day(x.due);
  }
  if (x.status !== "todo" && x.statusBy) v.par = x.statusBy;
  if (x.addedBy) v.ajoute_par = x.addedBy;
  return v;
}
function counts(st) { const c = { todo: 0, cart: 0, later: 0 }; st.items.forEach(x => c[x.status]++); const L = STATUS_LABEL[st.isTodo ? "todo" : "shop"]; return { [L.todo]: c.todo, [L.cart]: c.cart, [L.later]: c.later }; }
const fmtTime = ms => new Date(ms).toLocaleString("fr-FR", { timeZone: "Europe/Paris", dateStyle: "short", timeStyle: "short" });

async function callTool(se, name, a) {
  a = a || {};
  if (name === "listup_etat") {
    se.start();
    if (!se.S.ident) await se.waitFor(() => se.S.ident, 8000);
    const phones = [...se.peers.values()].filter(p => !p.dev.startsWith("zz")).map(p => p.name);
    return {
      relie: !!se.S.ident, prenom: se.S.ident?.name || null,
      telephone_vu: se.phoneSeen ? fmtTime(se.phoneSeen) : "jamais (depuis le démarrage du connecteur)",
      appareils_joignables: phones, relais_ouverts: [...se.sockets.keys()], listes: Object.keys(se.S.lists).length, diagnostic: se.diag(),
      ...(se.S.ident ? {} : { a_faire: "Pas encore relié. Ouvrir l'adresse du connecteur dans un navigateur de PC, puis sur le téléphone : ListUp › Listes › icône PC › Relier un PC › scanner le QR code." }),
    };
  }
  if (!(await se.ready())) throw new Error("Le connecteur n'est pas relié au téléphone, ou le téléphone ne répond pas. " + se.diag());
  const ident = se.S.ident;
  const unsynced = Object.values(se.S.lists).filter(L => !se.S.synced[L.id]).map(L => state(L).name || se.S.names[L.id]);
  const warn = unsynced.length ? { attention: `Pas encore reçu du téléphone : ${unsynced.join(", ")} (contenu peut-être incomplet)` } : {};

  if (name === "listup_listes") {
    return { prenom: ident.name, listes: Object.values(se.S.lists).map(L => { const st = state(L); return {
      id: L.id, nom: L.ops.length ? st.name : se.S.names[L.id] || st.name, type: KINDS[st.kind] || KINDS.shop, ...(st.isNote ? (locked(se, L.id) ? { verrouillee: true } : { debut: st.text.slice(0, 80) }) : counts(st)),
      participants: st.members.filter(m => m.active).map(m => m.name), messages: st.questions.length,
    }; }), ...warn };
  }
  if (name === "listup_creer_liste") {
    if (!KINDS[a.type]) throw new Error("type : shop, todo, action ou note");
    const id = newId(12);
    se.S.lists[id] = { id, key: newId(24), ops: [] }; delete se.S.gone[id]; se.S.synced[id] = Date.now();
    se.op(id, "name", null, { name: cap(a.nom) }); se.op(id, "kind", null, { kind: a.type }); se.op(id, "member", null, { target: ident.dev, name: ident.name, state: "active" });
    if (a.type === "note" && a.texte) se.op(id, "text", null, { text: String(a.texte) });
    se.listsChanged(); await se.flush();
    return { ok: true, id, nom: cap(a.nom), type: KINDS[a.type] };
  }
  const L = findList(se, a.liste), st = state(L);
  switch (name) {
    case "listup_ecrire_note": {
      if (!st.isNote) throw new Error(`« ${st.name} » n'est pas une note`);
      if (locked(se, L.id)) throw new Error(`« ${st.name} » est verrouillée par un code sur le téléphone : elle ne peut pas être lue ni modifiée ici`);
      se.op(L.id, "text", null, { text: String(a.texte) }); await se.flush();
      return { ok: true, note: st.name };
    }
    case "listup_voir_liste": {
      if (st.isNote) return { id: L.id, titre: st.name, type: "Note", texte: locked(se, L.id) ? "(note verrouillée par un code sur le téléphone : texte caché)" : st.text, creee_le: st.createdAt ? day(st.createdAt) : null, creee_par: st.createdBy, participants: st.members.filter(m => m.active).map(m => m.name), ...warn };
      const byStatus = s => st.items.filter(x => x.status === s).map(x => itemView(se, st, x));
      const Lb = STATUS_LABEL[st.isTodo ? "todo" : "shop"];
      return {
        id: L.id, nom: st.name, type: KINDS[st.kind] || KINDS.shop, createur: memberName(st, st.creator),
        participants: st.members.filter(m => m.active).map(m => m.name),
        [Lb.todo]: byStatus("todo"), ...(st.isTodo ? {} : { [Lb.later]: byStatus("later") }), [Lb.cart]: byStatus("cart"),
        messages: st.questions.map(q => ({ id: q.id, de: q.who, le: fmtTime(q.at), texte: q.text, ...(q.item ? { element: st.items.find(x => x.id === q.item)?.name || q.item } : {}), reponses: q.answers.map(r => ({ de: r.who, le: fmtTime(r.at), texte: r.text })) })),
        documents: st.tickets.map(t => ({ de: t.who, fichier: t.file || t.mime, le: fmtTime(t.at), ...(t.item ? { element: st.items.find(x => x.id === t.item)?.name || "" } : {}) })),
        ...warn,
      };
    }
    case "listup_ajouter": {
      const done = [];
      for (const e of a.elements) {
        const fill = { name: cap(e.nom), qty: 1, unit: "piece", brand: cap(e.description || ""), s: "todo" };
        if (!st.isTodo) { if (e.quantite != null) fill.qty = Number(e.quantite); if (e.unite) { if (!UNIT_IN[e.unite]) throw new Error("unité : piece, kg ou l"); fill.unit = UNIT_IN[e.unite]; } }
        else Object.assign(fill, todoFill(st, e));
        const id = newId(12); se.op(L.id, "add", id, fill); done.push(fill.name);
      }
      await se.flush();
      return { ok: true, liste: st.name, ajoutes: done };
    }
    case "listup_modifier": {
      const x = findItem(st, a.element);
      const fill = { name: a.nom !== undefined ? cap(a.nom) : x.name, qty: x.qty, unit: x.unit, brand: a.description !== undefined ? cap(a.description) : x.brand };
      if (!st.isTodo) { if (a.quantite != null) fill.qty = Number(a.quantite); if (a.unite) { if (!UNIT_IN[a.unite]) throw new Error("unité : piece, kg ou l"); fill.unit = UNIT_IN[a.unite]; } }
      else Object.assign(fill, todoFill(st, a, x));
      se.op(L.id, "edit", x.id, fill); await se.flush();
      return { ok: true, avant: itemView(se, st, x), apres: itemView(se, state(L), state(L).items.find(y => y.id === x.id)) };
    }
    case "listup_changer_etat": {
      const s = STATUS_IN[a.etat]; if (!s) throw new Error("état : a_faire, fait ou reporte");
      if (s === "later" && st.isTodo) throw new Error("To do / Action liste : pas d'état « reporté ». Pour reporter, changer l'échéance et/ou la priorité avec listup_modifier.");
      const items = a.elements.map(q => findItem(st, q));
      items.forEach(x => se.op(L.id, "status", x.id, { s }));
      await se.flush();
      return { ok: true, liste: st.name, etat: STATUS_LABEL[st.isTodo ? "todo" : "shop"][s], elements: items.map(x => x.name) };
    }
    case "listup_supprimer": {
      const items = a.elements.map(q => findItem(st, q));
      items.forEach(x => se.op(L.id, "del", x.id));
      await se.flush();
      return { ok: true, liste: st.name, supprimes: items.map(x => x.name) };
    }
    case "listup_message": {
      const text = cap(a.texte);
      if (a.repondre_a) {
        const q = st.questions.find(q => q.id === a.repondre_a); if (!q) throw new Error("Message introuvable : " + a.repondre_a);
        se.op(L.id, "answer", q.id, { text });
      } else {
        const item = a.element ? findItem(st, a.element).id : null;
        se.op(L.id, "ask", newId(12), item ? { text, item } : { text });
      }
      await se.flush();
      return { ok: true, liste: st.name, envoye: text };
    }
    case "listup_renommer_liste": { se.op(L.id, "name", null, { name: cap(a.nom) }); await se.flush(); se.sayHi(); return { ok: true, ancien: st.name, nouveau: cap(a.nom) }; }
    case "listup_invitation": {
      const link = INVITE + [L.id, L.key, encodeURIComponent(st.name)].join(".");
      return { texte: `📋 Liste « ${st.name} » sur ListUp\n${ident.name} vous invite :\n${link}` };
    }
  }
  throw new Error("Outil inconnu : " + name);
}

/** Note verrouillée sur le téléphone (2.7.4). */
function locked(se, id) { return (se.S.locks || []).includes(id); }

// ------------------------------------------------------------ protocole MCP (JSON-RPC)
const INSTRUCTIONS = "Connecteur de l'appli ListUp de l'utilisateur (listes de courses « Shopping list », listes de tâches « To do list » et « Action liste », et notes (titre + texte), partagées avec d'autres personnes). " +
  "Les changements sont faits au nom de l'utilisateur et arrivent sur les téléphones de tous les participants en quelques secondes. " +
  "Commencer par listup_listes pour connaître les noms exacts. Shopping list : états à prendre / pris (dans le caddie) / reporté. To do : à faire / fait / reporté. " +
  "Ne jamais supprimer d'éléments ou de listes sans demande explicite.";
async function rpc(se, msg) {
  const { id, method, params } = msg || {};
  const res = result => ({ jsonrpc: "2.0", id, result });
  const err = (code, message) => ({ jsonrpc: "2.0", id: id ?? null, error: { code, message } });
  if (!msg || msg.jsonrpc !== "2.0" || typeof method !== "string") return err(-32600, "Requête invalide");
  if (id === undefined || id === null) { if (method === "notifications/initialized") se.start(); return null; } // notification
  switch (method) {
    case "initialize":
      se.start();
      return res({ protocolVersion: params?.protocolVersion || "2025-06-18", capabilities: { tools: { listChanged: false } }, serverInfo: { name: "listup", title: "ListUp", version: "1.0.0" }, instructions: INSTRUCTIONS });
    case "ping": return res({});
    case "tools/list": return res({ tools: TOOLS });
    case "tools/call":
      try {
        const out = await callTool(se, params?.name, params?.arguments);
        return res({ content: [{ type: "text", text: JSON.stringify(out, null, 1) }] });
      } catch (e) { return res({ content: [{ type: "text", text: "Erreur : " + e.message }], isError: true }); }
    case "resources/list": return res({ resources: [] });
    case "prompts/list": return res({ prompts: [] });
    default: return err(-32601, "Méthode inconnue : " + method);
  }
}

// ------------------------------------------------------------ pages (navigateur)
const esc = x => String(x).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/"/g, "&quot;");
function page(body) {
  return `<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>ListUp · connecteur IA</title><meta name="robots" content="noindex"><meta name="referrer" content="no-referrer">
<style>body{font-family:system-ui,sans-serif;margin:0;background:linear-gradient(160deg,#5b9bff,#2a4bc8 45%,#0b1f6e);min-height:100vh;color:#fff;display:flex;align-items:center;justify-content:center}
.c{background:#fff;color:#0b1f6e;border-radius:20px;padding:28px 32px;max-width:460px;margin:16px;text-align:center;box-shadow:0 10px 40px #0005}
h1{font-size:20px;margin:0 0 6px}p{font-size:15px;line-height:1.45;margin:10px 0}#qr{margin:16px auto;width:240px;height:240px}#qr img{width:240px;height:240px}
.ok{font-size:44px}.s{font-size:13px;color:#555}.a{font-family:monospace;font-size:12px;word-break:break-all;background:#eef2ff;border-radius:8px;padding:8px;margin:8px 0}
button{border:0;border-radius:12px;padding:12px 20px;font-size:16px;color:#fff;background:linear-gradient(160deg,#5b9bff,#2a4bc8 60%,#0b1f6e);cursor:pointer}</style></head><body><div class="c">${body}</div></body></html>`;
}
function homePage() {
  return page(`<h1>Connecteur IA pour ListUp</h1>
<p>Permet à une IA (Claude, ou toute IA qui accepte les connecteurs MCP) de lire et de modifier vos listes ListUp.</p>
<p><button onclick="const b=crypto.getRandomValues(new Uint8Array(24));location.href='/mcp/'+btoa(String.fromCharCode(...b)).replace(/\\+/g,'-').replace(/\\//g,'_').replace(/=+$/,'')">Créer mon adresse</button></p>
<p class="s">Chaque personne crée sa propre adresse, secrète. Elle est fabriquée dans votre navigateur, ce serveur ne garde rien.</p>`);
}
function linkPage(se) {
  const linked = !!se.S.ident;
  const addr = `<p class="s">Adresse du connecteur (secrète : ne la donnez à personne) :</p><div class="a" id="ad"></div>
<p><button onclick="navigator.clipboard.writeText(location.href.split('#')[0]).then(()=>this.textContent='Copiée ✓')">Copier l'adresse</button></p>
<p class="s">Claude : Réglages › Connecteurs › Ajouter un connecteur personnalisé › coller l'adresse.<br>Autre IA : ajouter un serveur MCP (HTTP) avec cette adresse.<br>Gardez aussi cette page en favori.</p>
<script>document.getElementById("ad").textContent=location.href.split('#')[0]</script>`;
  return page(linked
    ? `<div class="ok">✓</div><h1>Connecteur relié</h1><p>Relié au téléphone de <b>${esc(se.S.ident.name)}</b> · ${Object.keys(se.S.lists).length} liste(s).</p>${addr}<p class="s">Pour le délier : sur le téléphone, Listes › icône PC › « ${UA} » › Délier.</p>`
    : `<h1>1. Relier ListUp</h1><p>Sur le téléphone : <b>ListUp › Listes › icône PC › Relier un PC</b>, puis scanner ce QR code.</p><div id="qr"></div><p class="s">En attente du téléphone (laissé allumé avec ListUp)…</p>
<h1 style="margin-top:22px">2. Ajouter à votre IA</h1>${addr}
<script src="${QRLIB}"></script><script>
const t=${JSON.stringify(se.qr)};try{const q=qrcode(0,"M");q.addData(t);q.make();document.getElementById("qr").innerHTML=q.createImgTag(6,8);}catch(e){document.getElementById("qr").textContent=t;}
setInterval(()=>fetch(location.href,{headers:{accept:"application/json"}}).then(r=>r.json()).then(j=>{if(j.relie)location.reload()}).catch(()=>{}),4000);
</script>`);
}

// ------------------------------------------------------------ serveur HTTP (MCP « streamable HTTP », sans session)
const CORS = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "*", "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS", "Access-Control-Expose-Headers": "Mcp-Session-Id" };
/** Une requête HTTP (serveur Node ou fonction Vercel). */
export async function handle(req, res) {
  const url = new URL(req.url, "http://x");
  const send = (code, body, type = "application/json") => { res.writeHead(code, { "Content-Type": type + "; charset=utf-8", "Cache-Control": "no-store", ...CORS }); res.end(typeof body === "string" ? body : JSON.stringify(body)); };
  if (req.method === "OPTIONS") return send(204, "");
  if (url.pathname === "/health") return send(200, "ok", "text/plain");
  const token = url.searchParams.get("token") || (/^\/mcp\/([^/]+)\/?$/.exec(url.pathname) || [])[1];
  if (!token) return url.pathname === "/" || url.pathname.startsWith("/api") ? send(200, homePage(), "text/html") : send(404, { error: "introuvable" });
  const se = session(token);
  if (!se) return send(404, { error: "introuvable" });
  if (req.method === "GET") {
    if ((req.headers.accept || "").includes("text/html")) { if (!se.S.ident) await se.waitFor(() => se.S.ident, 6000); return send(200, linkPage(se), "text/html"); }
    if ((req.headers.accept || "").includes("application/json")) return send(200, { relie: !!se.S.ident });
    return send(405, { error: "Utiliser POST" });
  }
  if (req.method === "DELETE") return send(200, {});
  if (req.method !== "POST") return send(405, { error: "Méthode non permise" });
  let msg = req.body;
  if (msg === undefined) { let body = ""; for await (const ch of req) { body += ch; if (body.length > 1e6) return send(413, { error: "trop gros" }); } msg = body; }
  if (typeof msg === "string" || Buffer.isBuffer(msg)) { try { msg = JSON.parse(String(msg)); } catch { return send(400, { jsonrpc: "2.0", id: null, error: { code: -32700, message: "JSON invalide" } }); } }
  const out = Array.isArray(msg) ? (await Promise.all(msg.map(x => rpc(se, x)))).filter(Boolean) : await rpc(se, msg);
  if (!out || (Array.isArray(out) && !out.length)) { res.writeHead(202, CORS); return res.end(); }
  send(200, out);
}

function serveHttp() {
  const port = +(process.env.PORT || 7860);
  http.createServer((req, res) => handle(req, res).catch(e => { logErr(e); try { res.writeHead(500); res.end(); } catch {} }))
    .listen(port, () => logErr(`ListUp MCP à l'écoute sur le port ${port}`));
  for (const t of LISTUP_KEEP) session(t);
}

// ------------------------------------------------------------ stdio (Claude Desktop, Claude Code)
function serveStdio() {
  const i = process.argv.indexOf("--token"); const token = i > 0 ? process.argv[i + 1] : process.env.LISTUP_TOKEN;
  const se = session(token);
  if (!se) { logErr("Jeton manquant ou trop court (--token, 24 caractères au moins)"); process.exit(1); }
  logErr("Pour relier : scanner avec le téléphone (Listes › icône PC › Relier un PC) le QR code de ce texte :", se.qr);
  let buf = "";
  process.stdin.setEncoding("utf8");
  process.stdin.on("data", async d => {
    buf += d; let k;
    while ((k = buf.indexOf("\n")) >= 0) {
      const line = buf.slice(0, k).trim(); buf = buf.slice(k + 1); if (!line) continue;
      let msg; try { msg = JSON.parse(line); } catch { process.stdout.write(JSON.stringify({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "JSON invalide" } }) + "\n"); continue; }
      const out = Array.isArray(msg) ? (await Promise.all(msg.map(x => rpc(se, x)))).filter(Boolean) : await rpc(se, msg);
      if (out && (!Array.isArray(out) || out.length)) process.stdout.write(JSON.stringify(out) + "\n");
    }
  });
  process.stdin.on("end", () => process.exit(0));
}

export { Session, state, rpc, session };
if (process.argv[1] && import.meta.url.endsWith(path.basename(process.argv[1]))) (STDIO ? serveStdio : serveHttp)();
