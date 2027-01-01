// Draws brand/banner.png and brand/banner.gif from a fresh run of this service. See README.md here.
const crypto = require('crypto');
const fs = require('fs');
const http = require('http');
const path = require('path');
const { execFileSync, spawn } = require('child_process');
const puppeteer = require('puppeteer-core');

const HERE = __dirname;
const ROOT = path.join(HERE, '../..');
const OUT = path.join(HERE, 'out');
const CONTROLLER = 'src/main/java/com/dcp/chatgpt_service/v1/controllers/ChatGPTControllerImpl.java';
const W = 1600;
const H = 800;
const KEY = 'made-up-key';
// The service refuses every request without its token, so each run makes its own throwaway one.
const TOKEN = crypto.randomBytes(32).toString('hex');
const CHAT_MODEL = 'gpt-5.6-terra';
const CHAT = '/v1/chat/completions';
const IMAGES = '/v1/images/generations';

const json = value => ({ type: 'application/json', body: value });
const text = value => ({ type: 'text/plain', body: value });
const messages = list => '[\n' + list.map(([role, content]) =>
  ` {"role": "${role}",\n  "content": "${content}"}`).join(',\n') + '\n]';

// `calls` is the OpenAI path the service must call for the request to count as taken.
const ITEMS = [
  { label: 'Send a message', caption: 'Plain text, or a completion request as JSON', requests: [
    { path: 'sendMessage', calls: CHAT, ...text('Explain recursion briefly.') },
    { path: 'sendChatRequest', calls: CHAT,
      ...json(`{\n  "model": "${CHAT_MODEL}",\n  "prompt": "Name a prime.",\n  "max_tokens": 50\n}`) },
  ] },
  { label: 'Continue a chat', caption: 'Every request carries the conversation so far', requests: [
    { path: 'multiChat', calls: CHAT, ...json(messages([
      ['user', 'What is a set?'], ['assistant', 'No duplicates.'], ['user', 'And a list?']])) },
    { path: 'multiChatRequest', calls: CHAT,
      ...json(`{\n  "model": "${CHAT_MODEL}",\n  "messages": [\n    {"role": "user",\n     "content": "Hi"}\n  ]\n}`) },
  ] },
  { label: 'Make an image', caption: 'A prompt alone, or with a count, size and format', requests: [
    { path: 'generateImage', calls: IMAGES, ...text('A lighthouse in watercolor') },
    { path: 'generateImages?prompt=A%20lighthouse&n=2&size=LARGE&format=BASE64', calls: IMAGES },
  ] },
];

// Answers just enough for the service to finish a request. Nothing it says reaches the banner.
function standIn(seen) {
  const answers = {
    [CHAT]: { choices: [{ message: { role: 'assistant', content: '-' } }] },
    [IMAGES]: { data: [{ b64_json: '-' }] },
  };
  return http.createServer((req, res) => {
    let body = '';
    req.on('data', chunk => { body += chunk; }).on('end', () => {
      seen.push({ path: req.url, authorization: req.headers.authorization, model: JSON.parse(body).model });
      res.writeHead(answers[req.url] ? 200 : 404, { 'content-type': 'application/json' });
      res.end(JSON.stringify(answers[req.url] || {}));
    });
  });
}

function startService(openai) {
  // Only these variables reach the service, so a real key in the builder's shell cannot.
  const env = { PATH: process.env.PATH, HOME: process.env.HOME, OPENAI_API_KEY: KEY, DCP_SERVICE_TOKEN: TOKEN };
  const java = process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME, 'bin/java') : 'java';
  const child = spawn(java, ['-jar', path.join(ROOT, 'target/ChatGPTService.jar'),
    '--server.address=127.0.0.1', '--server.port=0',
    `--chatgpt.url=${openai}${CHAT}`,
    `--chatgpt.multi.url=${openai}${CHAT}`,
    `--chatgpt.image.url=${openai}${IMAGES}`], { cwd: OUT, env, stdio: ['ignore', 'pipe', 'inherit'] });
  const port = new Promise((resolve, reject) => {
    let log = '';
    const timer = setTimeout(() => reject(new Error('The service did not start:\n' + log)), 60000);
    child.stdout.on('data', chunk => {
      log += chunk;
      const started = log.match(/Tomcat started on port (\d+)/);
      if (started) { clearTimeout(timer); resolve(Number(started[1])); }
    });
    child.on('exit', code => { clearTimeout(timer); reject(new Error(`The service exited with ${code}:\n${log}`)); });
  });
  return { child, port };
}

