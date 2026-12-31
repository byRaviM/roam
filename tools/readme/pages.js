// One function per picture in the README. Each returns the element to photograph.
const line = (d, s = 34) => `<svg class="line" viewBox="0 0 24 24" width="${s}" height="${s}"><path d="${d}"/></svg>`;
const Icon = {
  globe: 'M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M3 12h18M12 3c5 5 5 13 0 18M12 3c-5 5-5 13 0 18', down: 'M12 4v11M7 11l5 5 5-5M5 20h14',
  route: 'M6 19a2 2 0 1 0 .01 0M18 5a2 2 0 1 0 .01 0M6 17V9a3 3 0 0 1 6 0v6a3 3 0 0 0 6 0V9', book: 'M6 3.5h11a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H6zM9.500 9h6M9.500 13h6', build: 'M8 8l-4 4 4 4M16 8l4 4-4 4M13.500 5l-3 14',
};
const Emblem = (s) => `<svg viewBox="28 24 52 60" width="${s}" fill="none" stroke="#ECCA86" stroke-width="2.6"><path d="M54 29a21 21 0 1 0 .01 0zM54 29c-12 11-12 31 0 42M54 29c12 11 12 31 0 42M34 43h40M34 57h40"/><path d="M39 80h30" stroke-linecap="round"/></svg>`;
const mrz = (s, n) => s.padEnd(n, '<').slice(0, n).replace(/</g, '&lt;');
const visited = 'BE NL JP FR DE ES PT IT GB MA IN AE TH US'.split(' '), planned = 'IS VN PE NZ'.split(' ');
const page = (html) => { const b = el(`<div class="book cover"><div class="page"><div class="in">${html}</div></div></div>`); document.body.append(b); return b; };
/** Prints the paper once the page has its final height. */
const printed = async (b, print) => { await Promise.all([...b.querySelectorAll('img')].map((i) => i.decode())); const p = b.firstElementChild, r = p.getBoundingClientRect(); p.prepend(pattern(r.width, r.height, print)); return b; };
const put = (root, sel, node) => root.querySelector(sel).append(node);
const hop = (narrow) => narrow ? `<svg class="hop" viewBox="0 0 218 62"><path d="M109 0V62" stroke="${Red}" stroke-width="3" stroke-dasharray="8 6"/>${plane(109, 31, 1.5, Red, 180)}</svg>`
  : `<svg class="hop" viewBox="0 0 66 210"><path d="M-14 118Q33 78 80 118" fill="none" stroke="${Red}" stroke-width="3" stroke-dasharray="8 6"/>${plane(33, 98, 1.5, Red, 90)}</svg>`;

