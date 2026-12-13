// Each sample owns its DOM and data while its task is in the foreground or recents.
export const apps = {
  photos: { name: '相册', package: 'demo.photos' },
  notes: { name: '便签', package: 'demo.notes' },
  calc: { name: '计算器', package: 'demo.calculator' },
  clock: { name: '时钟', package: 'demo.clock' },
  host: { name: 'BoxScreen', package: 'com.armyja.boxscreen' },
};
export const samples = ['photos', 'notes', 'calc', 'clock'];
export function icon(name) {
  return `<svg class="icon" aria-hidden="true"><use href="./demo/icons.svg#${name}"/></svg>`;
}
export function appIcon(id) {
  if (id === 'host') return '<img class="app-icon" src="./demo/boxscreen.svg" alt="">';
  return `<span class="app-icon ${id}" aria-hidden="true">${icon(id)}</span>`;
}
export function appButton(id) {
  return `<button class="app-button" data-app="${id}">${appIcon(id)}<span>${apps[id].name}</span></button>`;
}
function sampleRoot(id) {
  const el = document.createElement('section');
  el.className = 'sample ' + id + '-app';
  el.setAttribute('aria-label', apps[id].name);
  return el;
}
const album = [
  {
    name: '提顿山脉',
    file: './demo/teton.webp',
    author: 'Iburiedpaul',
    source: 'https://commons.wikimedia.org/wiki/File:Grand_Teton_National_Park.jpg',
    license: 'CC BY 2.0',
    terms: 'https://creativecommons.org/licenses/by/2.0/',
  },
  {
    name: '蓝色星球',
    file: './demo/earth.webp',
    author: 'NASA / Apollo 17',
    source: 'https://commons.wikimedia.org/wiki/File:The_Earth_seen_from_Apollo_17.jpg',
    license: '公共领域',
  },
];
export function makeGallery() {
  const el = sampleRoot('photos');
  let index = 0,
    zoom = false,
    startX;
  el.innerHTML = `<div class="sample-bar"><strong>相册</strong><span>风景与太空</span></div>
    <button class="photo-stage" aria-label="放大照片"><img alt=""></button>
    <div class="album-bar"><button data-move="-1" aria-label="上一张照片">‹</button><div><b></b><small></small></div><button data-move="1" aria-label="下一张照片">›</button><button class="photo-info" aria-expanded="false" aria-label="照片信息">ⓘ</button></div>
    <div class="photo-credit" hidden></div>`;
  const stage = el.querySelector('.photo-stage'),
    img = stage.querySelector('img'),
    info = el.querySelector('.photo-info'),
    credit = el.querySelector('.photo-credit');
  function draw() {
    const p = album[index];
    img.src = p.file;
    img.alt = p.name;
    stage.classList.toggle('zoom', zoom);
    stage.setAttribute('aria-label', zoom ? '缩小照片' : '放大照片');
    el.querySelector('.album-bar b').textContent = p.name;
    el.querySelector('.album-bar small').textContent = index + 1 + ' / ' + album.length;
    credit.innerHTML = `<a href="${p.source}" target="_blank" rel="noopener">${p.author} ↗</a> · ${p.terms ? '<a href="' + p.terms + '" target="_blank" rel="noopener">' + p.license + ' ↗</a>' : p.license}<br>网页使用缩放、压缩后的照片。`;
  }
  function move(delta) {
    index = (index + delta + album.length) % album.length;
    zoom = false;
    draw();
  }
  el.querySelectorAll('[data-move]').forEach(
    (b) => (b.onclick = () => move(Number(b.dataset.move)))
  );
  info.onclick = () => {
    credit.hidden = !credit.hidden;
    info.setAttribute('aria-expanded', String(!credit.hidden));
  };
  let swiped = false;
  stage.onpointerdown = (e) => {
    startX = e.clientX;
    swiped = false;
  };
  stage.onpointerup = (e) => {
    if (Math.abs(e.clientX - startX) > 30) {
      swiped = true;
      move(e.clientX < startX ? 1 : -1);
    }
  };
  stage.onclick = () => {
    if (!swiped) {
      zoom = !zoom;
      draw();
    }
    swiped = false;
  };
  el.onkeydown = (e) => {
    if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
      e.preventDefault();
      move(e.key === 'ArrowLeft' ? -1 : 1);
    }
  };
  draw();
  return { el };
}
export function makeNote() {
  const el = sampleRoot('notes');
  el.innerHTML = `<div class="sample-bar"><strong>便签</strong><span>本机草稿</span></div><div class="note-sheet">
    <input aria-label="便签标题" value="双屏笔记" maxlength="80">
    <textarea aria-label="便签正文" placeholder="在这里输入…"></textarea><small class="note-status"></small></div>`;
  const title = el.querySelector('input'),
    body = el.querySelector('textarea'),
    status = el.querySelector('small');
  const key = 'boxscreen.demo.note.v1';
  try {
    const saved = JSON.parse(localStorage.getItem(key));
    if (saved && typeof saved.title === 'string' && typeof saved.body === 'string') {
      title.value = saved.title;
      body.value = saved.body;
    }
  } catch {}
  function count(saved) {
    status.textContent =
      Array.from(body.value).length + ' 字' + (saved ? ' · 已保存在此浏览器' : '');
  }
  el.oninput = () => {
    let saved = false;
    try {
      localStorage.setItem(key, JSON.stringify({ title: title.value, body: body.value }));
      saved = true;
    } catch {}
    count(saved);
  };
  count(false);
  return { el };
}
export function makeCalculator() {
  const el = sampleRoot('calc');
  el.innerHTML =
    '<div class="sample-bar"><strong>计算器</strong></div><div class="calculator"><output aria-live="polite">0</output><div class="keys"></div></div>';
  const keys = [
    'AC',
    '±',
    '%',
    '÷',
    '7',
    '8',
    '9',
    '×',
    '4',
    '5',
    '6',
    '−',
    '1',
    '2',
    '3',
    '+',
    '0',
    '.',
    '⌫',
    '=',
  ];
  const pad = el.querySelector('.keys'),
    out = el.querySelector('output');
  keys.forEach((k) => {
    const b = document.createElement('button');
    b.textContent = k;
    b.dataset.key = k;
    pad.append(b);
  });
  let value = '0',
    operand = null,
    operator = null,
    fresh = true,
    lastOp = null,
    lastValue = null;
  const ops = {
    '+': (a, b) => a + b,
    '−': (a, b) => a - b,
    '×': (a, b) => a * b,
    '÷': (a, b) => (b === 0 ? NaN : a / b),
  };
  function result(op, a, b) {
    const n = ops[op](a, b);
    return Number.isFinite(n) ? String(Number(n.toPrecision(12))) : '错误';
  }
  function press(k) {
    if (k === 'AC' || value === '错误') {
      value = '0';
      operand = operator = lastOp = lastValue = null;
      fresh = true;
      if (k === 'AC') {
        out.value = value;
        return;
      }
    }
    if (/^[0-9.]$/.test(k)) {
      if (fresh) {
        value = '0';
        fresh = false;
      }
      if (k === '.') {
        if (!value.includes('.')) value += '.';
      } else if (value.length < 14) value = value === '0' ? k : value + k;
      lastOp = null;
    } else if (k === '⌫') {
      value = fresh ? '0' : value.slice(0, -1) || '0';
      if (value === '-') value = '0';
      fresh = false;
    } else if (k === '±' || k === '%') {
      value = String(k === '±' ? -Number(value) : Number(value) / 100);
      fresh = false;
    } else if (k in ops) {
      if (operator && !fresh) value = result(operator, operand, Number(value));
      operand = Number(value);
      operator = k;
      fresh = true;
      lastOp = null;
    } else if (k === '=') {
      if (operator) {
        lastOp = operator;
        lastValue = Number(value);
        value = result(operator, operand, lastValue);
        operator = null;
      } else if (lastOp) value = result(lastOp, Number(value), lastValue);
      fresh = true;
    }
    out.value = value;
  }
  pad.onclick = (e) => {
    const b = e.target.closest('button');
    if (b) press(b.dataset.key);
  };
  const aliases = { '*': '×', '/': '÷', '-': '−', Enter: '=', Backspace: '⌫', Delete: 'AC' };
  el.tabIndex = 0;
  el.onkeydown = (e) => {
    if (e.ctrlKey || e.metaKey || e.altKey) return;
    if (e.key === 'Enter' && e.target.tagName === 'BUTTON') return;
    const k = aliases[e.key] || e.key;
    if (keys.includes(k)) {
      e.preventDefault();
      press(k);
    }
  };
  return { el };
}
export function makeClock() {
  const el = sampleRoot('clock');
  el.innerHTML = `<div class="sample-bar"><strong>时钟</strong><span>秒表</span></div><div class="stopwatch"><output>00:00.0</output><div><button class="start">开始</button><button class="clear">重置</button></div></div>`;
  const out = el.querySelector('output'),
    start = el.querySelector('.start');
  let elapsed = 0,
    since = null,
    timer = null;
  function draw() {
    const t = elapsed + (since === null ? 0 : performance.now() - since);
    out.value =
      String(Math.floor(t / 60000)).padStart(2, '0') +
      ':' +
      String(Math.floor(t / 1000) % 60).padStart(2, '0') +
      '.' +
      (Math.floor(t / 100) % 10);
  }
  start.onclick = () => {
    if (since === null) {
      since = performance.now();
      timer = setInterval(draw, 100);
      start.textContent = '暂停';
    } else {
      elapsed += performance.now() - since;
      since = null;
      clearInterval(timer);
      start.textContent = '继续';
    }
    draw();
  };
  el.querySelector('.clear').onclick = () => {
    clearInterval(timer);
    elapsed = 0;
    since = null;
    start.textContent = '开始';
    draw();
  };
  return { el, dispose: () => clearInterval(timer) };
}