async function runService() {
  execFileSync('mvn', ['-B', '-q', '-DskipTests', 'clean', 'package'], { cwd: ROOT, stdio: 'inherit' });
  const seen = [];
  const server = standIn(seen);
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const service = startService(`http://127.0.0.1:${server.address().port}`);
  try {
    const port = await service.port;
    console.log(`Service listening on 127.0.0.1:${port}`);
    for (const request of ITEMS.flatMap(item => item.requests)) {
      const url = `http://127.0.0.1:${port}/api/v1/chatgpt/${request.path}`;
      const before = seen.length;
      const res = await fetch(url, {
        method: 'POST', body: request.body,
        headers: { authorization: `Bearer ${TOKEN}`, ...(request.type && { 'content-type': request.type }) } });
      const call = seen[before];
      const model = request.calls !== CHAT || call?.model === CHAT_MODEL;
      if (!res.ok || call?.path !== request.calls || call.authorization !== `Bearer ${KEY}` || !model) {
        throw new Error(`${request.path} was not taken (status ${res.status}); the banner would be wrong.`);
      }
      console.log(`Taken: POST /api/v1/chatgpt/${request.path}`);
    }
  } finally {
    service.child.kill();
    server.close();
  }
}

const esc = s => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const span = (cls, s) => `<span class="${cls}">${esc(s)}</span>`;

// The method that takes an address, from the controller: @Override is left out, and the lines are re-indented and
// broken so they fit the window.
const WIDTH = 45;
function method(route) {
  const source = fs.readFileSync(path.join(ROOT, CONTROLLER), 'utf8');
  const found = source.match(new RegExp(
    `(@PostMapping\\("/${route}"\\))\\s+@Override\\s+(public [^(]+\\()([\\s\\S]*?)\\) \\{\\s+return ResponseEntity\\.ok\\(chatGPTService(\\.\\w+\\()(.*)\\)\\);\\s+\\}`));
  if (!found) throw new Error(`${CONTROLLER} has no method for ${route} that returns one service call; the banner would be wrong.`);
  const [, mapping, signature, parameters, call, args] = found;
  const head = signature.length > WIDTH ? signature.replace(/ (?=\w+\($)/, '\n    ') : signature;
  const params = parameters.split(/,\s+/).map((p, i, all) => {
    const line = `    ${p}${i < all.length - 1 ? ',' : ') {'}`;
    return line.length > WIDTH ? line.replace(/^( +@\w+(?:\([^)]*\))?) /, '$1\n        ') : line;
  });
  const tail = `      ${call}${args}));`;
  return [mapping, head, ...params, '  return ResponseEntity.ok(chatGPTService',
    tail.length > WIDTH ? `      ${call}\n          ${args}));` : tail, '}'].join('\n');
}

const paint = code => esc(code).replace(/("[^"\n]*")|(@\w+)|\b(public|return|false)\b/g,
  (m, string, annotation) => `<span class="${string ? 's' : annotation ? 'a' : 'k'}">${m}</span>`);

// The long query of generateImages is broken at each parameter so it reads in the window.
const lines = ({ path: address, type, body }) => {
  const [route, query] = address.split('?');
  return [
    span('hi', 'POST') + esc(` /${route}`),
    ...(query ? query.split('&').map((p, i) => span('or', `  ${i ? '&' : '?'}${p}`)) : []),
    ...(type ? [span('dim', `Content-Type: ${type}`)] : []),
    ...(body ? body.split('\n').map(l => span('or', l)) : []),
  ];
};