const Pages = {
  async hero({ narrow, data }) {
    const root = el(`<div id="hero"><div class="spread">
      <div class="side cover"><div class="page"><div class="data"><h1>Roam</h1><p class="tag">A passport for everywhere you’ve been, kept on your phone.</p>
        <div class="fields"><div><span>Countries</span>250</div><div><span>Regions</span>${data.regions}</div><div><span>Internet access</span>None</div><div><span>Runs on</span>Android 8+</div></div></div>
        <div class="mrz">${mrz(`P<ROAM<<COUNTRIES<REGIONS<PLANS`, 36)}\n${mrz('V100<<NO<ACCOUNT<<NO<SERVER<<NO<ADS', 36)}</div><div class="fold"></div></div></div>
      <div class="side leaf"><div class="front cover"><div class="emblem">${Emblem(210)}<h1>Roam</h1><small>Passport</small></div></div>
        <div class="back cover"><div class="page"><div class="fold"></div></div></div></div></div></div>`);
    document.body.append(root);
    const right = root.querySelector('.side .page'), left = root.querySelector('.back .page'), front = root.querySelector('.front');
    front.prepend(pattern(612, narrow ? 1058 : 700, { x: narrow ? 306 : 302, y: narrow ? 528 : 350, r: narrow ? 225 : 208, foil: true, strength: .3, line: 1 }));
    const g = await globe(data, visited, planned), R = narrow ? 224 : 252, cx = narrow ? 294 : 296, cy = narrow ? 272 : 338, scale = devicePixelRatio;
    const holder = narrow ? right : left;
    right.prepend(pattern(narrow ? 588 : 592, narrow ? 1034 : 676, narrow ? { x: cx, y: cy, r: R - 8, strength: .55 } : { x: 470, y: 120, r: 60, strength: .42 }));
    if (!narrow) left.prepend(pattern(592, 676, { x: cx, y: cy, r: R - 6, strength: .6 }));
    g.canvas.style.cssText = `position:absolute;left:${cx - R - 10}px;top:${cy - R - 10}px;width:${2 * R + 20}px;height:${2 * R + 20}px`;
    holder.children[0].after(g.canvas);
    const marks = narrow
      ? [[holder, 8, 8, stamp('FRANCE', 'JULY', '2018', { shape: 'rect', ink: Green, tilt: -9, size: 168 }), .24], [holder, 398, 350, stamp('JAPAN', 'APRIL', '2024', { ink: Blue, tilt: -8, size: 176, note: 'VISIT 2' }), .31], [holder, 8, 388, stamp('MOROCCO', 'OCTOBER', '2022', { shape: 'oval', ink: Violet, tilt: 7, size: 172 }), .38], [holder, 416, 26, stamp('ICELAND', 'MARCH', '2027', { shape: 'hex', ink: Red, tilt: 6, size: 160, dashed: true }), .45]]
      : [[left, 14, 16, stamp('FRANCE', 'JULY', '2018', { shape: 'rect', ink: Green, tilt: -9, size: 184 }), .24], [right, 376, 26, stamp('JAPAN', 'APRIL', '2024', { ink: Blue, tilt: -8, size: 198, note: 'VISIT 2' }), .31], [left, 14, 524, stamp('MOROCCO', 'OCTOBER', '2022', { shape: 'oval', ink: Violet, tilt: 7, size: 186 }), .38], [left, 402, 520, stamp('ICELAND', 'MARCH', '2027', { shape: 'hex', ink: Red, tilt: 6, size: 178, dashed: true }), .45]];
    for (const [where, x, y, s] of marks) { s.style.left = x + 'px'; s.style.top = y + 'px'; where.append(s); }
    const leaf = root.querySelector('.leaf'), spread = root.querySelector('.spread'), ease = (v) => v < .5 ? 4 * v ** 3 : 1 - (2 - 2 * v) ** 3 / 2, part = (t, a, b) => Math.min(1, Math.max(0, (t - a) / (b - a)));
    window.frame = (t) => {
      const open = ease(part(t, .06, .19)) - ease(part(t, .87, .99)), px = Math.round((2 * R + 20) * scale);
      leaf.style.transform = narrow ? `rotateX(${open * 105}deg)` : `rotateY(${-180 * open}deg)`;
      leaf.style.opacity = narrow ? 1 - part(open, .72, .95) : 1; leaf.style.visibility = narrow && open > .95 ? 'hidden' : '';
      spread.style.transform = narrow ? '' : `translateX(${-302 * (1 - open)}px)`;
      g.draw(px, px, R * scale, 20 - 230 * (t - .5), 28, scale * 1.15);
      for (const [, , , s, at] of marks) { const k = part(t, at, at + .022); s.style.opacity = k ** .6; s.style.scale = 1 + (1 - k) ** 2 * .7; }
    };
    window.frame(.5); return root;
  },

  async screens({ narrow, data, shot }, which) {
    const first = which === 'a', phone = (n, h, t) => `<figure><div class="phone" data-n="${n}"></div><figcaption><h3>${h}</h3>${t}</figcaption></figure>`;
    const b = page(`<div class="phones">${first
      ? phone('globe', 'Globe', 'Countries you visited fill with ink. Planned ones get red hatching.') + phone('flags', 'Flags', 'All 250, sorted by continent, coloured in as you collect them.') + phone('country', 'Country', 'A stamp for every visit, and a tick for every region.')
      : phone('plans', 'Plans', 'A wishlist with an exact day, a month, a year, or just someday.') + phone('stats', 'Stats', 'What each year added, and how much of each continent you have seen.') + phone('backup', 'Backup', 'Pick a file once. Roam keeps it up to date from then on.')}</div>${first ? '' : `<div class="widgets"><figcaption><h3>Widget</h3>Counts down to your next trip on the home screen. Resize it and it redraws itself to fit.</figcaption><img src="${shot('widget')}"><img src="${shot('widget-small')}"></div>`}`);
    for (const p of b.querySelectorAll('.phone')) p.append(p.dataset.n === 'globe' ? await globeShot(data, shot('globe')) : el(`<img src="${shot(p.dataset.n)}">`));
    if (narrow) { const f = el('<div class="fill"></div>'); f.append(...(first ? [stamp('JAPAN', 'APRIL', '2024', { size: 230, note: 'VISIT 2' }), stamp('JAPAN', '', '2017', { shape: 'oval', ink: Green, tilt: 4, size: 200, note: 'NO MONTH' })] : [stamp('PERU', '', '2028', { shape: 'hex', ink: Red, tilt: -5, size: 214, note: 'PLANNED', dashed: true }), stamp('VIETNAM', 'OCTOBER', '2027', { shape: 'oval', ink: Violet, tilt: 5, size: 214, dashed: true })])); b.querySelector('.phones').append(f); }
    return printed(b, first ? { x: narrow ? 320 : 1000, y: 0, r: 60, strength: .38 } : { kind: 'waves', strength: .45 });
  },

  trip({ narrow, shot }) {
    const step = (id, h, t) => `<div class="step"><div class="show" id="${id}"></div><div><h3>${h}</h3><p>${t}</p></div></div>`;
    const b = page(`<h2>From someday to stamped</h2><p class="lead">A trip starts as a dashed outline and ends as ink.</p><div class="steps">${[
      step('s1', 'Wish for it', 'Add a country with no date. It waits under Someday.'), step('s2', 'Give it a date', 'A year, a month or the exact day, as you know more.'),
      step('s3', 'Watch it get closer', 'The widget and the globe count down to it.'), step('s4', 'Stamp it', 'Once the date has passed, Roam asks if you went. Say yes and the stamp lands.')].join(hop(narrow))}</div>`);
    const s = narrow ? 188 : 206;
    put(b, '#s1', stamp('ICELAND', 'NO DATE YET', 'WISH', { shape: 'hex', ink: Slate, dashed: true, tilt: -4, size: s }));
    put(b, '#s2', stamp('ICELAND', '14 MARCH', '2027', { shape: 'hex', ink: Red, dashed: true, tilt: 4, size: s }));
    put(b, '#s3', el(`<img src="${shot('widget-small')}" style="width:${narrow ? 210 : 228}px">`));
    put(b, '#s4', stamp('ICELAND', 'MARCH', '2027', { ink: Red, tilt: -6, size: s }));
    return printed(b, { kind: 'waves', strength: .45 });
  },

  data({ narrow, shot }) {
    const lane = narrow ? hop(true) : `<svg viewBox="0 0 96 60" width="96"><path d="M6 30H90" stroke="${Red}" stroke-width="3" stroke-dasharray="8 6"/>${plane(48, 30, 1.6, Red, 90)}</svg>`;
    const b = page(`<h2>Everything stays in your hands</h2><p class="lead">Your travels are one small file on your phone. A copy goes to the file you pick, and into Android’s own backup if yours is on.</p>
      <div class="gate"><div class="board"><header>${plane2(135)}Arrivals</header><h3>From AdventureLog</h3><p>The zip from its Download Backup page. Roam reads your visited regions and adds them.</p><h3>From a Roam backup</h3><p>Brings everything back, on a new phone too.</p></div>${lane}
      <div class="booklet cover"><div class="emblem">${Emblem(112)}<div style="margin-top:12px">Your travels</div><code>travels.json</code></div></div>${lane}
      <div class="board"><header>${plane2(45)}Departures</header><h3>To a backup file you pick</h3><p>In Google Drive, or anywhere else Android’s file picker can reach.</p><h3>Again after every change</h3><p>Roam rewrites that file, so the copy is never old.</p></div></div>
      <div class="under"><div><img src="${shot('widget')}" style="width:${narrow ? 236 : 250}px"><div><h3>Home screen</h3><p>The widget reads the same file, and follows when you change a trip.</p></div></div>
      <div id="no"><div><h3>No way online</h3><p>Roam never asks for internet access. The Drive app does the uploading.</p></div></div></div>`);
    b.querySelector('#no').prepend(stamp('INTERNET', 'NO PERMISSION', 'DENIED', { shape: 'rect', ink: Red, tilt: -7, size: narrow ? 210 : 196 }));
    return printed(b, { x: narrow ? 320 : 640, y: narrow ? 860 : 450, r: 190, strength: .4 });
  },

  async globe({ narrow, data }) {
    const tile = (id, c, h, t) => `<div><div class="tile ${c}" id="${id}"></div><h3>${h}</h3><p>${t}</p></div>`;
    const b = page(`<h2>How the globe is printed</h2><p class="lead">No map service and no downloads. An 84 KB map ships inside the app, and your phone’s graphics chip engraves it.</p>
      <div class="stages">${tile('g1', '', 'A map of numbers', 'Every pixel holds the number of the country it belongs to.')}${tile('g2', '', 'Your colours', 'Visited countries turn to ink, planned ones to red.')}${tile('g3', 'bare', 'Engraved', 'A shader wraps the map around a ball and cuts it into fine lines.')}${tile('g4', 'bare', 'Ringed', 'Dashed rings point out your plans. Tap a country to open it.')}</div>`);
    const g = await globe(data, visited, planned), S = 560, x0 = 1780, y0 = 330;
    const flat = (paint) => { const c = document.createElement('canvas'); c.width = c.height = S; const x = c.getContext('2d'), im = x.createImageData(S, S); for (let j = 0; j < S; j++) for (let i = 0; i < S; i++) { const at = (y0 + j) * data.W + x0 + i; im.data.set([...paint(g.px[at], g.tex[at], i, j), 255], (j * S + i) * 4); } x.putImageData(im, 0, 0); return c; };
    const hues = (id) => { const h = (id * 137.5) % 360 / 60, s = .42, l = .7 + (id % 3) * .06, f = (n) => { const k = (n + h * 2) % 12; return 255 * (l - s * Math.min(l, 1 - l) * Math.max(-1, Math.min(k - 3, 9 - k, 1))); }; return [f(0), f(8), f(4)]; };
    const one = flat((id) => id ? hues(id) : [248, 250, 251]); put(b, '#g1', one);
    { const x = one.getContext('2d'); x.font = '26px Mrz'; x.fillStyle = Ink; x.textAlign = 'center'; for (let j = 60; j < S; j += 62) for (let i = 50; i < S; i += 74) { const id = g.px[(y0 + j - 9) * data.W + x0 + i]; if (id) x.fillText(id, i, j); } }
    put(b, '#g2', flat((id, t) => { const edge = id && t >> 11 < 31; return !id ? [248, 250, 251] : edge ? [150, 150, 190] : t & 0x7e0 ? [35, 38, 89] : t & 31 ? [179, 35, 62] : [221, 226, 236]; }));
    put(b, '#g3', copy(g.draw(S, S, S * .49, 20, 34, 2.2)));
    const last = copy(g.draw(S, S, S * .49, 20, 34, 2.2)), x = last.getContext('2d'); put(b, '#g4', last);
    const ring = (lon, lat) => { const r = Math.PI / 180, a = (lon - 20) * r, p = lat * r, q = 34 * r, X = Math.cos(p) * Math.sin(a), Y = Math.cos(q) * Math.sin(p) - Math.sin(q) * Math.cos(p) * Math.cos(a); x.beginPath(); x.arc(S / 2 + X * S * .49, S / 2 - Y * S * .49, 36, 0, Turn); x.setLineDash([11, 7]); x.lineWidth = 5; x.strokeStyle = Red; x.stroke(); };
    ring(-18.6, 65); ring(106.3, 16.6);
    return printed(b, { x: narrow ? 640 : 1252, y: 0, r: 60, strength: .38 });
  },

  inks() {
    const ink = (n, v, t = '') => `<div class="ink"><i style="background:${v}"></i><b>${n}</b><span>${t || v}</span></div>`;
    return printed(page(`<h2>Paper, ink and foil</h2><p class="lead">The same colours and typefaces in the app, the widget and these pages.</p>
      <div class="inks">${ink('Ink', Ink)}${ink('Stamp blue', Blue)}${ink('Stamp violet', Violet)}${ink('Stamp green', Green)}${ink('Stamp slate', Slate)}${ink('Stamp red', Red)}${ink('Cover', Cover)}${ink('Foil', Foil)}${ink('Paper', 'linear-gradient(112deg,#E6F6F1,#F8FAFB 46%,#EFE8F9)', '#F8FAFB')}${ink('Print mint', '#58C0A4')}${ink('Print sky', '#7FB7D8')}${ink('Print lilac', '#B48AE0')}</div>
      <div class="types"><div><div style="border:0;padding:0;font:400 54px/1.1 Marcellus">Marcellus</div><p>Names of places, big numbers, titles</p></div><div><div style="border:0;padding:0;font:600 50px/1.1 Sofia">Sofia Sans</div><p>Everything you read or tap</p></div><div><div style="border:0;padding:0;font:800 58px/1 Extra;letter-spacing:.06em;color:${Blue}">SOFIA SANS EXTRA CONDENSED</div><p>Only inside a stamp</p></div><div><div style="border:0;padding:0;font:400 44px/1.2 Mrz">P&lt;ROAM&lt;&lt;2027</div><p>Share Tech Mono, for machine-readable lines</p></div></div>`), { x: 1252, y: 0, r: 90, strength: .38 });
  },

  /** The card shown when someone shares a link to the repository. Few words, since most apps show it small. */
  async social({ data }) {
    const b = el(`<div id="social" class="cover"><div class="page"><div class="words"><h1>Roam</h1><p>A passport for everywhere you’ve been</p><div class="foot">Free, offline and open source, for Android</div></div></div></div>`);
    document.body.append(b);
    const p = b.firstElementChild, g = await globe(data, visited, planned), R = 268, cx = 322, cy = 306, side = 2 * R + 20, px = Math.round(side * devicePixelRatio);
    g.draw(px, px, R * devicePixelRatio, 20, 30, devicePixelRatio * 1.25);
    g.canvas.style.cssText = `position:absolute;left:${cx - R - 10}px;top:${cy - R - 10}px;width:${side}px`;
    p.prepend(pattern(1248, 608, { x: cx, y: cy, r: R - 6, strength: .5 }), g.canvas);
    for (const [x, y, s] of [[1052, 30, stamp('JAPAN', 'APRIL', '2024', { ink: Blue, tilt: -8, size: 180, note: 'VISIT 2' })], [36, 440, stamp('MOROCCO', 'OCTOBER', '2022', { shape: 'oval', ink: Violet, tilt: 7, size: 196 })], [446, 446, stamp('ICELAND', 'MARCH', '2027', { shape: 'hex', ink: Red, tilt: 6, size: 190, dashed: true })]]) { s.style.cssText += `;position:absolute;left:${x}px;top:${y}px`; p.append(s); }
    return b;
  },

  tab(_, icon, label) { const t = el(`<div class="tab cover">${line(Icon[icon])}${label.replace(/_/g, ' ')}</div>`); document.body.append(t); return t; },

  end({ narrow }) {
    const n = narrow ? 38 : 68, b = el(`<div class="end cover"><div style="position:relative"><h2>Have a good trip</h2><p>There is always room for another stamp.</p><div class="mrz">${mrz('P<ROAM<<HAVE<A<GOOD<TRIP', n)}\n${mrz(narrow ? 'V100<<MADE<TO<WORK<OFFLINE' : 'V100<<ANDROID<8<AND<NEWER<<MADE<TO<WORK<OFFLINE', n)}</div></div></div>`);
    document.body.append(b); const r = b.getBoundingClientRect(); b.prepend(pattern(r.width, r.height, { x: r.width - (narrow ? 20 : 150), y: narrow ? 20 : 110, r: 40, foil: true, strength: .32, line: 1 })); return b;
  },
};
const plane2 = (turn) => `<svg viewBox="-13 -13 26 26" width="36">${plane(0, 0, 1, Foil, turn)}</svg>`;

/** The app's globe screen from the picture tests, which can't run OpenGL, with the globe drawn in its place. */
async function globeShot(data, src) {
  const img = new Image(); img.src = src; await img.decode();
  const w = img.width, h = img.height, dp = w / 390, view = h - 76 * dp, R = .46 * w, cy = view / 2 - .08 * view;
  const c = document.createElement('canvas'); c.width = w; c.height = h; const x = c.getContext('2d', { willReadFrequently: true }); x.drawImage(img, 0, 0);
  const before = x.getImageData(0, 0, w, h).data, g = await globe(data, visited, planned);
  x.drawImage(g.draw(w, Math.round(view), R, 20, 30, dp, .08 * view), 0, 0);
  const now = x.getImageData(0, 0, w, h), d = now.data;
  for (let j = 0; j < view; j++) for (let i = 0; i < w; i++) { const k = (j * w + i) * 4; if (Math.hypot(i - w / 2, j - cy) < R + 60 && before[k] - before[k + 1] > 45 && before[k] - before[k + 2] > 45) d[k] = before[k], d[k + 1] = before[k + 1], d[k + 2] = before[k + 2]; }
  x.putImageData(now, 0, 0); return c;
}
