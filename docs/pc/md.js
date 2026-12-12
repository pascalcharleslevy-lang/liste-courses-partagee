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
    const spans = [], marks = [], lns = [], links = [], empties = [];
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
      // paires vides (mise en forme en attente, 2.7.10) : cachées aussi
      for (const [, mk] of INLINE) {
        const pair = mk + mk;
        for (let i = m.indexOf(pair); i >= 0; i = m.indexOf(pair, i + pair.length)) {
          if (mk === "*" && (m[i - 1] === "*" || m[i + 2] === "*")) continue;
          empties.push([off + i, off + i + pair.length]);
          m = m.slice(0, i) + "\u0001".repeat(pair.length) + m.slice(i + pair.length);
        }
      }
    }
    return { spans, marks, lns, links, empties };
  }

  /** Texte sans les signes, pour les aperçus (puces et cases montrées). */
  function plain(t) {
    const { marks, lns, empties } = parse(t);
    const hide = new Uint8Array(t.length);
    for (const [s, e] of marks.concat(empties)) for (let i = s; i < e; i++) hide[i] = 1;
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
    if (sp && s === e) {
      if (s === sp.e) return { t, s: sp.e + n, e: sp.e + n }; // fin du passage : la suite n'est plus en gras
      if (s === sp.s) return { t, s: sp.s - n, e: sp.s - n };
      // milieu : coupé en deux (italique : un espace invisible sépare « *a* » de « *b* », sinon « ** » serait lu comme du gras)
      const cut = k === "i" ? "*\u200B*" : mk + mk;
      return { t: t.slice(0, s) + cut + t.slice(s), s: s + n, e: s + n };
    }
    if (sp) {
      const t2 = t.slice(0, sp.s - n) + t.slice(sp.s, sp.e) + t.slice(sp.e + n);
      const mp = o => o <= sp.s - n ? o : o <= sp.s ? sp.s - n : o <= sp.e ? o - n : o <= sp.e + n ? sp.e - n : o - 2 * n;
      return { t: t2, s: mp(s), e: mp(e) };
    }
    if (s === e) { // curseur seul (2.7.10, comme Word) : agit sur ce qui sera tapé ensuite
      if (t.slice(s - n, s) === mk && t.slice(s, s + n) === mk) // mise en forme en attente : annulée
        return { t: t.slice(0, s - n) + t.slice(s + n), s: s - n, e: s - n };
      return { t: t.slice(0, s) + mk + mk + t.slice(s), s: s + n, e: s + n };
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
    const r = toggleCheck(t, L.start);
    return { t: r.t, s: r.at + 6, e: r.at + 6 };
  }

  /** État de la barre : types actifs au curseur / sur la sélection. */
  function active(t, s, e) {
    const P = parse(t), on = {};
    for (const x of P.spans) if (x.s <= s && e <= x.e) on[x.k === "h" ? "hl" : x.k] = true;
    if (s === e) for (const [k, mk] of INLINE) if (pend(t, s, mk)) on[k === "h" ? "hl" : k] = true;
    const L = P.lns.find(x => x.start <= s && s <= x.end);
    if (L && L.kind) on[L.kind === "x" ? "c" : L.kind === "h" ? "title" : L.kind] = true;
    return on;
  }

  /** Paire vide « mk|mk » autour du curseur (mise en forme en attente). */
  function pend(t, s, mk) {
    const n = mk.length;
    if (t.slice(s - n, s) !== mk || t.slice(s, s + n) !== mk) return false;
    return mk !== "*" || (t[s - 2] !== "*" && t[s + 1] !== "*");
  }

  /** Retire les paires vides (« **** », « ** »…) qui ne sont pas autour du curseur [s]. */
  function tidy(t, s, e) {
    for (let again = true; again;) {
      again = false;
      const P = parse(t), marked = new Uint8Array(t.length + 1);
      for (const [a, b] of P.marks) for (let i = a; i < b; i++) marked[i] = 1;
      for (const [, mk] of INLINE) {
        const pair = mk + mk;
        for (let i = t.indexOf(pair); i >= 0; i = t.indexOf(pair, i + 1)) {
          if (mk === "*" && (t[i - 1] === "*" || t[i + 2] === "*")) continue;
          let used = false; for (let j = i; j < i + pair.length; j++) if (marked[j]) used = true;
          if (used || (s === e && s === i + mk.length)) continue;
          t = t.slice(0, i) + t.slice(i + pair.length);
          const mp = o => o <= i ? o : o >= i + pair.length ? o - pair.length : i;
          s = mp(s); e = mp(e); again = true; break;
        }
        if (again) break;
      }
    }
    return { t, s, e };
  }

  /** Listes numérotées : 1, 2, 3… à la suite (le premier numéro d'une liste est gardé). */
  function renumber(t, s, e) {
    const P = parse(t); let out = "", last = 0, prev = null, num = 0; const ds = [];
    for (const L of P.lns) {
      if (L.kind !== "ol") { prev = null; continue; }
      const cur = parseInt(t.slice(L.start), 10);
      num = prev ? num + 1 : cur; prev = L;
      if (num === cur) continue;
      const np = num + ". ";
      out += t.slice(last, L.start) + np; last = L.start + L.len;
      ds.push({ at: L.start, old: L.len, d: np.length - L.len, nl: np.length });
    }
    if (!ds.length) return { t, s, e };
    out += t.slice(last);
    const mp = o => { let r = o; for (const D of ds) { if (o >= D.at + D.old) r += D.d; else if (o >= D.at) r = r - (o - D.at) + D.nl } return r };
    return { t: out, s: mp(s), e: mp(e) };
  }

  /** Après chaque changement : paires vides retirées, numéros refaits. */
  function fix(t, s, e) { const a = tidy(t, s, e); return renumber(a.t, a.s, a.e); }

  /** Effacer (retour arrière) juste après une puce, un numéro, une case ou « # » : retire tout le préfixe. */
  function backspace(t, s) {
    const L = parse(t).lns.find(x => x.start <= s && s <= x.end);
    if (!L || !L.kind || s !== L.start + L.len) return null;
    return { t: t.slice(0, L.start) + t.slice(L.start + L.len), s: L.start, e: L.start };
  }

  /** Caractères cachés (signes, préfixes sauf la case) : le curseur les saute. */
  function hidden(t) {
    const P = parse(t), h = new Uint8Array(t.length);
    for (const [a, b] of P.marks.concat(P.empties)) for (let i = a; i < b; i++) h[i] = 1;
    for (const L of P.lns) {
      if (L.kind === "h") { h[L.start] = h[L.start + 1] = 1; }
      if (L.kind === "c" || L.kind === "x") { h[L.start] = h[L.start + 1] = h[L.start + 3] = h[L.start + 4] = 1; }
    }
    return h;
  }
  /** Un pas du curseur (dir = 1 ou -1) d'un caractère visible, en sautant les caractères cachés. */
  function step(t, s, dir) {
    const h = hidden(t); let p = s;
    if (dir > 0) { while (p < t.length && h[p]) p++; if (p < t.length) p++; }
    else { while (p > 0 && h[p - 1]) p--; if (p > 0) p--; }
    return p;
  }

  /**
   * Coche ou décoche la case de la ligne commençant en [ls] ; comme Google Keep, une case cochée descend
   * sous les cases non cochées de sa liste, une case décochée remonte à la fin des non cochées.
   * Rend aussi [at] = début de la ligne à sa nouvelle place.
   */
  function toggleCheck(t, ls) {
    const P = parse(t), i = P.lns.findIndex(x => x.start === ls);
    const L = P.lns[i]; if (!L || (L.kind !== "c" && L.kind !== "x")) return null;
    const isCk = x => x && (x.kind === "c" || x.kind === "x");
    let a = i, b = i; while (isCk(P.lns[a - 1])) a--; while (isCk(P.lns[b + 1])) b++;
    const txt = x => t.slice(x.start, x.end);
    const me = (L.kind === "c" ? "- [x] " : "- [ ] ") + t.slice(L.start + 6, L.end);
    const others = P.lns.slice(a, b + 1).filter((x, j) => a + j !== i);
    const open = others.filter(x => x.kind === "c").map(txt), done = others.filter(x => x.kind === "x").map(txt);
    const block = L.kind === "c" ? [...open, me, ...done] : [...open, me, ...done];
    const start = P.lns[a].start, end = P.lns[b].end;
    const at = start + open.reduce((n, x) => n + x.length + 1, 0);
    return { t: t.slice(0, start) + block.join("\n") + t.slice(end), at };
  }

  root.MD = { parse, plain, toggleInline, toggleLine, clear, linkAt, setLink, enter, tapCheck, toggleCheck, active, prefix, tidy, renumber, fix, backspace, step, hidden };
  if (typeof module !== "undefined") module.exports = root.MD;
})(typeof window !== "undefined" ? window : globalThis);
