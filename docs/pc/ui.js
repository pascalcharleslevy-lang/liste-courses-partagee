/* ListUp sur PC : l'interface (maquette validée le 5 décembre 2026). */
(function () {
  "use strict";
  const app = document.getElementById("app"), modal = document.getElementById("modal"), toastEl = document.getElementById("toast");
  const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  const S = () => LU.S;

  // ------------------------------------------------------------ icônes (Material, comme l'appli)
  const P = {
    msg: "M21 6h-2v9H6v2c0 .55.45 1 1 1h11l4 4V7c0-.55-.45-1-1-1zm-4 6V3c0-.55-.45-1-1-1H3c-.55 0-1 .45-1 1v14l4-4h10c.55 0 1-.45 1-1z",
    later: "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z",
    act: "M12 2a10 10 0 1 1 0 20a10 10 0 1 1 0-20zM12 3.9a8.1 8.1 0 1 1 0 16.2a8.1 8.1 0 1 1 0-16.2zM10.9 6.4h2.2l4.2 10.6h-2.3l-.9-2.5h-4.2l-.9 2.5H6.7zM10.6 12.6h2.8L12 8.8z",
    cal: "M19 4h-1V2h-2v2H8V2H6v2H5c-1.11 0-1.99.9-1.99 2L3 20a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V10h14v10zM9 14H7v-2h2v2zm4 0h-2v-2h2v2zm4 0h-2v-2h2v2z",
    chevl: "M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z",
    chevr: "M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z",
    ok: "M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z",
    back: "M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8z",
    drag: "M3 18h18v-2H3v2zm0-5h18v-2H3v2zm0-7v2h18V6H3z",
    share: "M15 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm-9-2V7H4v3H1v2h3v3h2v-3h3v-2H6zm9 4c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
    shop: "M22 7h-9v2h9V7zm0 8h-9v2h9v-2zM5.54 11 2 7.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 11zm0 8L2 15.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 19z",
    cart: "M18 7l-1.41-1.41-6.34 6.34 1.41 1.41L18 7zm4.24-1.41L11.66 16.17 7.48 12l-1.41 1.41L11.66 19l12-12-1.42-1.41zM.41 13.41 6 19l1.41-1.41L1.83 12 .41 13.41z",
    docs: "M12 15.2a3.2 3.2 0 1 0 0-6.4 3.2 3.2 0 0 0 0 6.4zM9 2 7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9z",
    pc: "M20 18c1.1 0 1.99-.9 1.99-2L22 6c0-1.1-.9-2-2-2H4c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2H0v2h24v-2h-4zM4 6h16v10H4V6z",
    more: "M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z",
    del: "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
    x: "M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z",
    down: "M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z",
    right: "M8.59 16.59 13.17 12 8.59 7.41 10 6l6 6-6 6z",
    cartic: "M7 18c-1.1 0-1.99.9-1.99 2S5.9 22 7 22s2-.9 2-2-.9-2-2-2zM1 2v2h2l3.6 7.59-1.35 2.45c-.16.28-.25.61-.25.96 0 1.1.9 2 2 2h12v-2H7.42c-.14 0-.25-.11-.25-.25l.03-.12.9-1.63h7.45c.75 0 1.41-.41 1.75-1.03l3.58-6.49A1.003 1.003 0 0 0 20 4H5.21l-.94-2H1z",
  };
  const ic = (k, fill = "#5b6276", s = 24) => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 24 24"><path fill="${fill}"${k === "act" ? ' fill-rule="evenodd"' : ""} d="${P[k]}"/></svg>`;
  const BLUE = "#2a4bc8";

  // ------------------------------------------------------------ catégories (comme Categories.kt)
  const OTHER = "Autre";
  const DEFAULTS = ["Fruits et légumes", "Boulangerie", "Boucherie", "Poissonnerie", "Crèmerie", "Épicerie salée", "Épicerie sucrée", "Surgelés", "Boissons", "Hygiène", "Entretien", "Animaux", OTHER];
  const DICO = {
    "Fruits et légumes": ["fruit", "legume", "pomme", "poire", "banane", "orange", "clementine", "mandarine", "citron", "pamplemousse", "kiwi", "raisin", "fraise", "framboise", "myrtille", "cerise", "abricot", "peche", "nectarine", "prune", "melon", "pasteque", "ananas", "mangue", "avocat", "tomate", "salade", "laitue", "mache", "roquette", "epinard", "carotte", "courgette", "aubergine", "poivron", "concombre", "radis", "oignon", "echalote", "ail", "poireau", "celeri", "chou", "brocoli", "haricot vert", "petit pois", "pomme de terre", "patate", "navet", "betterave", "potiron", "courge", "champignon", "persil", "basilic", "coriandre", "ciboulette", "menthe", "gingembre", "artichaut", "asperge", "endive", "fenouil"],
    "Boulangerie": ["pain", "baguette", "croissant", "brioche", "viennoiserie", "pain au chocolat", "chocolatine", "biscotte", "pain de mie", "tarte", "gateau", "galette des rois"],
    "Boucherie": ["viande", "boeuf", "veau", "porc", "agneau", "poulet", "dinde", "canard", "lapin", "steak", "entrecote", "rumsteck", "bavette", "faux-filet", "cote de boeuf", "roti", "escalope", "cuisse", "filet mignon", "saucisse", "merguez", "chipolata", "hache", "boulette", "blanquette", "pot-au-feu", "magret", "volaille"],
    "Poissonnerie": ["poisson", "saumon", "cabillaud", "colin", "merlu", "thon frais", "truite", "sole", "dorade", "bar", "crevette", "moule", "huitre", "coquille", "calamar", "surimi", "crabe", "langoustine"],
    "Crèmerie": ["lait", "beurre", "creme", "yaourt", "yogourt", "fromage", "camembert", "comte", "emmental", "gruyere", "brie", "chevre", "mozzarella", "parmesan", "raclette", "roquefort", "feta", "ricotta", "mascarpone", "oeuf", "skyr", "fromage blanc", "petit suisse", "dessert lacte", "jambon", "lardon", "saucisson", "pate", "rillette", "chorizo"],
    "Épicerie salée": ["pates", "spaghetti", "tagliatelle", "penne", "macaroni", "riz", "semoule", "quinoa", "lentille", "pois chiche", "farine", "huile", "vinaigre", "sel", "poivre", "moutarde", "mayonnaise", "ketchup", "sauce", "bouillon", "conserve", "thon", "sardine", "mais", "olive", "cornichon", "chips", "biscuit aperitif", "soupe", "epice", "herbes"],
    "Épicerie sucrée": ["sucre", "cafe", "the", "infusion", "chocolat", "nutella", "pate a tartiner", "confiture", "miel", "cereale", "biscuit", "gateau sec", "compote", "bonbon", "levure", "cacao", "madeleine", "sirop d'erable"],
    "Surgelés": ["surgele", "glace", "sorbet", "frites", "pizza surgelee", "legumes surgeles", "poisson pane", "esquimau"],
    "Boissons": ["eau", "jus", "jus d'orange", "jus de pomme", "jus de raisin", "jus de fruits", "eau gazeuse", "soda", "coca", "limonade", "sirop", "biere", "vin", "champagne", "cidre", "whisky", "rhum", "vodka", "pastis", "boisson"],
    "Hygiène": ["shampoing", "apres-shampoing", "gel douche", "savon", "dentifrice", "brosse a dents", "deodorant", "rasoir", "coton", "mouchoir", "papier toilette", "serviette hygienique", "tampon", "creme hydratante", "maquillage", "couche"],
    "Entretien": ["lessive", "adoucissant", "liquide vaisselle", "pastille lave-vaisselle", "eponge", "javel", "nettoyant", "essuie-tout", "sac poubelle", "papier alu", "film alimentaire", "desodorisant", "ampoule", "pile"],
    "Animaux": ["croquette", "patee", "litiere", "chat", "chien", "friandise pour"],
  };
  const reEsc = s => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const normalize = s => String(s).toLowerCase().trim().replace(/œ/g, "oe").replace(/æ/g, "ae").normalize("NFD").replace(/[̀-ͯ]/g, "");
  function guess(name) {
    const n = " " + normalize(name).replace(/[^a-z0-9' -]/g, " ") + " ";
    let best = null, len = 0;
    for (const [cat, words] of Object.entries(DICO)) for (const w of words)
      if (w.length > len && new RegExp("[ '-]" + reEsc(w) + "(s|x)?[ '-]").test(n)) { best = cat; len = w.length; }
    return best;
  }
  const cats = () => S().cats && S().cats.length ? S().cats : DEFAULTS;
  function categoryOf(x) {
    const c = S().prod[normalize(x.name)] || x.ray || guess(x.name) || OTHER;
    return cats().includes(c) ? c : OTHER;
  }
  const catIndex = c => { const l = cats(); const i = l.indexOf(c); return i >= 0 ? i : (l.indexOf(OTHER) >= 0 ? l.indexOf(OTHER) : l.length); };
  // ajoute une catégorie (avant « Autre ») ; renvoie son nom tel qu'enregistré (« bio » → « Bio » s'il existe)
  function addCategory(cat) {
    const c = String(cat || "").trim(); if (!c) return null;
    const found = cats().find(x => x.toLowerCase() === c.toLowerCase()); if (found) return found;
    const l = cats().slice(); const i = l.indexOf(OTHER); l.splice(i < 0 ? l.length : i, 0, c); S().cats = l; LU.save();
    return c;
  }
  function setCategory(name, cat) {
    const c = addCategory(cat); if (!c) return;
    S().prod[normalize(name)] = c; LU.save();
  }
  const ownCat = c => !DEFAULTS.includes(c);
  // catégories vidées par un déplacement : gardées affichées (vides) dans cette liste
  const keptCats = id => (S().kept && S().kept[id]) || [];
  function keepIfEmptied(st, cat, exceptId) {
    if (st.items.some(i => i.id !== exceptId && i.status === "todo" && categoryOf(i) === cat)) return;
    S().kept = S().kept || {}; const k = keptCats(st.id); if (!k.includes(cat)) S().kept[st.id] = k.concat(cat);
  }
  function dropEmptyCategory(st, c) {
    if (S().kept && S().kept[st.id]) S().kept[st.id] = S().kept[st.id].filter(x => x !== c);
    if (ownCat(c)) removeCategory(c); else LU.save();
  }
  function removeCategory(c) {
    if (!ownCat(c)) return;
    S().cats = cats().filter(x => x !== c);
    for (const k of Object.keys(S().prod)) if (S().prod[k] === c) delete S().prod[k];
    S().closed = S().closed.filter(k => k.slice(k.indexOf("|") + 1) !== c);
    LU.save();
  }
  function newCategory() { const n = prompt("Nouvelle catégorie"); return n && n.trim() ? addCategory(cap(n.trim())) : null; }
  function mine(listId, items) {
    const ord = S().order[listId]; if (!ord) return items;
    const pos = new Map(ord.map((id, i) => [id, i]));
    return items.map((x, i) => [x, i]).sort((a, b) => (pos.has(a[0].id) ? pos.get(a[0].id) : pos.size + a[1]) - (pos.has(b[0].id) ? pos.get(b[0].id) : pos.size + b[1])).map(p => p[0]);
  }

  // ------------------------------------------------------------ formats
  function num(x) { if (x === Math.floor(x)) return String(x); return String(Math.round(x * 1000) / 1000).replace(".", ","); }
  function formatQty(q, u) { return u === "kg" ? num(q) + " kg" : u === "l" ? num(q) + " L" : num(q) + (q > 1 ? " pièces" : " pièce"); }
  const firstLine = s => String(s || "").split("\n")[0];
  const detail = x => formatQty(x.qty, x.unit) + (x.brand && x.brand.trim() ? " · " + firstLine(x.brand) : "");
  const cap = s => s ? s.charAt(0).toUpperCase() + s.slice(1) : s;
  const DAY = 86400000;
  const todayUtc = () => { const d = new Date(); return Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()); };
  const fmtUtc = (t, o) => new Intl.DateTimeFormat("fr-FR", Object.assign({ timeZone: "UTC" }, o)).format(new Date(t));
  const capF = s => s.charAt(0).toUpperCase() + s.slice(1);
  function mondayOf(t) { const d = new Date(t); const wd = (d.getUTCDay() + 6) % 7; return t - wd * DAY; }
  function dueBucket(due, today, lateMatters) {
    if (!due || due <= 0) return [-Infinity + 0, "Sans date", 2];
    const d = Math.floor((due - today) / DAY);
    if (d < 0) return lateMatters ? [-Infinity, "En retard", 0] : [-Infinity, "Date passée", 1];
    if (d === 0) return [due, "Aujourd’hui"];
    if (d === 1) return [due, "Demain"];
    if (d < 7) return [due, capF(fmtUtc(due, { weekday: "long", day: "numeric", month: "long" }))];
    // ensuite, groupes comptés à partir d'aujourd'hui : « Dans 1 semaine », « Dans 2 mois », « Dans 1 an »…
    if (d < 35) { const n = Math.floor(d / 7); return [today + n * 7 * DAY, `Dans ${n} semaine${n > 1 ? "s" : ""}`]; }
    const tu = new Date(today), after = (y, m) => Date.UTC(tu.getUTCFullYear() + y, tu.getUTCMonth() + m, tu.getUTCDate());
    if (d < 365) { let n = 1; while (n < 11 && after(0, n + 1) <= due) n++; return [Math.max(after(0, n), today + 35 * DAY), `Dans ${n} mois`]; }
    let n = 1; while (after(n + 1, 0) <= due) n++;
    return [Math.max(after(n, 0), today + 365 * DAY), `Dans ${n} an${n > 1 ? "s" : ""}`];
  }
  const shortDue = t => fmtUtc(t, { weekday: "short", day: "numeric", month: "short" });
  // date de demande d'une action : celle choisie, sinon le jour de l'ajout (minuit UTC)
  const isoDay = t => { if (!t) return ""; const d = new Date(t); return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}-${String(d.getUTCDate()).padStart(2, "0")}`; };
  const askedDay = x => { if (x.asked > 0) return x.asked; if (x.asked < 0 || !x.addedAt) return 0; /* -1 : date de demande effacée */ const d = new Date(x.addedAt); return Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()); };
  // liste partagée avec une autre personne (le PC et le connecteur sont « moi »)
  const isShared = st => st.members.some(m => m.active && m.dev !== S().ident.dev);
  const COLORS = ["#2A4BC8", "#E8730C", "#1F9A4A", "#7A3EB1", "#B42318", "#0E7C86"];
  const memberColor = (st, dev) => COLORS[Math.max(0, st.members.findIndex(m => m.dev === dev)) % COLORS.length];
  const memberName = (st, dev) => (st.members.find(m => m.dev === dev) || {}).name || "?";
  const assigneeOf = (st, x) => x.to || st.creator;
  // responsable : participant (To do list) ou nom libre (Action liste ; vide = créateur)
  const respName = (st, x) => st.isAction ? ((x.to || "").trim() || memberName(st, st.creator)) : memberName(st, assigneeOf(st, x));
  const hashStr = s => { let h = 0; for (const c of s) h = (h * 31 + c.charCodeAt(0)) | 0; return h & 0x7fffffff; };
  const nameColor = (st, n) => { const m = st.members.find(m => m.active && m.name.toLowerCase() === n.toLowerCase()); return m ? memberColor(st, m.dev) : COLORS[hashStr(n.toLowerCase()) % COLORS.length]; };
  const respColor = (st, x) => st.isAction ? nameColor(st, respName(st, x)) : memberColor(st, assigneeOf(st, x));
  const KINDS = [["shop", "cartic", "Shopping"], ["todo", "shop", "To do"], ["action", "act", "Action"]];
  const firstKind = () => S().first || (S().todoFirst ? "todo" : "shop");
  const MOIS = ["janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre"];
  const longDue = t => { const s = fmtUtc(t, new Date(t).getUTCFullYear() === new Date().getFullYear() ? { weekday: "long", day: "numeric", month: "long" } : { weekday: "long", day: "numeric", month: "long", year: "numeric" }); return capF(s); };
  const PRIO = { 3: ["Haute", "#D92D20"], 2: ["Normale", "#E8730C"], 1: ["Basse", "#1F9A4A"] };
  const prio = p => PRIO[Math.min(3, Math.max(1, p || 2))];

  // ------------------------------------------------------------ état de l'écran
  const UIK = "listup-pc-ui";
  let ui = {}; try { ui = JSON.parse(localStorage.getItem(UIK) || "{}"); } catch {}
  ui.tab = ui.tab || "shop"; ui.sort = ui.sort || {};
  const saveUi = () => { try { localStorage.setItem(UIK, JSON.stringify({ cur: ui.cur, tab: ui.tab, sort: ui.sort })); } catch {} };
  let dragging = null, renderPending = false;

  function toast(t) { toastEl.textContent = t; toastEl.hidden = false; clearTimeout(toast.t); toast.t = setTimeout(() => toastEl.hidden = true, 3000); }

  const lists = () => Object.values(S().lists).map(L => LU.state(L)).filter(st => !st.members.some(m => m.dev === S().ident.dev && !m.active));
  const displayName = st => st.name === "Liste" ? (S().names[st.id] || st.name) : st.name;
  const curList = () => { const L = S().lists[ui.cur]; return L ? LU.state(L) : null; };

  function highlighted() {
    const arr = LU.arrivals, now = Date.now();
    const vals = Object.values(arr).filter(v => v > 0); if (!vals.length) return new Set();
    const last = Math.max(...vals); if (now - last > 5 * 60000) return new Set();
    return new Set(Object.keys(arr).filter(k => arr[k] > 0 && last - arr[k] < 15000));
  }

  // ------------------------------------------------------------ rendu
  function render() {
    if (dragging) { renderPending = true; return; }
    if (!S() || !S().ident) return renderLink();
    if (modal.querySelector(".dlg.chat")) refreshChat();
    const ls = lists();
    if (!ls.some(l => l.id === ui.cur)) ui.cur = ls[0] ? ls[0].id : null;
    const st = curList();
    const y = window.scrollY;
    app.innerHTML = `<div class="shell">${sidebar(ls, st)}<main>${st ? mainView(st) : `<div class="empty">Aucune liste. Créez-en une avec « + Nouvelle liste », ou attendez celles du téléphone.</div>`}</main></div>`;
    window.scrollTo(0, y);
    if (st && ui.tab === "docs") loadThumbs(st);
  }
  function renderLink() {
    let qr = "";
    try { const q = qrcode(0, "M"); q.addData(LU.qrText()); q.make(); qr = q.createSvgTag({ cellSize: 6, margin: 2, scalable: true }); } catch (e) { qr = "QR code indisponible"; }
    app.innerHTML = `<div class="link"><div class="card">
      <div class="brand"><img src="logo.png" alt="Logo ListUp">ListUp</div>
      <h1>Relier ce PC à votre téléphone</h1>
      <div class="qr" role="img" aria-label="QR code à scanner avec le téléphone">${qr}</div>
      <div class="how">Sur le téléphone : Listes › <span class="ic">${ic("pc", BLUE, 20)}</span></div>
      <div class="wait">En attente du téléphone…</div>
    </div></div>`;
  }

  function sidebar(ls, st) {
    const unreadAll = ls.reduce((a, l) => a + LU.unread(l).length, 0);
    const fk = firstKind(), order = [fk, ...KINDS.map(k => k[0]).filter(k => k !== fk)];
    let html = `<aside>
      <div class="head"><img src="logo.png" alt="Logo ListUp"><div><b>ListUp</b><small>${LU.VERSION}</small></div>
        <button class="icon-btn" style="margin-left:auto" data-act="allmsg" aria-label="Messages de toutes les listes">${ic("msg", BLUE)}${unreadAll ? `<span class="badge">${unreadAll}</span>` : ""}</button></div>
      <button class="btn-grad" data-act="newlist">+ Nouvelle liste</button>
      <div style="display:flex;gap:8px"><div class="seg">
        ${KINDS.map(([k, i, l]) => `<button class="${fk === k ? "on" : ""}" data-act="order" data-v="${k}" title="${l} en premier" aria-label="${l} en premier">${ic(i, fk === k ? "#fff" : BLUE, 20)}</button>`).join("")}</div></div>`;
    for (const kind of order) {
      const of = ls.filter(l => l.kindKey === kind);
      if (!of.length) continue;
      const K = KINDS.find(k => k[0] === kind);
      html += `<div class="sec">${ic(K[1], BLUE, 18)}${K[2].toUpperCase()}</div>`;
      for (const l of of) {
        const n = LU.unread(l).length;
        html += `<div class="lrow ${st && l.id === st.id ? "on" : ""}" data-act="open" data-id="${l.id}"><span class="nm">${esc(displayName(l))}</span>${n ? `<span class="dot" title="${n} message(s) non lu(s)"></span>` : ""}
          <button class="more" data-act="listmenu" data-id="${l.id}" aria-label="Gérer ${esc(displayName(l))}">${ic("more", "#5d6680", 20)}</button></div>`;
      }
    }
    html += `<div class="foot"><span>PC relié au téléphone de ${esc(S().ident.name)}</span><button data-act="unlink">Délier ce PC</button></div></aside>`;
    return html;
  }

  const TABS = [["share", "Partager"], ["shop", null], ["cart", null], ["later", "Reportés"], ["docs", "Joindre des documents"]];
  const tabLabel = (k, todo) => k === "shop" ? (todo ? "À faire" : "Courses") : k === "cart" ? (todo ? "Faits" : "Pris") : TABS.find(t => t[0] === k)[1];

  function mainView(st) {
    const todo = st.isTodo;
    // To do / Action liste : pas d'onglet Reportés (reporter = changer date et priorité), les anciens reportés restent à faire
    if (todo && ui.tab === "later") ui.tab = "shop";
    const counts = { shop: st.items.filter(x => x.status === "todo" || (todo && x.status === "later")).length, later: st.items.filter(x => x.status === "later").length, cart: st.items.filter(x => x.status === "cart").length };
    let html = `<header class="top"><div class="t"><b>${esc(displayName(st))}</b><small>${tabLabel(ui.tab, todo)}</small></div>
      ${isShared(st) ? `<button class="icon-btn" data-act="chat" aria-label="Messages de la liste">${ic("msg", BLUE)}${LU.unread(st).length ? `<span class="badge">${LU.unread(st).length}</span>` : ""}</button>` : ""}
      <nav class="tabs">${TABS.filter(([k]) => !(todo && k === "later")).map(([k]) => `<button class="${ui.tab === k ? "on" : ""}" data-act="tab" data-v="${k}" title="${tabLabel(k, todo)}" aria-label="${tabLabel(k, todo)}">${ic(k, ui.tab === k ? BLUE : "#5b6276")}${counts[k] ? `<span class="n">${counts[k]}</span>` : ""}</button>`).join("")}</nav></header>`;
    if (ui.tab === "share") return html + shareView(st);
    if (ui.tab === "docs") return html + docsView(st);
    const status = ui.tab === "shop" ? "todo" : ui.tab;
    return html + (todo ? todoView(st, status) : shopView(st, status));
  }

  function buttons(x, st, status) {
    const unread = LU.unread(st).filter(u => u[1] === x.id).length;
    const msg = !isShared(st) ? "" : `<button class="rb msg" data-act="chatitem" data-id="${x.id}" aria-label="Messages sur ${esc(x.name)}">${ic("msg", BLUE, 20)}${unread ? `<span class="badge">${unread}</span>` : ""}</button>`;
    if (status === "todo") return msg +
      `<button class="rb later" data-act="${st.isTodo ? "postpone" : "status"}" data-id="${x.id}" data-v="later" aria-label="Reporter ${esc(x.name)}">${ic("later", "#c46a12", 20)}</button>` +
      `<button class="rb ok" data-act="status" data-id="${x.id}" data-v="cart" aria-label="${st.isTodo ? "Fait" : "Pris"} : ${esc(x.name)}">${ic("ok", "#fff", 20)}</button>`;
    return msg + `<button class="rb back" data-act="status" data-id="${x.id}" data-v="todo" aria-label="Remettre ${esc(x.name)}">${ic("back", BLUE, 20)}</button>`;
  }
  function row(x, st, status, hl, extra) {
    return `<div class="row ${hl.has(x.id) ? "hl" : ""}" draggable="true" data-item="${x.id}">
      <div class="handle" title="Glisser pour déplacer">${hl.has(x.id) ? `<span class="dot"></span>` : ""}${ic("drag", "#9aa3b5", 22)}</div>
      <div class="txt" data-act="edit" data-id="${x.id}"><b>${esc(x.name)}</b>${extra}</div>${buttons(x, st, status)}</div>`;
  }

  function countBar(n, label, keys, extra) {
    const closed = new Set(S().closed);
    const allClosed = keys.length && keys.every(k => closed.has(k));
    return `<div class="bar"><span class="count">${label}</span>
      ${keys.length ? `<button class="btn-line" data-act="foldall" data-v="${allClosed ? 0 : 1}" data-keys="${esc(JSON.stringify(keys))}">${allClosed ? "Tout déplier" : "Tout replier"}</button>` : ""}
      ${extra || ""}</div>`;
  }

  function shopView(st, status) {
    const rows = st.items.filter(x => x.status === status);
    const hl = highlighted();
    const byCat = new Map();
    for (const x of mine(st.id, rows)) { const c = categoryOf(x); if (!byCat.has(c)) byCat.set(c, []); byCat.get(c).push(x); }
    // dans « À prendre », une catégorie créée reste visible même vide (on peut y glisser des produits, ou la supprimer)
    const cs = status === "todo" ? cats().filter(c => byCat.has(c) || ownCat(c) || keptCats(st.id).includes(c)) : [...byCat.keys()].sort((a, b) => catIndex(a) - catIndex(b));
    const keys = cs.map(c => ui.tab + "|" + c);
    const label = `<b>${rows.length}</b> produit${rows.length > 1 ? "s" : ""} dans <b>${byCat.size}</b> catégorie${byCat.size > 1 ? "s" : ""}`;
    let html = countBar(rows.length, label, keys, status === "todo" ? `<button class="btn-line" data-act="newcat">+ Nouvelle catégorie</button><button class="btn-grad right" data-act="add">+ Ajouter un produit</button>` : "");
    if (!cs.length) return html + `<div class="empty">${status === "todo" ? "Rien à prendre." : status === "later" ? "Rien de reporté." : "Rien dans le caddie."}</div>`;
    const closed = new Set(S().closed);
    html += `<div class="grid">`;
    for (const c of cs) {
      const xs = byCat.get(c) || [], k = ui.tab + "|" + c, shut = closed.has(k);
      const hasNew = xs.some(x => hl.has(x.id));
      html += `<section class="cat" data-cat="${esc(c)}"><div class="ch ${shut && hasNew ? "hl" : ""}" draggable="true" data-act="fold" data-v="${esc(k)}" data-catdrag="${esc(c)}">${ic(shut ? "right" : "down", BLUE, 18)}${esc(c.toUpperCase())} · ${xs.length}${xs.length ? "" : `<button class="icon-del" style="margin-left:auto" data-act="delcat" data-v="${esc(c)}" aria-label="Supprimer la catégorie ${esc(c)}" title="Supprimer la catégorie">${ic("del", "#8a9286", 20)}</button>`}</div>`;
      if (!shut) html += xs.map(x => row(x, st, status, hl, `<span>${esc(detail(x))}</span>`)).join("");
      html += `</section>`;
    }
    return html + `</div>`;
  }

  function todoView(st, status) {
    const rows = st.items.filter(x => x.status === status || (status === "todo" && x.status === "later"));
    const hl = highlighted();
    const so = ui.sort[status] || { k: "person", asc: true };
    const today = todayUtc();
    const m = mine(st.id, rows);
    let groups;
    if (so.k === "date") {
      const map = new Map();
      for (const x of m.slice().sort((a, b) => (a.due > 0 ? a.due : Infinity) - (b.due > 0 ? b.due : Infinity))) {
        const [o, t, sub] = dueBucket(x.due, today, status !== "cart");
        if (!map.has(t)) map.set(t, { o: o === -Infinity ? -1e18 + (sub || 0) : o, xs: [] });
        map.get(t).xs.push(x);
      }
      groups = [...map.entries()].sort((a, b) => a[1].o - b[1].o).map(([t, g]) => [t, g.xs]);
    } else if (so.k === "req") {
      const map = new Map();
      for (const x of m) { const d = (x.req || "").trim().toLowerCase(); if (!map.has(d)) map.set(d, []); map.get(d).push(x); }
      groups = [...map.entries()].sort((a, b) => (a[0] === "") - (b[0] === "") || (a[0] < b[0] ? -1 : 1)).map(([k, xs]) => [k ? xs[0].req.trim() : "Sans demandeur", xs]);
    } else if (so.k === "asked") {
      const map = new Map();
      for (const x of m.slice().sort((a, b) => askedDay(a) - askedDay(b))) { const t = askedDay(x); if (!map.has(t)) map.set(t, []); map.get(t).push(x); }
      groups = [...map.entries()].sort((a, b) => a[0] - b[0]).map(([t, xs]) => [t ? "Demandé le " + fmtUtc(t, { weekday: "long", day: "numeric", month: "long", year: "numeric" }) : "Sans date de demande", xs]);
    } else if (so.k === "prio") {
      groups = [3, 2, 1].map(p => [prio(p)[0], m.filter(x => Math.min(3, Math.max(1, x.prio || 2)) === p)]).filter(g => g[1].length);
    } else {
      const map = new Map();
      for (const x of m) { const d = respName(st, x).toLowerCase(); if (!map.has(d)) map.set(d, []); map.get(d).push(x); }
      groups = [...map.values()].map(xs => [respName(st, xs[0]), xs]).sort((a, b) => a[0].toLowerCase() < b[0].toLowerCase() ? -1 : 1);
    }
    if (!so.asc) {
      if (so.k === "date") { const head = ["En retard", "Date passée", "Sans date"]; groups = groups.filter(g => head.includes(g[0])).concat(groups.filter(g => !head.includes(g[0])).reverse().map(([t, xs]) => [t, xs.slice().reverse()])); }
      else if (so.k === "asked") groups = groups.filter(g => g[0] === "Sans date de demande").concat(groups.filter(g => g[0] !== "Sans date de demande").reverse());
      else groups = groups.reverse();
    }
    const n = rows.length;
    const label = `<b>${n}</b> ${status === "todo" ? "à faire" : status === "later" ? (n > 1 ? "reportés" : "reporté") : (n > 1 ? "faits" : "fait")}`;
    const sorts = `<div class="sorts">${[["req", "Demandeur"], ...(st.isAction ? [["asked", "Demande"]] : []), ["person", "Responsable"], ["date", "Échéance"], ["prio", "Priorité"]].map(([k, l]) => `<button class="${so.k === k ? "on" : ""}" data-act="sort" data-v="${k}">${l}${so.k === k ? (so.asc ? " ↓" : " ↑") : ""}</button>`).join("")}</div>`;
    let html = countBar(n, label, [], sorts + (status === "todo" ? `<button class="btn-grad right" data-act="add">+ Ajouter une tâche</button>` : ""));
    if (!n) return html + `<div class="empty">${status === "todo" ? "Rien à faire." : status === "later" ? "Rien de reporté." : "Rien de fait pour l’instant."}</div>`;
    html += `<div class="grid">`;
    for (const [t, xs] of groups) {
      html += `<section class="cat"><div class="ch">${esc(t.toUpperCase())} · ${xs.length}</div>`;
      html += xs.map(x => {
        const [pn, pc] = prio(x.prio);
        const extra = `${x.brand && x.brand.trim() ? `<span>${esc(firstLine(x.brand))}</span>` : ""}<div class="pills">${(x.req || "").trim() ? `<span class="pill" style="background:${nameColor(st, x.req.trim())}">${esc(x.req.trim())}</span><span aria-label="demande à" style="color:#8a93a8">→</span>` : ""}<span class="pill" style="background:${respColor(st, x)}">${esc(respName(st, x))}</span><span class="pill" style="background:${pc}">${pn}</span>${x.due ? `<small>${esc(shortDue(x.due))}</small>` : ""}</div>`;
        return row(x, st, status, hl, extra);
      }).join("");
      html += `</section>`;
    }
    return html + `</div>`;
  }

  function bubble(kind) { return kind === "me" ? `<span class="bub me">Celui-ci</span>` : kind === "net" ? `<span class="bub net">Internet</span>` : `<span class="bub off">Hors ligne</span>`; }
  function shareView(st) {
    const id = S().ident, active = st.members.filter(m => m.active);
    const peers = [...LU.peers.values()];
    let html = `<div class="share"><div class="sec" style="padding-left:0">PARTICIPANTS · ${active.length}</div>`;
    for (const m of active) {
      const self = m.dev === id.dev;
      const phone = LU.peers.get(m.dev);
      const pcs = peers.filter(p => p.of === m.dev && p.dev !== S().tid);
      html += `<div class="member"><div class="mh"><span class="av">${esc(m.name.charAt(0).toUpperCase())}</span><b>${esc(m.name)}${self ? ` <small style="color:#5d6680;font-weight:400">vous</small>` : ""}</b>
        ${self && active.length <= 1 ? "" : `<button class="btn-line" data-act="remove" data-id="${esc(m.dev)}" data-v="${esc(m.name)}">${self ? "Se désinscrire" : "Retirer"}</button>`}</div>
        <div class="dev"><span class="k">Téléphone</span>${bubble(phone ? "net" : "off")}${m.ver ? `<small>${esc(m.ver)}</small>` : ""}</div>
        ${self ? `<div class="dev"><span class="k">PC</span>${bubble("me")}<small>${LU.VERSION}</small></div>` : ""}
        ${pcs.map(p => `<div class="dev"><span class="k">PC</span>${bubble("net")}${p.ver ? `<small>${esc(p.ver)}</small>` : ""}</div>`).join("")}
      </div>`;
    }
    html += `<div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap"><button class="btn-grad" data-act="sharelist">Partager la liste</button><button class="btn-line" style="height:46px" data-act="invite">Copier le lien</button></div></div>`;
    return html;
  }

  const thumbs = new Map();
  const isImg = t => (t.mime || "").startsWith("image/");
  const ext = t => { const m = /\.([A-Za-z0-9]{1,5})$/.exec(t.file || ""); return m ? m[1].toUpperCase() : isImg(t) ? "IMG" : "DOC"; };
  function docsView(st) {
    let html = `<div class="drop" id="drop">Glissez des photos ou des documents ici, ou <button class="btn-line" data-act="pick">Joindre un fichier</button><input type="file" id="file" multiple hidden></div>`;
    if (!st.tickets.length) return html + `<div class="empty">Aucun document pour l’instant.</div>`;
    html += `<div class="docs">${st.tickets.slice().reverse().map(t => {
      const it = t.item ? st.items.find(x => x.id === t.item) : null;
      const th = thumbs.get(t.id);
      return `<div class="doc" data-act="opendoc" data-id="${t.id}"><div class="th" data-th="${t.id}">${th ? `<img src="${th}" alt="">` : esc(ext(t))}</div>
        <div class="cap">${esc(it ? it.name : t.file || "Document")}<small>${esc(t.who)} · ${new Date(t.at).toLocaleDateString("fr-FR")}</small></div></div>`;
    }).join("")}</div>`;
    return html;
  }
  async function loadThumbs(st) {
    for (const t of st.tickets) {
      if (!isImg(t) || thumbs.has(t.id)) continue;
      thumbs.set(t.id, "");
      const b = await LU.ticketFile(st.id, t);
      if (b) { thumbs.set(t.id, URL.createObjectURL(b)); const el = document.querySelector(`[data-th="${t.id}"]`); if (el) el.innerHTML = `<img src="${thumbs.get(t.id)}" alt="">`; }
      else thumbs.delete(t.id);
    }
  }

  // ------------------------------------------------------------ fenêtres
  function close() { modal.innerHTML = ""; }
  function dialog(html) { modal.innerHTML = `<div class="veil" data-veil="1"><div class="dlg" role="dialog" aria-modal="true">${html}</div></div>`; const f = modal.querySelector("input,textarea"); if (f) f.focus(); return modal.querySelector(".dlg"); }
  modal.addEventListener("mousedown", e => { if (e.target.dataset && e.target.dataset.veil) close(); });
  document.addEventListener("keydown", e => { if (e.key === "Escape") { close(); closeMenu(); } });
  const capInput = el => el.addEventListener("input", () => { if (el.value && el.value[0] !== el.value[0].toUpperCase()) { const p = el.selectionStart; el.value = cap(el.value); el.setSelectionRange(p, p); } });

  function newListDialog() {
    // type choisi avant, avec les boutons Shopping / To do / Action
    const kind = firstKind(), K = KINDS.find(k => k[0] === kind) || KINDS[0];
    const title = { shop: "Nouvelle Shopping list", todo: "Nouvelle To do list", action: "Nouvelle Action liste" }[kind] || "Nouvelle liste";
    const d = dialog(`<h2 style="display:flex;align-items:center;gap:8px">${ic(K[1], BLUE)}${title}</h2><label>Nom<input type="text" id="nm" maxlength="80"></label>
      <div class="acts"><button class="btn-line" data-x="cancel">Annuler</button><button class="btn-grad" data-x="ok">Créer</button></div>`);
    capInput(d.querySelector("#nm"));
    d.addEventListener("click", e => {
      const b = e.target.closest("button"); if (!b) return;
      if (b.dataset.x === "cancel") close();
      if (b.dataset.x === "ok") { const n = d.querySelector("#nm").value.trim(); if (!n) return; ui.cur = LU.createList(n, kind); ui.tab = "shop"; saveUi(); close(); render(); }
    });
    d.querySelector("#nm").addEventListener("keydown", e => { if (e.key === "Enter") d.querySelector('[data-x="ok"]').click(); });
  }

  // To do / Action liste : « reporter » = changer la date d'objectif et la priorité (l'élément reste à faire)
  function postponeDialog(st, x) {
    if (!x) return;
    let pr = Math.min(3, Math.max(1, x.prio || 2));
    const d = dialog(`<h2>Reporter</h2><b>${esc(x.name)}</b>
      <div><div style="font-size:13px;color:#5d6680;margin-bottom:4px">Date d’objectif</div><div class="dw"><input type="date" id="due" value="${isoDay(x.due)}" aria-label="Date d’objectif"><button class="clr" data-x="clr" aria-label="Effacer la date" title="Effacer la date">${ic("x", "#4a5370", 20)}</button></div></div>
      <div><div style="font-size:13px;color:#5d6680;margin-bottom:4px">Priorité</div><div class="chips" id="prio">${[3, 2, 1].map(p => `<button data-p="${p}" class="${p === pr ? "on" : ""}" style="${p === pr ? `background:${prio(p)[1]};border-color:${prio(p)[1]}` : ""}">${prio(p)[0]}</button>`).join("")}</div></div>
      <div class="acts"><span class="grow"></span><button class="btn-line" data-x="cancel">Annuler</button><button class="btn-grad" data-x="ok">Enregistrer</button></div>`);
    d.addEventListener("click", e => {
      const b = e.target.closest("button"); if (!b) return;
      if (b.dataset.p) { pr = +b.dataset.p; d.querySelectorAll("#prio button").forEach(y => { const on = y === b; y.classList.toggle("on", on); y.style.background = on ? prio(+y.dataset.p)[1] : ""; y.style.borderColor = on ? prio(+y.dataset.p)[1] : ""; }); }
      if (b.dataset.x === "clr") d.querySelector("#due").value = "";
      if (b.dataset.x === "cancel") close();
      if (b.dataset.x === "ok") {
        const v = d.querySelector("#due").value, m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(v);
        const due = m ? Date.UTC(+m[1], +m[2] - 1, +m[3]) : 0;
        if (pr !== x.prio || due !== (x.due || 0)) {
          const todo = { to: x.to || "", prio: pr, due };
          if (st.isAction) todo.req = x.req || "";
          LU.editItem(st.id, x.id, { name: x.name, brand: x.brand, qty: x.qty, unit: x.unit, todo });
        }
        if (x.status === "later") LU.setStatus(st.id, x.id, "todo");
        close(); render();
      }
    });
  }

  function itemDialog(st, x) {
    const todo = st.isTodo, isNew = !x;
    x = x || { name: "", qty: 1, unit: "piece", brand: "", to: st.isAction ? "" : S().ident.dev, prio: 2, due: 0, req: "" };
    // dates : 0 = aucune ; chacune s'efface par sa croix (2.5.6)
    const dates = { due: x.due || 0, asked: isNew ? todayUtc() : askedDay(x) };
    let calFor = null;
    const dateBlock = (f, label) => `<div><div style="font-size:13px;color:#5d6680;margin-bottom:4px">${label}</div><div class="dw"><button class="btn-line datebtn" data-x="date" data-f="${f}">${ic("cal", BLUE, 20)}<span id="${f}Txt"></span></button><button class="clr" data-x="clr" data-f="${f}" aria-label="Effacer la date" title="Effacer la date">${ic("x", "#4a5370", 20)}</button></div><div id="calbox-${f}"></div></div>`;
    const respNames = [...new Set([...st.items.flatMap(i => [st.isAction ? (i.to || "").trim() : "", (i.req || "").trim()]), ...st.members.filter(m => m.active).map(m => m.name)].filter(Boolean))];
    let unit = x.unit, pr = Math.min(3, Math.max(1, x.prio || 2));
    const curCat = isNew ? "" : categoryOf(x);
    const known = [...new Set(Object.values(S().lists).flatMap(L => LU.state(L).items.map(i => i.name)))].slice(0, 400);
    const members = st.members.filter(m => m.active);
    const assignee = x.to || st.creator || S().ident.dev;
    const d = dialog(`<div class="dh"><h2>${isNew ? (todo ? "Nouvelle tâche" : "Nouveau produit") : (todo ? "Tâche" : "Produit")}</h2>${isNew ? "" : `<button class="icon-del" data-x="del" aria-label="Supprimer" title="Supprimer">${ic("del", "#b42318", 24)}</button>`}</div>
      <label>${st.isAction ? "Action" : todo ? "À faire" : "Nom"}<input type="text" id="nm" list="known" value="${esc(x.name)}" maxlength="120"></label>
      <datalist id="known">${known.map(n => `<option value="${esc(n)}">`).join("")}</datalist>
      ${todo ? `
        <label>Demandeur<input type="text" id="req" list="resps" value="${esc(x.req || "")}" maxlength="80"></label>
        <datalist id="resps">${respNames.map(n => `<option value="${esc(n)}">`).join("")}</datalist>
        ${st.isAction ? `<label>Responsable<input type="text" id="to" list="resps" value="${esc(x.to || "")}" maxlength="80" placeholder="${esc(memberName(st, st.creator))}"></label>`
        : `<label>Responsable<select id="to">${members.map(m => `<option value="${esc(m.dev)}" ${m.dev === assignee ? "selected" : ""}>${esc(m.name)}</option>`).join("")}</select></label>`}
        <div><div style="font-size:13px;color:#5d6680;margin-bottom:4px">Priorité</div><div class="chips" id="prio">${[3, 2, 1].map(p => `<button data-p="${p}" class="${p === pr ? "on" : ""}" style="${p === pr ? `background:${prio(p)[1]};border-color:${prio(p)[1]}` : ""}">${prio(p)[0]}</button>`).join("")}</div></div>
        ${st.isAction ? dateBlock("asked", "Date de demande") : ""}${dateBlock("due", "Date d’objectif")}` : `
        <div style="display:flex;gap:12px;align-items:flex-end"><label style="width:120px">Quantité<input type="number" id="qty" min="0" step="any" value="${esc(num(x.qty).replace(",", "."))}"></label>
        <div class="chips" id="unit">${[["piece", "Pièces"], ["kg", "Kg"], ["l", "L"]].map(([u, l]) => `<button data-u="${u}" class="${u === unit ? "on" : ""}">${l}</button>`).join("")}</div></div>
        <label>Catégorie<select id="cat"><option value="">${isNew ? "Automatique" : ""}</option>${cats().map(c => `<option ${c === curCat ? "selected" : ""}>${esc(c)}</option>`).join("")}<option value="+new">+ Nouvelle catégorie…</option></select></label>`}
      <label>Description<textarea id="brand">${esc(x.brand)}</textarea></label>
      <div class="acts"><span class="grow"></span><button class="btn-line" data-x="cancel">Annuler</button><button class="btn-grad" data-x="ok">${isNew ? "Ajouter" : "Enregistrer"}</button></div>`);
    capInput(d.querySelector("#nm")); capInput(d.querySelector("#brand"));
    if (todo) capInput(d.querySelector("#req"));
    if (st.isAction) capInput(d.querySelector("#to"));
    // calendrier par mois (lundi en premier), ouvert sous le bouton de date
    let calMonth = 0;
    const showDue = () => {
      for (const f of ["due", "asked"]) {
        const t = d.querySelector(`#${f}Txt`); if (t) t.textContent = dates[f] ? longDue(dates[f]) : "Choisir une date";
        const c = d.querySelector(`.clr[data-f="${f}"]`); if (c) c.style.display = dates[f] ? "" : "none";
      }
    };
    const drawCal = () => {
      for (const f of ["due", "asked"]) { const b = d.querySelector(`#calbox-${f}`); if (b && f !== calFor) b.innerHTML = ""; }
      const box = calFor && d.querySelector(`#calbox-${calFor}`); if (!box) return;
      const due = dates[calFor];
      if (!calMonth) { box.innerHTML = ""; return; }
      const m0 = new Date(calMonth), y = m0.getUTCFullYear(), mo = m0.getUTCMonth();
      const n = new Date(Date.UTC(y, mo + 1, 0)).getUTCDate(), off = (m0.getUTCDay() + 6) % 7;
      const now = new Date(), today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
      let h = `<div class="cal"><div class="cal-h"><button data-c="prev" aria-label="Mois précédent">${ic("chevl", BLUE)}</button><b>${capF(MOIS[mo])} ${y}</b><button data-c="next" aria-label="Mois suivant">${ic("chevr", BLUE)}</button></div><div class="cal-g">`;
      h += ["L", "M", "M", "J", "V", "S", "D"].map(w => `<span class="wd">${w}</span>`).join("") + "<span></span>".repeat(off);
      for (let i = 1; i <= n; i++) { const t = Date.UTC(y, mo, i); h += `<button data-day="${t}" class="${t === due ? "sel" : ""} ${t === today ? "td" : ""} ${t < today ? "past" : ""}">${i}</button>`; }
      h += `</div><div class="cal-q"><button data-q="0">Aujourd’hui</button><button data-q="1">Demain</button><button data-q="-1">Aucune</button></div></div>`;
      box.innerHTML = h;
    };
    showDue();
    const sel = d.querySelector("#cat");
    if (sel) sel.addEventListener("change", () => {
      if (sel.value !== "+new") return;
      const c = newCategory();
      if (!c) { sel.value = curCat; return; }
      if (![...sel.options].some(o => o.value === c)) sel.add(new Option(c, c), sel.options[sel.options.length - 1]);
      sel.value = c;
    });
    d.addEventListener("click", e => {
      const b = e.target.closest("button"); if (!b) return;
      if (b.dataset.u) { unit = b.dataset.u; d.querySelectorAll("#unit button").forEach(y => y.classList.toggle("on", y === b)); }
      if (b.dataset.p) { pr = +b.dataset.p; d.querySelectorAll("#prio button").forEach(y => { const on = y === b; y.classList.toggle("on", on); y.style.background = on ? prio(+y.dataset.p)[1] : ""; y.style.borderColor = on ? prio(+y.dataset.p)[1] : ""; }); }
      if (b.dataset.x === "date") { const f = b.dataset.f; const t = dates[f] || Date.now(); const dt = new Date(t); calMonth = calMonth && calFor === f ? 0 : Date.UTC(dt.getUTCFullYear(), dt.getUTCMonth(), 1); calFor = f; drawCal(); }
      if (b.dataset.x === "clr") { dates[b.dataset.f] = 0; if (calFor === b.dataset.f) calMonth = 0; showDue(); drawCal(); }
      if (b.dataset.c) { const dt = new Date(calMonth); calMonth = Date.UTC(dt.getUTCFullYear(), dt.getUTCMonth() + (b.dataset.c === "next" ? 1 : -1), 1); drawCal(); }
      if (b.dataset.day) { dates[calFor] = +b.dataset.day; calMonth = 0; showDue(); drawCal(); }
      if (b.dataset.q) { const now = new Date(); dates[calFor] = b.dataset.q === "-1" ? 0 : Date.UTC(now.getFullYear(), now.getMonth(), now.getDate() + +b.dataset.q); calMonth = 0; showDue(); drawCal(); }
      if (b.dataset.x === "cancel") close();
      if (b.dataset.x === "del") { if (confirm(`Supprimer « ${x.name} » ?`)) { LU.deleteItem(st.id, x.id); close(); } }
      if (b.dataset.x === "ok") {
        const name = d.querySelector("#nm").value.trim(); if (!name) return;
        const f = { name, brand: d.querySelector("#brand").value.trim(), qty: 1, unit: "piece" };
        if (todo) {
          f.todo = { to: d.querySelector("#to").value.trim(), prio: pr, due: dates.due };
          f.todo.req = d.querySelector("#req").value.trim();
          if (st.isAction) { const t = dates.asked; if (isNew || t !== askedDay(x) || x.asked) f.todo.asked = t > 0 ? t : -1; }
          if (!isNew) { f.qty = x.qty; f.unit = x.unit; }
        } else {
          const q = parseFloat(String(d.querySelector("#qty").value).replace(",", "."));
          f.qty = q > 0 ? q : 1; f.unit = unit;
          const c = d.querySelector("#cat").value;
          if (c && c !== curCat) setCategory(name, c);
        }
        if (isNew) LU.addItem(st.id, f); else LU.editItem(st.id, x.id, f);
        close(); render();
      }
    });
  }

  let chatCtx = null;
  function chatDialog(listId, itemId) {
    chatCtx = { listId, itemId };
    dialog(`<div class="chat-body"></div>`).classList.add("chat");
    refreshChat(true);
  }
  function refreshChat(first) {
    const d = modal.querySelector(".dlg.chat"); if (!d || !chatCtx) return;
    const L = S().lists[chatCtx.listId]; if (!L) return close();
    const st = LU.state(L);
    const item = chatCtx.itemId ? st.items.find(x => x.id === chatCtx.itemId) : null;
    const qs = st.questions.filter(q => !chatCtx.itemId || q.item === chatCtx.itemId).slice().sort((a, b) => b.at - a.at);
    const unread = new Set(LU.unread(st).map(u => u[0]));
    const typing = d.querySelector("input:focus");
    if (typing && !first) return; // ne pas effacer une réponse en cours
    const when = t => new Date(t).toLocaleString("fr-FR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });
    d.innerHTML = `<h2>${item ? esc(item.name) : "Messages · " + esc(displayName(st))}</h2>
      <form id="ask" style="display:flex;gap:8px"><input type="text" id="q" placeholder="${item ? "Message sur ce produit" : "Message à tous"}" style="flex:1;border:1px solid #dfe4f0;border-radius:10px;padding:10px 12px"><button class="btn-grad">Envoyer</button></form>
      ${qs.length ? "" : `<div class="empty" style="padding:8px 0">Aucun message.</div>`}
      ${qs.map(q => {
        const it = q.item ? st.items.find(x => x.id === q.item) : null;
        return `<div class="q"><div class="who">${unread.has(q.id) ? `<span class="new">● </span>` : ""}${esc(q.who)} · ${when(q.at)}${it && !item ? " · " + esc(it.name) : ""}</div><div>${esc(q.text)}</div>
        ${q.answers.map(a => `<div class="ans"><div class="who">${esc(a.who)} · ${when(a.at)}</div>${esc(a.text)}</div>`).join("")}
        <form data-q="${q.id}"><input type="text" placeholder="Répondre"><button class="btn-line">Répondre</button></form></div>`;
      }).join("")}
      <div class="acts"><button class="btn-line" data-x="cancel">Fermer</button></div>`;
    LU.markSeen(st);
    capInput(d.querySelector("#q"));
    if (first) d.querySelector("#q").focus();
  }
  modal.addEventListener("submit", e => {
    e.preventDefault(); if (!chatCtx) return;
    const f = e.target, inp = f.querySelector("input"), t = inp.value.trim(); if (!t) return;
    if (f.id === "ask") LU.ask(chatCtx.listId, t, chatCtx.itemId); else LU.answer(chatCtx.listId, f.dataset.q, t);
    inp.value = ""; inp.blur(); setTimeout(() => refreshChat(true), 100);
  });
  modal.addEventListener("click", e => { const b = e.target.closest("[data-x='cancel']"); if (b && modal.querySelector(".chat")) { chatCtx = null; close(); } });

  // menus
  let menuEl = null;
  function closeMenu() { if (menuEl) { menuEl.remove(); menuEl = null; } }
  function menu(anchor, entries) {
    closeMenu();
    const r = anchor.getBoundingClientRect();
    menuEl = document.createElement("div"); menuEl.className = "menu";
    menuEl.innerHTML = entries.map((e, i) => `<button data-i="${i}" class="${e.red ? "red" : ""}" ${e.off ? "disabled" : ""}>${esc(e.label)}</button>`).join("");
    document.body.appendChild(menuEl);
    menuEl.style.left = Math.min(r.left, innerWidth - menuEl.offsetWidth - 8) + "px";
    menuEl.style.top = Math.min(r.bottom + 4, innerHeight - menuEl.offsetHeight - 8) + "px";
    menuEl.addEventListener("click", e => { const b = e.target.closest("button"); if (!b) return; const f = entries[+b.dataset.i].run; closeMenu(); f && f(); });
  }
  document.addEventListener("mousedown", e => { if (menuEl && !menuEl.contains(e.target)) closeMenu(); });

  // ------------------------------------------------------------ actions
  app.addEventListener("click", async e => {
    const el = e.target.closest("[data-act]"); if (!el) return;
    const act = el.dataset.act, id = el.dataset.id, v = el.dataset.v;
    const st = curList();
    switch (act) {
      case "open": if (e.target.closest(".more")) return; ui.cur = id; if (ui.tab === "share" || ui.tab === "docs") ui.tab = "shop"; saveUi(); render(); break;
      case "listmenu": {
        e.stopPropagation();
        const L = S().lists[id]; if (!L) return; const ls = LU.state(L);
        menu(el, [
          { label: "Renommer", run: () => { const n = prompt("Nouveau nom", displayName(ls)); if (n && n.trim()) LU.rename(id, cap(n.trim())); } },
          { label: "Supprimer", red: true, run: () => {
            const shared = ls.members.filter(m => m.active).length > 1;
            if (confirm(shared ? `Vous désinscrire de « ${displayName(ls)} » ? La liste reste pour les autres participants.` : `Supprimer « ${displayName(ls)} » ?`)) LU.deleteList(id);
          } },
        ]);
        break;
      }
      case "newlist": newListDialog(); break;
      case "order": S().first = v; S().todoFirst = v === "todo"; LU.save(); render(); break;
      case "allmsg": {
        const ls = lists().filter(l => l.questions.length).sort((a, b) => LU.unread(b).length - LU.unread(a).length);
        menu(el, ls.length ? ls.map(l => { const n = LU.unread(l).length; return { label: displayName(l) + (n ? `  ·  ${n} non lu${n > 1 ? "s" : ""}` : ""), run: () => { ui.cur = l.id; saveUi(); render(); chatDialog(l.id, null); } }; }) : [{ label: "Aucun message pour l’instant", off: true }]);
        break;
      }
      case "tab": ui.tab = v; saveUi(); render(); break;
      case "chat": chatDialog(st.id, null); break;
      case "chatitem": chatDialog(st.id, id); break;
      case "status": LU.setStatus(st.id, id, v); break;
      case "postpone": postponeDialog(st, st.items.find(x => x.id === id)); break;
      case "edit": itemDialog(st, st.items.find(x => x.id === id)); break;
      case "add": itemDialog(st, null); break;
      case "fold": { if (dragging) return; const c = new Set(S().closed); c.has(v) ? c.delete(v) : c.add(v); S().closed = [...c]; LU.save(); render(); break; }
      case "newcat": { if (newCategory()) render(); break; }
      case "delcat": { e.stopPropagation(); const st = curList(); if (st) dropEmptyCategory(st, v); else removeCategory(v); render(); break; }
      case "foldall": { const keys = JSON.parse(el.dataset.keys); const c = new Set(S().closed); keys.forEach(k => v === "1" ? c.add(k) : c.delete(k)); S().closed = [...c]; LU.save(); render(); break; }
      case "sort": { const status = ui.tab === "shop" ? "todo" : ui.tab; const so = ui.sort[status] || { k: "person", asc: true }; ui.sort[status] = so.k === v ? { k: v, asc: !so.asc } : { k: v, asc: true }; saveUi(); render(); break; }
      case "remove": {
        const self = id === S().ident.dev;
        if (confirm(self ? `Vous désinscrire de « ${displayName(st)} » ?` : `Retirer ${v} de la liste ?`)) LU.removeMember(st.id, id, v);
        break;
      }
      case "invite": {
        const t = LU.inviteText(st.id);
        try { await navigator.clipboard.writeText(t); toast("Lien copié : collez-le dans un mail ou un message."); } catch { prompt("Copiez l’invitation :", t); }
        break;
      }
      case "sharelist": {
        // menu de partage du système (mail, WhatsApp…) quand le navigateur l'a, sinon copie
        const t = LU.inviteText(st.id);
        if (navigator.share) { try { await navigator.share({ title: "ListUp", text: t }); } catch {} }
        else { try { await navigator.clipboard.writeText(t); toast("Lien copié : collez-le dans un mail ou un message."); } catch { prompt("Copiez le lien :", t); } }
        break;
      }
      case "pick": document.getElementById("file").click(); break;
      case "opendoc": {
        const t = st.tickets.find(x => x.id === id); if (!t) return;
        toast("Ouverture…");
        const b = await LU.ticketFile(st.id, t);
        if (!b) { toast("Fichier pas encore disponible : le téléphone qui l’a ajouté doit être en ligne."); return; }
        const u = URL.createObjectURL(b);
        if (isImg(t) || (t.mime || "") === "application/pdf") window.open(u, "_blank", "noopener");
        else { const a = document.createElement("a"); a.href = u; a.download = t.file || "document"; a.click(); }
        toastEl.hidden = true;
        break;
      }
      case "unlink": if (confirm("Délier ce PC ? Ses listes et réglages y seront effacés (pas sur le téléphone).")) { toast("Déliaison…"); LU.unlink(); } break;
    }
  });
  async function attach(files) {
    const st = curList(); if (!st) return;
    for (const f of files) {
      if (f.size > 10 * 1024 * 1024) { toast(`« ${f.name} » dépasse 10 Mo.`); continue; }
      await LU.addTicket(st.id, f);
    }
  }
  app.addEventListener("change", e => { if (e.target.id === "file") attach([...e.target.files]); });

  // glisser-déposer : produits (ordre personnel, changement de catégorie), catégories, fichiers
  app.addEventListener("dragstart", e => {
    const r = e.target.closest && e.target.closest("[data-item],[data-catdrag]"); if (!r) return;
    dragging = r.dataset.item ? { item: r.dataset.item } : { cat: r.dataset.catdrag };
    e.dataTransfer.effectAllowed = "move"; e.dataTransfer.setData("text/plain", "x");
  });
  app.addEventListener("dragend", () => { dragging = null; document.querySelectorAll(".drag-over").forEach(x => x.classList.remove("drag-over")); if (renderPending) { renderPending = false; render(); } });
  app.addEventListener("dragover", e => {
    const drop = e.target.closest && e.target.closest("#drop");
    if (drop && !dragging) { e.preventDefault(); drop.classList.add("over"); return; }
    if (!dragging) return;
    const t = e.target.closest(dragging.item ? "[data-item],.cat" : ".cat"); if (!t) return;
    e.preventDefault();
    document.querySelectorAll(".drag-over").forEach(x => x.classList.remove("drag-over"));
    (t.matches("[data-item]") ? t : t.querySelector(".ch")).classList.add("drag-over");
  });
  app.addEventListener("dragleave", e => { const d = e.target.closest && e.target.closest("#drop"); if (d) d.classList.remove("over"); });
  app.addEventListener("drop", e => {
    const drop = e.target.closest && e.target.closest("#drop");
    if (drop && !dragging) { e.preventDefault(); drop.classList.remove("over"); attach([...e.dataTransfer.files]); return; }
    if (!dragging) return;
    e.preventDefault();
    const st = curList(); const d = dragging; dragging = null;
    if (d.item && st) {
      const target = e.target.closest("[data-item]"), sec = e.target.closest(".cat");
      const all = mine(st.id, st.items).map(x => x.id).filter(x => x !== d.item);
      let at = target ? all.indexOf(target.dataset.item) : -1;
      if (target && target.dataset.item === d.item) { render(); return; }
      if (at < 0) at = all.length;
      all.splice(at, 0, d.item);
      S().order[st.id] = all;
      const x = st.items.find(i => i.id === d.item);
      if (!st.isTodo && x && sec && sec.dataset.cat && sec.dataset.cat !== categoryOf(x)) { const from = categoryOf(x); setCategory(x.name, sec.dataset.cat); if (x.status === "todo") keepIfEmptied(st, from, x.id); }
      LU.save();
    } else if (d.cat) {
      const sec = e.target.closest(".cat"); if (sec && sec.dataset.cat && sec.dataset.cat !== d.cat) {
        const l = cats().filter(c => c !== d.cat); l.splice(l.indexOf(sec.dataset.cat), 0, d.cat); S().cats = l; LU.save();
      }
    }
    render();
  });

  // ------------------------------------------------------------ démarrage
  LU.on(render);
  LU.onLinked = () => { toast("PC relié."); render(); };
  LU.onUnlinked = () => location.reload();
  setInterval(() => { if (!modal.innerHTML && !menuEl) render(); }, 60000); // surlignages qui s'éteignent
  render();
  LU.start();
})();
