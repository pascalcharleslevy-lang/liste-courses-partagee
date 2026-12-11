// Mise en forme des notes (2.7.9) : Markdown léger rangé tel quel dans le texte de la note.
// Même logique que shared/.../ui/NoteFormat.kt (téléphone) : garder les deux identiques.
// **gras**  *italique*  __souligné__  ~~barré~~  ==surligné==  [texte](adresse)
// En début de ligne : "# " titre, "- " puce, "1. " numéro, "- [ ] " / "- [x] " case à cocher.
(function (root) {
  "use strict";
  const INLINE = [ // ordre : lien d'abord (l'adresse ne doit pas être lue comme mise en forme), puis ** avant *
    ["b", "**"], ["u", "__"], ["s", "~~"], ["h", "=="], ["i", "*"],
  ];
  const MARK = {}; INLINE.forEach(([k, m]) => MARK[k] = m);
  const LINE = /^(# |- \[[ xX]\] |[-*] |\d{1,3}\. )/;

  /** Préfixe de ligne : {kind: "h"|"c"|"x"|"ul"|"ol", len} ou null. */
  function prefix(line) {
    const m = LINE.exec(line);
    if (!m) return null;
    const p = m[1];
    const kind = p === "# " ? "h" : p.startsWith("- [") ? (p[3] === " " ? "c" : "x") : /\d/.test(p[0]) ? "ol" : "ul";
    return { kind, len: p.length };
  }

  function lines(t) { // [{start, end}] (end = avant le \n)
    const r = []; let s = 0;
    for (;;) { const k = t.indexOf("\n", s); if (k < 0) { r.push({ start: s, end: t.length }); return r } r.push({ start: s, end: k }); s = k + 1 }
  }

  /**
   * Analyse : spans [{k, s, e}] (contenu mis en forme, k = b,i,u,s,h,a(lien)), marks [[s,e]] (signes à cacher),
   * lns [{start,end,kind,len}], links [{s,e,url,ms,me}] (ms..me = tout le lien, signes compris).
   */
  function parse(t) {
    const spans = [], marks = [], lns = [], links = [];
    for (const L of lines(t)) {
      const line = t.slice(L.start, L.end);
      const p = prefix(line);
      lns.push({ start: L.start, end: L.end, kind: p ? p.kind : null, len: p ? p.len : 0 });
      const off = L.start + (p ? p.len : 0);
      let m = line.slice(p ? p.len : 0); // texte masqué au fur et à mesure (signes déjà pris → \u0001)
      const re = /\[([^\]\n]+)\]\(([^)\s]+)\)/g; let x;
      while ((x = re.exec(m))) {
        const s = off + x.index, e = s + x[0].length, te = s + 1 + x[1].length;
        spans.push({ k: "a", s: s + 1, e: te }); marks.push([s, s + 1], [te, e]);
        links.push({ s: s + 1, e: te, url: x[2], ms: s, me: e });
        m = m.slice(0, x.index) + "\u0001" + x[1] + "\u0001".repeat(e - te) + m.slice(x.index + x[0].length);
      }
      for (const [k, mk] of INLINE) {
        const q = mk.replace(/[*~=]/g, c => "\\" + c);
        const re2 = k === "i"
          ? /(^|[^*\u0001])\*(?=[^\s*])([^*\n]*?[^\s*])\*(?!\*)/g
          : new RegExp(q + "(?=\\S)(.*?\\S)" + q, "g");
        while ((x = re2.exec(m))) {
          const lead = k === "i" ? x[1].length : 0;
          const s = off + x.index + lead, inner = x[k === "i" ? 2 : 1];
          const e = s + mk.length * 2 + inner.length;
          spans.push({ k, s: s + mk.length, e: e - mk.length }); marks.push([s, s + mk.length], [e - mk.length, e]);
          const st = x.index + lead;
          m = m.slice(0, st) + "\u0001".repeat(mk.length) + inner + "\u0001".repeat(mk.length) + m.slice(st + mk.length * 2 + inner.length);
          re2.lastIndex = st + mk.length * 2 + inner.length;
        }
      }
    }
    return { spans, marks, lns, links };
  }

  /** Texte sans les signes, pour les aperçus (puces et cases montrées). */
  function plain(t) {
    const { marks, lns } = parse(t);
    const hide = new Uint8Array(t.length);
    for (const [s, e] of marks) for (let i = s; i < e; i++) hide[i] = 1;
    let out = "";
    for (const L of lns) {
      if (out) out += "\n";
      let pre = "", from = L.start;
      if (L.kind) { pre = L.kind === "h" ? "" : L.kind === "ul" ? "• " : L.kind === "c" ? "☐ " : L.kind === "x" ? "☑ " : t.slice(L.start, L.start + L.len); from = L.start + L.len }
      out += pre;
      for (let i = from; i < L.end; i++) if (!hide[i]) out += t[i];
    }
    return out;
  }

  // ------------------------------------------------------------------ modifications (texte + sélection)
  // Chaque fonction rend {t, s, e}.
  const isWord = c => !!c && /[\p{L}\p{N}'’-]/u.test(c);

  function inside(p, sp, s, e) { return sp.s <= s && e <= sp.e }

  /** Gras, italique, souligné, barré, surligné : met ou retire. */
  function toggleInline(t, s, e, k) {
    const mk = MARK[k], n = mk.length;
    const P = parse(t);
    // déjà dans un passage de ce type : on retire ses signes
    const sp = P.spans.find(x => x.k === k && inside(P, x, s, e));
    if (sp) {
      const t2 = t.slice(0, sp.s - n) + t.slice(sp.s, sp.e) + t.slice(sp.e + n);
      const mp = o => o <= sp.s - n ? o : o <= sp.s ? sp.s - n : o <= sp.e ? o - n : o <= sp.e + n ? sp.e - n : o - 2 * n;
      return { t: t2, s: mp(s), e: mp(e) };
    }
    if (s === e) { // curseur seul : le mot autour, sinon deux signes vides et le curseur au milieu
      let a = s, b = s;
      while (a > 0 && isWord(t[a - 1])) a--;
      while (b < t.length && isWord(t[b])) b++;
      if (a === b) return { t: t.slice(0, s) + mk + mk + t.slice(s), s: s + n, e: s + n };
      const r = wrap(t, a, b, mk);
      return { t: r.t, s: s + n, e: s + n };
    }
    return wrap(t, s, e, mk);
  }

  /** Entoure chaque ligne de la sélection (sans les espaces du bord ni le préfixe de ligne). */
  function wrap(t, s, e, mk) {
    const n = mk.length; let out = "", last = 0, first = -1, end = -1;
    for (const L of parse(t).lns) {
      let a = Math.max(s, L.start + L.len), b = Math.min(e, L.end);
      while (a < b && /\s/.test(t[a])) a++;
      while (b > a && /\s/.test(t[b - 1])) b--;
      if (a >= b) continue;
      out += t.slice(last, a) + mk;
      if (first < 0) first = out.length;
      out += t.slice(a, b); end = out.length; out += mk; last = b;
    }
    if (first < 0) return { t, s, e };
    out += t.slice(last);
    return { t: out, s: first, e: end };
  }

  const PRE = { h: "# ", ul: "- ", c: "- [ ] ", ol: "1. " };

  /** Titre, puces, numéros, cases à cocher : sur toutes les lignes de la sélection. */
  function toggleLine(t, s, e, kind) {
    const P = parse(t);
    const sel = P.lns.filter(L => L.end >= s && L.start <= e);
    const touched = sel.length ? sel : [P.lns[P.lns.length - 1]];
    const same = k => k === kind || (kind === "c" && k === "x");
    const off = touched.every(L => same(L.kind));
    let out = "", last = 0, num = 1; const deltas = [];
    for (const L of touched) {
      const np = off ? "" : kind === "ol" ? (num++) + ". " : PRE[kind];
      out += t.slice(last, L.start) + np; last = L.start + L.len;
      deltas.push({ at: L.start, old: L.len, d: np.length - L.len, nl: np.length });
    }
    out += t.slice(last);
    const mp = o => { let r = o; for (const D of deltas) { if (o >= D.at + D.old) r += D.d; else if (o >= D.at) r = r - (o - D.at) + D.nl } return r };
    return { t: out, s: mp(s), e: mp(e) };
  }

  /** Effacer la mise en forme : signes des passages touchés et préfixes des lignes touchées. */
  function clear(t, s, e) {
    const P = parse(t);
    const kill = new Uint8Array(t.length + 1);
    const hit = x => x.s <= Math.max(e, s) && x.e >= s;
    P.spans.forEach((x, i) => { if (hit(x)) { const a = P.marks[i * 2], b = P.marks[i * 2 + 1]; for (const [u, v] of [a, b]) for (let j = u; j < v; j++) kill[j] = 1 } });
    for (const L of P.lns) if (L.kind && L.end >= s && L.start <= e) for (let j = L.start; j < L.start + L.len; j++) kill[j] = 1;
    let out = ""; const mp = o => { let r = o; for (let j = 0; j < o; j++) if (kill[j]) r--; return r };
    for (let j = 0; j < t.length; j++) if (!kill[j]) out += t[j];
    return { t: out, s: mp(s), e: mp(e) };
  }

  /** Lien autour de la sélection ou du curseur. */
  function linkAt(t, s, e) { return parse(t).links.find(l => l.ms <= s && e <= l.me) || null }
  function setLink(t, s, e, text, url) {
    const L = linkAt(t, s, e);
    if (L) { // modifier ou retirer (url vide)
      const label = text || t.slice(L.s, L.e);
      const rep = url ? "[" + label + "](" + url + ")" : label;
      const t2 = t.slice(0, L.ms) + rep + t.slice(L.me);
      return { t: t2, s: L.ms + rep.length, e: L.ms + rep.length };
    }
    if (!url) return { t, s, e };
    const label = (text || t.slice(s, e) || url).replace(/\n/g, " ");
    const rep = "[" + label + "](" + url + ")";
    return { t: t.slice(0, s) + rep + t.slice(e), s: s + rep.length, e: s + rep.length };
  }

  /** Entrée dans une liste : la ligne suivante reprend la puce / le numéro / une case vide ; sur une ligne vide, la liste s'arrête. */
  function enter(t, s, e) {
    const P = parse(t);
    const L = P.lns.find(x => x.start <= s && s <= x.end);
    const ins = (txt, c) => ({ t: t.slice(0, s) + txt + t.slice(e), s: s + c, e: s + c });
    if (!L || !L.kind || L.kind === "h" || s < L.start + L.len) return ins("\n", 1);
    if (L.end === L.start + L.len && s === L.end) // élément vide : fin de la liste
      return { t: t.slice(0, L.start) + t.slice(L.end), s: L.start, e: L.start };
    const np = L.kind === "ol" ? (parseInt(t.slice(L.start), 10) + 1) + ". " : L.kind === "ul" ? t.slice(L.start, L.start + 2) : L.kind === "h" ? "" : "- [ ] ";
    return ins("\n" + np, 1 + np.length);
  }

  /** Curseur posé sur une case (avant le texte) : la coche ou la décoche. Rend null sinon. */
  function tapCheck(t, s) {
    const L = parse(t).lns.find(x => x.start <= s && s <= x.end);
    if (!L || (L.kind !== "c" && L.kind !== "x") || s >= L.start + L.len) return null;
    const c = L.kind === "c" ? "x" : " ";
    return { t: t.slice(0, L.start + 3) + c + t.slice(L.start + 4), s: L.start + L.len, e: L.start + L.len };
  }

  /** État de la barre : types actifs au curseur / sur la sélection. */
  function active(t, s, e) {
    const P = parse(t), on = {};
    for (const x of P.spans) if (x.s <= s && e <= x.e) on[x.k === "h" ? "hl" : x.k] = true;
    const L = P.lns.find(x => x.start <= s && s <= x.end);
    if (L && L.kind) on[L.kind === "x" ? "c" : L.kind === "h" ? "title" : L.kind] = true;
    return on;
  }

  root.MD = { parse, plain, toggleInline, toggleLine, clear, linkAt, setLink, enter, tapCheck, active, prefix };
  if (typeof module !== "undefined") module.exports = root.MD;
})(typeof window !== "undefined" ? window : globalThis);
