// The passport's drawing tools, ported from ui/Patterns.kt, ui/Stamps.kt and ui/GlobeView.kt.
const Ink = '#232659', Soft = '#525779', Cover = '#5B1429', Foil = '#ECCA86', Red = '#B3233E', Blue = '#1F55A5', Violet = '#6A3DA3', Green = '#1B6C4E', Slate = '#3D4463';
const Turn = Math.PI * 2;
const el = (html) => { const t = document.createElement('template'); t.innerHTML = html.trim(); return t.content.firstElementChild; };

function guilloche(g, cx, cy, radius, swing, lobes, strands = 12) {
  const steps = lobes * 20;
  for (let s = 0; s < strands; s++) for (let i = 0; i <= steps; i++) {
    const a = Turn * i / steps, r = radius + swing * Math.sin(lobes * a + Turn * s / strands);
    g[i ? 'lineTo' : 'moveTo'](cx + r * Math.cos(a), cy + r * Math.sin(a));
  }
}
function waves(g, w, h, d, swing = 13, length = 58, ripple = 5, rippleLength = 21) {
  for (let y = -40 * d, row = 0; y < h + 40 * d; y += 8 * d, row++) for (let x = -10 * d; x < w + 10 * d; x += 5 * d)
    g[x > -10 * d ? 'lineTo' : 'moveTo'](x, y + d * (swing * Math.sin(x / d / length + row * .19) + ripple * Math.sin(x / d / rippleLength - row * .33)));
}
/** A canvas filling its box with security print. Kinds: halo (rings around x, y starting at r) or waves. */
function pattern(w, h, { kind = 'halo', x = w / 2, y = h / 2, r = 196, strength = .5, foil = false, dpr = devicePixelRatio, line = .9, d = 1.3 } = {}) {
  const c = document.createElement('canvas'), g = c.getContext('2d');
  c.width = w * dpr; c.height = h * dpr; c.className = 'pattern'; g.scale(dpr, dpr);
  const ink = g.createLinearGradient(0, 0, w, h);
  if (foil) ink.addColorStop(0, Foil), ink.addColorStop(1, '#c98f5a');
  else ['#58C0A4', '#7FB7D8', '#B48AE0'].forEach((v, i) => ink.addColorStop(i / 2, v));
  g.strokeStyle = ink; g.lineWidth = line; g.globalAlpha = strength; g.beginPath();
  if (kind === 'waves') waves(g, w, h, d);
  else for (let i = 0, at = r + 16 * d; at < Math.hypot(w, h) * 1.05; i++) {
    const swing = [15, 26, 36, 44, 48][Math.min(i, 4)] * d; guilloche(g, x, y, at, swing, Math.round(at / d / 7 / 6) * 6 + 6); at += swing * 1.05 + [15, 26, 36, 44, 48][Math.min(i + 1, 4)] * d;
  }
  g.stroke(); return c;
}

const PLANE = 'M0-11C1.3-11 1.9-9 1.9-6.5V-3L11 3.2V5.6L1.9 2.8V7.2L4.6 9.4V11L0 9.8-4.6 11V9.4L-1.9 7.2V2.8L-11 5.6V3.2L-1.9-3V-6.5C-1.9-9-1.3-11 0-11Z';
const plane = (x, y, s, ink, turn = 60) => `<path d="${PLANE}" fill="${ink}" transform="translate(${x} ${y}) rotate(${turn}) scale(${s})"/>`;
const outline = (shape, i) => shape === 'oval' ? `<ellipse cx="79" cy="60" rx="${79 - i}" ry="${60 - i}"/>`
  : shape === 'hex' ? `<path d="M${i + .2 * (158 - 2 * i)} ${i}H${158 - i - .2 * (158 - 2 * i)}L${158 - i} 60 ${158 - i - .2 * (158 - 2 * i)} ${120 - i}H${i + .2 * (158 - 2 * i)}L${i} 60Z"/>`
  : `<rect x="${i}" y="${i}" width="${158 - 2 * i}" height="${120 - 2 * i}" rx="${Math.max(2, 15 - i / 2)}"/>`;