const font = f => `data:font/woff2;base64,${fs.readFileSync(require.resolve(f)).toString('base64')}`;
const avatar = () => `data:image/png;base64,${fs.readFileSync(path.join(HERE, 'avatar.png')).toString('base64')}`;

const css = () => `
@font-face{font-family:LibreFranklin;src:url(data:font/ttf;base64,${fs.readFileSync(path.join(HERE, 'LibreFranklin.ttf')).toString('base64')});font-weight:100 900}
@font-face{font-family:GM;src:url(${font('@fontsource-variable/geist-mono/files/geist-mono-latin-wght-normal.woff2')});font-weight:100 900}
*{box-sizing:border-box;margin:0;padding:0;font-variant-ligatures:none}
body{width:${W}px;height:${H}px;background:#FFCDB8;color:#17121F;font-family:LibreFranklin;overflow:hidden;position:relative;-webkit-font-smoothing:antialiased}
.frame{position:absolute;inset:0;border:4px solid #17121F}
.left{position:absolute;left:56px;top:48px;width:392px;bottom:108px}
.org{display:flex;align-items:center;gap:20px;font-size:22px;font-weight:500}
.org img{width:58px;height:58px;display:block;margin:-7px}
.name{font-size:50px;font-weight:800;letter-spacing:-.035em;line-height:1.08;margin-top:22px}
.sub{font-size:26px;line-height:1.25;color:#17121F;margin-top:12px;text-wrap:balance}
.rule{height:4px;background:#17121F;margin:22px 0 18px}
.item{height:62px;display:flex;align-items:center;font-size:31px;font-weight:500;color:#17121F;padding-left:20px;margin-left:-4px;white-space:nowrap}
.item.on{background:#5145DD;color:#fff;font-weight:700;box-shadow:inset 0 0 0 4px #17121F}
.win{position:absolute;left:484px;top:40px;width:1076px;height:644px;box-shadow:0 0 0 2px #17121F;overflow:hidden;border:2px solid #17121F;background:#fff}
.row{display:grid;grid-template-columns:626px 1fr}
.row>div{padding:0 18px;min-width:0}
.req{background:#17121F;color:#EDEAFB}
.bar{height:60px;font:500 23px/60px GM;white-space:pre}
.bar>div{border-bottom:2px solid #17121F}.bar .req{color:#fff;border-color:#3B3366}
.body{height:582px}
.body .row{height:100%}
.body .row>div{padding-top:22px;padding-bottom:22px;font:400 21.8px/35px GM;white-space:pre}
.off>span{visibility:hidden}
.a{color:#5145DD;font-weight:600}.s{color:#A8471C}.k{color:#5145DD}
.dim{color:#9A93BE}.hi{color:#A79FF8}.or{color:#F0A37E}
.entry{position:absolute;left:56px;bottom:48px;display:flex}
.entry i{width:46px;height:46px;margin:0 -4px 0 0;border:4px solid #17121F;background:#fff;font:800 29px/38px LibreFranklin;text-align:center}
.entry i:last-child{background:linear-gradient(#fff,#fff) 50% 78%/52% 4px no-repeat #5145DD}
.cap{position:absolute;left:484px;width:1076px;top:706px;text-align:center;font-size:31px;font-weight:500;letter-spacing:-.005em;white-space:nowrap}
`;

