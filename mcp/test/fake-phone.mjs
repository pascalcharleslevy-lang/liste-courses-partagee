// Faux téléphone pour tester le connecteur : répond au canal personnel comme PcLink.kt et partage une liste.
// node fake-phone.mjs <jeton du connecteur> <minutes>
import crypto from "node:crypto";
import { Session, state } from "../listup-mcp.mjs";
const token = process.argv[2], minutes = +(process.argv[3] || 3);
const pc = new Session(token); // seulement pour connaître pid/pkey dérivés du jeton (≈ scanner le QR)
const phone = new Session("faux-telephone-" + crypto.randomBytes(12).toString("hex"));
const DEV = "a" + crypto.randomBytes(7).toString("hex");
phone.tid = DEV;
phone.S.ident = { dev: DEV, name: "Pascal" };
const LID = "test" + crypto.randomBytes(4).toString("hex");
phone.S.lists[LID] = { id: LID, key: crypto.randomBytes(12).toString("hex"), ops: [] };
phone.S.synced[LID] = 1;
phone.op(LID, "name", null, { name: "Courses test" }); phone.op(LID, "kind", null, { kind: "shop" });
phone.op(LID, "member", null, { target: DEV, name: "Pascal", state: "active" });
phone.op(LID, "add", "it1", { name: "Lait", qty: 2, unit: "piece", brand: "", s: "todo" });
phone.op(LID, "add", "it2", { name: "Pain", qty: 1, unit: "piece", brand: "", s: "todo" });
phone.selfChan = () => ({ id: "self:" + pc.pid, key: pc.pkey });
phone.sayHi = () => {};
phone.onSelf = m => {
  if (m.k !== "hi") return;
  for (const r of m.lists || []) if (!phone.S.lists[r.id]) { phone.S.lists[r.id] = { id: r.id, key: r.key, ops: [] }; phone.S.synced[r.id] = 1; phone.listsChanged(); console.error("téléphone : nouvelle liste du PC", r.name); }
  phone.queue(phone.selfChan(), { k: "id", dev: DEV, name: "Pascal", lists: phone.listRefs(), gone: [], org: { cats: [], prod: { lait: "Crèmerie" } } });
};
phone.start();
const show = () => { for (const L of Object.values(phone.S.lists)) { const st = state(L); console.error(`[téléphone] ${st.name} (${st.kind}) :`, st.items.map(x => `${x.name}=${x.status}`).join(", "), "| msgs:", st.questions.map(q => q.text).join(" / ")); } };
const iv = setInterval(show, 15000);
setTimeout(() => { show(); clearInterval(iv); process.exit(0); }, minutes * 60000);