let ids = 0;
const measure = document.createElement('canvas').getContext('2d');
function fitted(value, weight, size, room, spacing) {
  measure.font = `${weight} ${size}px "Extra"`; measure.letterSpacing = size * spacing + 'px';
  return Math.min(size, size * room / measure.measureText(value).width);
}
/** One visit stamp, the same plates as the app. [size] is its width in pixels. */
function stamp(name, top, year, { shape = 'round', ink = Blue, tilt = -5, size = 200, note = 'VISIT 1', dashed = false } = {}) {
  const text = (v, w, y, h, room, sp, cx) => { const s = fitted(v, w, h, room, sp); return `<text x="${cx + s * sp / 2}" y="${y}" font-size="${s}" font-weight="${w}" letter-spacing="${s * sp}" text-anchor="middle">${v}</text>`; };
  const worn = dashed ? '6 4.5' : '61 1.3 97 .9 38 1.7';
  let body, box;
  if (shape === 'round') {
    const id = 'arc' + ids++;
    const arc = (v, w, r, h, up) => { const room = r * 2.5; let sp = .2, s = fitted(v, w, h, 1e9, sp); measure.font = `${w} ${h}px "Extra"`; measure.letterSpacing = h * .2 + 'px'; if (measure.measureText(v).width > room) { sp = .06; s = fitted(v, w, h, room, sp); }
      return `<path id="${id}${+up}" fill="none" d="M${102 - r} 102A${r} ${r} 0 0 ${+up} ${102 + r} 102"/><text font-size="${s}" font-weight="${w}" letter-spacing="${s * sp}" text-anchor="middle"><textPath href="#${id}${+up}" startOffset="50%">${v}</textPath></text>`; };
    box = '0 0 204 204';
    body = `<g fill="none" stroke="${ink}" stroke-dasharray="${worn}"><circle cx="102" cy="102" r="99.5" stroke-width="4"/>${dashed ? '' : '<circle cx="102" cy="102" r="94.5" stroke-width="1.2"/><circle cx="102" cy="102" r="66" stroke-width="1.5"/>'}</g>`
      + arc(name, 800, 75, 25, true) + arc(note, 700, 88.5, 21, false)
      + `<path d="M22 102l5-5 5 5-5 5zM172 102l5-5 5 5-5 5z"/>`
      + (top ? plane(102, 58, 1, ink) + text(top, 800, 104, 40, 112, .08, 102) + `<path d="M48 112H156" stroke="${ink}" stroke-width="1.5"/>` + text(year, 800, 147, 38, 100, .08, 102)
             : plane(102, 60, 1.1, ink) + text(year, 800, 121, 48, 116, .06, 102));
  } else {
    const slim = shape !== 'rect', rule = slim ? 26 : 14; box = '0 0 158 120';
    body = `<g fill="none" stroke="${ink}" stroke-dasharray="${worn}"><g stroke-width="3">${outline(shape, 2)}</g>${dashed ? '' : `<g stroke-width=".9">${outline(shape, 6)}</g>`}</g>`
      + text(name, 700, 34, 21, slim ? 84 : 128, .12, 79) + `<path d="M${rule} 41H${158 - rule}M${rule} 86H${158 - rule}" stroke="${ink}" stroke-width="1.2"/>`
      + text(year, 800, 79, 46, 104, .06, 79) + text(top || note, 700, 105, 18, slim ? 82 : 124, .08, 79);
  }
  return el(`<svg class="stamp" viewBox="${box}" width="${size}" style="rotate:${tilt}deg" fill="${ink}" font-family="Extra">${body}</svg>`);
}

/** The app's own fragment shader and map, run in the browser. */
async function globe({ frag, map, W, H, words }, visited, planned) {
  const c = document.createElement('canvas'), g = c.getContext('webgl', { preserveDrawingBuffer: true, premultipliedAlpha: true });
  const px = Uint8Array.from(atob(map), (x) => x.charCodeAt(0));
  const fill = words.map((n, i) => !i ? 0 : 31 << 11 | (visited.includes(n) ? 63 << 5 : planned.includes(n) ? 31 : 0)), tex = new Uint16Array(W * H);
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const a = y * W + x, id = px[a], r = x < W - 1 ? px[a + 1] : id, b = y < H - 1 ? px[a + W] : id;
    tex[a] = id && ((r !== id && r) || (b !== id && b)) ? (fill[id] & 0x7ff) | 16 << 11 : fill[id];
  }
  const p = g.createProgram();
  for (const [k, s] of [[g.VERTEX_SHADER, 'attribute vec2 p; varying vec2 uv; void main(){ uv = p; gl_Position = vec4(p, 0.0, 1.0); }'], [g.FRAGMENT_SHADER, frag]]) {
    const h = g.createShader(k); g.shaderSource(h, s); g.compileShader(h); if (!g.getShaderParameter(h, g.COMPILE_STATUS)) throw Error(g.getShaderInfoLog(h)); g.attachShader(p, h);
  }
  g.bindAttribLocation(p, 0, 'p'); g.linkProgram(p); g.useProgram(p);
  g.bindBuffer(g.ARRAY_BUFFER, g.createBuffer()); g.bufferData(g.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), g.STATIC_DRAW);
  g.enableVertexAttribArray(0); g.vertexAttribPointer(0, 2, g.FLOAT, false, 0, 0);
  g.bindTexture(g.TEXTURE_2D, g.createTexture()); g.pixelStorei(g.UNPACK_ALIGNMENT, 2);
  for (const [k, v] of [[g.TEXTURE_MIN_FILTER, g.LINEAR], [g.TEXTURE_MAG_FILTER, g.LINEAR], [g.TEXTURE_WRAP_S, g.REPEAT], [g.TEXTURE_WRAP_T, g.CLAMP_TO_EDGE]]) g.texParameteri(g.TEXTURE_2D, k, v);
  g.texImage2D(g.TEXTURE_2D, 0, g.RGB, W, H, 0, g.RGB, g.UNSIGNED_SHORT_5_6_5, tex);
  const u = (n) => g.getUniformLocation(p, n);
  return { canvas: c, px, tex, draw(w, h, radius, lon, lat, dp, middle = 0) {
    if (c.width !== w || c.height !== h) c.width = w, c.height = h;
    const t = lat * Math.PI / 180; g.viewport(0, 0, w, h); g.uniform2f(u('size'), w, h); g.uniform2f(u('middle'), 0, middle);
    g.uniform4f(u('eye'), lon / 360, Math.sin(t), Math.cos(t), 0); g.uniform1f(u('radius'), radius); g.uniform1f(u('zoom'), 1); g.uniform1f(u('dp'), dp);
    g.clearColor(0, 0, 0, 0); g.clear(g.COLOR_BUFFER_BIT); g.drawArrays(g.TRIANGLE_STRIP, 0, 4); return c;
  } };
}
const copy = (c) => { const o = document.createElement('canvas'); o.width = c.width; o.height = c.height; o.getContext('2d').drawImage(c, 0, 0); return o; };
