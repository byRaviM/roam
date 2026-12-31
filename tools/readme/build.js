// Draws the pictures in docs/pictures. Run the app's picture tests first; see docs/pictures.md.
// node tools/readme/build.js [name ...]
const { chromium } = require('playwright'), fs = require('fs'), path = require('path'), zlib = require('zlib'), os = require('os'), { execFileSync } = require('child_process');
const root = path.resolve(__dirname, '../..'), at = (...p) => path.join(root, ...p), out = at('docs/pictures');
const shot = (n) => 'data:image/png;base64,' + fs.readFileSync(at('build/pictures', n + '.png')).toString('base64');
const raw = zlib.gunzipSync(fs.readFileSync(at('app/src/main/assets/earth.dat'))), world = JSON.parse(fs.readFileSync(at('app/src/main/assets/world.json')));
const data = {
  frag: fs.readFileSync(at('app/src/main/kotlin/com/byravim/roam/ui/Globe.kt'), 'utf8').split('GlobeFragment = """')[1].split('"""')[0].trim(),
  words: raw.subarray(0, 512).toString('latin1').match(/../g), map: raw.subarray(512).toString('base64'), W: 4096, H: 2048,
  regions: world.reduce((n, c) => n + c.r.length, 0).toLocaleString('en'),
};
const both = [['wide', 1280, 1.5], ['narrow', 640, 1.7]];
const jobs = [];
for (const [size, w, dpr] of both) {
  for (const [n, fn, ...a] of [['screens-1', 'screens', 'a'], ['screens-2', 'screens', 'b'], ['trip', 'trip'], ['data', 'data'], ['globe', 'globe'], ['inks', 'inks'], ['end', 'end']]) jobs.push({ name: `${n}-${size}`, fn, a, size, w, dpr });
  jobs.push({ name: `hero-${size}`, fn: 'hero', a: [], size, w, dpr }, { name: `hero-${size}-moving`, fn: 'hero', a: [], size, w, dpr: size === 'wide' ? 1 : 1.3, moving: true });
}
for (const [n, i, l] of [['tab-install', 'down', 'Install'], ['tab-how', 'route', 'How_it_works'], ['tab-docs', 'book', 'Docs'], ['tab-build', 'build', 'Build_it']]) jobs.push({ name: n, fn: 'tab', a: [i, l], size: 'wide', w: 300, dpr: 2 });

jobs.push({ name: 'social-preview', fn: 'social', a: [], size: 'wide', w: 1280, dpr: 2 });
const Frames = 132, Fps = 12, css = fs.readFileSync(path.join(__dirname, 'passport.css'), 'utf8').replaceAll('url(FONTS', `url(file://${at('app/src/main/res/font')}`);
const js = ['kit.js', 'pages.js'].map((f) => fs.readFileSync(path.join(__dirname, f), 'utf8')).join('\n');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'roam-'));
const shots = Object.fromEntries(['globe', 'flags', 'country', 'plans', 'stats', 'backup', 'widget', 'widget-small'].map((n) => [n, shot(n)]));

async function run(browser, job, range) {
  const context = await browser.newContext({ viewport: { width: job.w, height: 1100 }, deviceScaleFactor: job.dpr });
  const p = await context.newPage(); p.on('pageerror', (e) => { console.error(job.name, e.message); process.exitCode = 1; });
  const file = path.join(tmp, job.name + (range ? range[0] : '') + '.html');
  fs.writeFileSync(file, `<!doctype html><meta charset="utf-8"><style>:root{--w:${job.w}px}${css}</style><body class="${job.size}"></body><script>${js}</script>`);
  await p.goto('file://' + file);
  await p.evaluate(async ({ job, data, shots }) => {
    await Promise.all(['400 20px Marcellus', '500 20px Sofia', '800 20px Extra', '400 20px Mrz'].map((f) => document.fonts.load(f)));
    const node = await Pages[job.fn]({ narrow: job.size === 'narrow', data, shot: (n) => shots[n] }, ...job.a);
    await Promise.all([...document.images].map((i) => i.decode())); node.id ||= 'shot'; window.shotId = '#' + node.id;
  }, { job, data: ['hero', 'screens', 'globe', 'social'].includes(job.fn) ? data : { regions: data.regions }, shots });
  const node = p.locator(await p.evaluate(() => window.shotId)), clip = await node.boundingBox();
  if (clip.height > 1100) await p.setViewportSize({ width: job.w, height: Math.ceil(clip.height) });
  if (!range) await p.screenshot({ path: path.join(tmp, job.name + '.png'), clip, omitBackground: true });
  else for (let i = range[0]; i < Frames; i += range[1]) { await p.evaluate((t) => frame(t), i / Frames); await p.screenshot({ path: path.join(tmp, `${job.name}-${String(i).padStart(4, '0')}.png`), clip, omitBackground: true }); }
  await context.close();
}
(async () => {
  fs.mkdirSync(out, { recursive: true });
  const wanted = process.argv.slice(2), todo = jobs.filter((j) => !wanted.length || wanted.includes(j.name));
  const workers = Math.max(2, os.cpus().length), queue = todo.flatMap((j) => j.moving ? Array.from({ length: workers }, (_, i) => [j, [i, workers]]) : [[j]]);
  await Promise.all(Array.from({ length: workers }, async () => {
    const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] });
    for (let next; (next = queue.shift());) await run(browser, ...next);
    await browser.close();
  }));
  execFileSync('python3', [path.join(__dirname, 'pack.py'), tmp, out, String(Math.round(1000 / Fps)), ...todo.map((j) => j.name + (j.moving ? '*' : ''))], { stdio: 'inherit' });
  fs.rmSync(tmp, { recursive: true });
})();