// `shown` counts the cells revealed: 1 is the method alone, 2 adds its request.
const html = (i, n, shown) => {
  const r = ITEMS[i].requests[n];
  const hidden = cell => (cell < shown ? '' : ' off');
  return `<!doctype html><meta charset="utf-8"><style>${css()}</style>
<div class="frame"></div>
<div class="left"><div class="org"><img src="${avatar()}">Daily Coding Problem</div>
<div class="name">ChatGPT Starter</div><div class="sub">An HTTP API in front of OpenAI</div><div class="rule"></div>
${ITEMS.map((x, j) => `<div class="item${j === i ? ' on' : ''}">${x.label}</div>`).join('')}</div><div class="entry"><i>S</i><i>T</i><i>A</i><i>R</i><i>T</i><i>E</i><i></i></div>
<div class="win"><div class="row bar"><div>${path.basename(CONTROLLER)}</div><div class="req">/api/v1/chatgpt</div></div>
<div class="body"><div class="row"><div class="code${hidden(0)}"><span>${paint(method(r.path.split('?')[0]))}</span></div>
<div class="req${hidden(1)}"><span>${lines(r).join('\n')}</span></div></div></div></div>
<div class="cap">${ITEMS[i].caption}</div>`;
};

async function draw() {
  let seconds = 0;
  const browser = await puppeteer.launch({ executablePath: process.env.CHROME, headless: 'shell', args: ['--hide-scrollbars'] });
  try {
    const page = await browser.newPage();
    await page.setViewport({ width: W, height: H });
    const shot = async (i, n, shown, name) => {
      await page.setContent(html(i, n, shown), { waitUntil: 'load' });
      await page.evaluate(() => document.fonts.ready);
      const clipped = await page.evaluate(() => {
        const wide = [...document.querySelectorAll('.name,.item,.cap,.bar>div')].some(e => e.scrollWidth > e.clientWidth);
        // Measured against the padded area: scrollWidth ignores text that only runs into the padding.
        return wide || [...document.querySelectorAll('.body .row>div')].some(cell => {
          const box = cell.getBoundingClientRect();
          const pad = getComputedStyle(cell);
          const text = cell.firstElementChild.getBoundingClientRect();
          return text.right > box.right - parseFloat(pad.paddingRight) ||
            text.bottom > box.bottom - parseFloat(pad.paddingBottom);
        });
      });
      if (clipped) throw new Error(`Banner state ${i}.${n} does not fit.`);
      await page.screenshot({ path: path.join(OUT, name) });
    };
    await shot(0, 0, 2, 'banner.png');
    let list = '';
    let frame = 0;
    for (let i = 0; i < ITEMS.length; i++) {
      for (let n = 0; n < ITEMS[i].requests.length; n++) {
        for (const [shown, duration] of [[1, 0.6], [2, 2.6]]) {
          const name = `${String(frame++).padStart(3, '0')}.png`;
          await shot(i, n, shown, name);
          list += `file '${name}'\nduration ${duration}\n`;
          seconds += duration;
        }
      }
    }
    // The concat demuxer ignores the last duration unless the last frame is listed again.
    list += `file '${String(frame - 1).padStart(3, '0')}.png'\n`;
    fs.writeFileSync(path.join(OUT, 'list.txt'), list);
  } finally {
    await browser.close();
  }
  execFileSync('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'concat', '-i', path.join(OUT, 'list.txt'), '-vf',
    'fps=10,split[a][b];[a]palettegen=max_colors=96:stats_mode=diff[p];[b][p]paletteuse=dither=none:diff_mode=rectangle',
    // Without -t the repeated last frame holds the last view longer than the others.
    '-t', String(seconds), '-loop', '0', path.join(OUT, 'banner.gif')], { stdio: 'inherit' });
}

async function main() {
  if (!process.env.CHROME) throw new Error('Set CHROME to a Chrome or chrome-headless-shell executable.');
  fs.rmSync(OUT, { recursive: true, force: true });
  fs.mkdirSync(OUT);
  await runService();
  await draw();
  // Copied last, so a run that stops early leaves the committed pictures as they were.
  for (const file of ['banner.png', 'banner.gif']) fs.copyFileSync(path.join(OUT, file), path.join(ROOT, 'brand', file));
  console.log('Wrote brand/banner.png and brand/banner.gif');
}

main().catch(e => { console.error(e.message); process.exit(1); });
