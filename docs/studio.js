import {
  apps,
  samples,
  icon,
  appIcon,
  appButton,
  makeGallery,
  makeNote,
  makeCalculator,
  makeClock,
} from './demo/apps.js';
import { tileEditor } from './demo/tiles.js';

const $ = (id) => document.getElementById(id);
const phone = $('phone-screen'),
  screen = $('screen'),
  shell = $('monitor-shell'),
  panes = $('panes'),
  handle = $('handle');
const state = {
  front: null,
  recents: [],
  pair: null,
  inSplit: false,
  portrait: false,
  route: false,
  settings: false,
  editing: false,
  favorites: new Set(),
  touch: new Map(),
  dpi: { landscape: 300, portrait: 300 },
};
const tasks = new Map();
const tiles = tileEditor(document.querySelector('.tile-grid'), $('edit-tiles'), $('tile-hint'));
const small = matchMedia('(max-width:670px)'),
  reduced = matchMedia('(prefers-reduced-motion:reduce)');
let shade = 'closed',
  hoverTimer,
  leaveTimer,
  rotationAnimation,
  focusedPane = 0;
const active = () => state.inSplit || state.front !== null;
const densityKey = () => (state.portrait ? 'portrait' : 'landscape');
const focusedApp = () =>
  state.inSplit ? state.pair.slots[focusedPane] || state.pair.slots.find(Boolean) : state.front;
const orderedApps = () =>
  [...samples].sort((a, b) => Number(state.favorites.has(b)) - Number(state.favorites.has(a)));
function tip(message) {
  if ($('tip').textContent !== message) $('tip').textContent = message;
}
function scrollDevice(id) {
  if (small.matches)
    $(id).scrollIntoView({ block: 'center', behavior: reduced.matches ? 'instant' : 'smooth' });
}
function remember(id) {
  state.recents = [id, ...state.recents.filter((x) => x !== id)];
}
function forget(id) {
  tasks.get(id)?.dispose?.();
  tasks.delete(id);
  state.recents = state.recents.filter((x) => x !== id);
}
function getTask(id) {
  if (!tasks.has(id)) {
    const builders = {
      photos: makeGallery,
      notes: makeNote,
      calc: makeCalculator,
      clock: makeClock,
      host: externalController,
    };
    tasks.set(id, builders[id]());
  }
  return tasks.get(id).el;
}
function externalController() {
  const el = document.createElement('section');
  el.className = 'sample host-app';
  el.setAttribute('aria-label', 'BoxScreen');
  el.innerHTML = `<div class="sample-bar"><strong>BoxScreen</strong></div><div class="external-home"><h3>外接显示器与控制</h3>
    <div class="host-controls"><button data-action="rotate">横/竖屏</button><button data-action="split">分屏</button><button data-wake-phone>返回手机控制端</button></div>
    <h3>可启动的应用</h3><div class="app-grid">${orderedApps().map(appButton).join('')}</div></div>`;
  el.querySelector('[data-wake-phone]').onclick = () => {
    wakePhone();
    scrollDevice('phone-device');
  };
  return { el };
}
function showPhoneApps() {
  const query = $('search').value.toLocaleLowerCase().trim();
  const list = orderedApps().filter((id) =>
    (apps[id].name + ' ' + apps[id].package).toLocaleLowerCase().includes(query)
  );
  const grid = $('phone-apps');
  grid.innerHTML = list.map(appButton).join('') || '<p class="no-results">没有匹配的应用</p>';
  $('app-count').textContent = list.length;
  if (state.editing)
    grid.querySelectorAll('[data-app]').forEach((b) => {
      const chosen = state.favorites.has(b.dataset.app);
      b.setAttribute('aria-pressed', String(chosen));
      b.insertAdjacentHTML(
        'beforeend',
        '<span class="fav-mark" aria-hidden="true">' + (chosen ? '★' : '☆') + '</span>'
      );
    });
  $('favorites').textContent = state.editing ? '完成' : '编辑收藏';
  $('favorites').setAttribute('aria-pressed', String(state.editing));
  $('panel-apps').innerHTML = orderedApps().map(appButton).join('');
  const external = tasks.get('host')?.el.querySelector('.app-grid');
  if (external) external.innerHTML = orderedApps().map(appButton).join('');
}
function changeSettings(open) {
  state.settings = open;
  $('phone-title').textContent = open ? '设置' : 'BoxScreen';
  $('phone-settings').hidden = open;
  $('phone-back').hidden = !open;
  $('phone-home').hidden = open;
  $('settings-page').hidden = !open;
}
function wakePhone() {
  $('wake').hidden = true;
  $('phone-home').inert = false;
  $('settings-page').inert = false;
  phone.querySelector('.phone-title').inert = false;
  $('phone-caption').textContent = '点选应用';
}
function sleepPhone() {
  $('wake').hidden = false;
  $('phone-home').inert = true;
  $('settings-page').inert = true;
  phone.querySelector('.phone-title').inert = true;
  $('phone-caption').textContent = '轻点唤醒';
}
function setShade(next) {
  clearTimeout(hoverTimer);
  hoverTimer = null;
  clearTimeout(leaveTimer);
  shade = active() && state.route ? next : 'closed';
  if (shade !== 'panel') tiles.close();
  $('shade').hidden = shade === 'closed';
  $('panel').hidden = shade !== 'panel';
  $('pull').setAttribute('aria-expanded', String(shade === 'panel'));
  $('top-edge').setAttribute('aria-expanded', String(shade === 'panel'));
}
function putRatio(ratio) {
  panes.style.setProperty('--ratio', ratio * 100 + '%');
  screen.style.setProperty('--ratio', ratio * 100 + '%');
  handle.setAttribute(
    'aria-label',
    `分屏滑块，第一栏 ${Math.round(ratio * 100)}%，点击交换、拖动调整、长按管理`
  );
}
function density(value = state.dpi[densityKey()]) {
  state.dpi[densityKey()] = value;
  $('phone-dpi').value = value;
  $('panel-dpi').value = value;
  document.querySelectorAll('.dpi-value').forEach((el) => (el.value = value));
  screen.style.setProperty('--dpi-scale', String(value / 300));
}
function drawRecents() {
  const pair = state.pair;
  $('recents').innerHTML =
    state.recents
      .map(
        (id) =>
          `<button data-app="${id}" aria-label="切换到${apps[id].name}" title="${apps[id].name}">${appIcon(id)}</button>`
      )
      .join('') +
    (pair?.slots.every(Boolean)
      ? `<button data-restore-pair aria-label="恢复分屏组合" title="恢复分屏组合"><span class="pair-icon">${pair.slots.map(appIcon).join('')}</span></button>`
      : '');
}
function syncControls() {
  const running = active(),
    pair = state.pair;
  const layout = state.portrait ? '竖屏' : '横屏';
  $('monitor-caption').textContent = (state.portrait ? '9:16 ' : '16:9 ') + layout;
  $('display-spec').textContent = (state.portrait ? '1440 × 2560' : '2560 × 1440') + ' @ 60 Hz';
  $('phone-home').querySelector('[data-action="rotate"]').textContent =
    layout + ' · 切换' + (state.portrait ? '横屏' : '竖屏');
  $('mouse-route').textContent = state.route ? '鼠标已开' : '开启鼠标';
  $('mouse-route').setAttribute('aria-pressed', String(state.route));
  $('stop').disabled = !running;
  const caption = state.inSplit
    ? pair.slots.map((id) => (id ? apps[id].name : '选择应用')).join(' / ')
    : running
      ? apps[state.front].name
      : '等待打开应用';
  $('output-status').textContent = '外接屏已连接 · ' + caption;
  $('standby').hidden = running;
  panes.hidden = !running;
  $('top-edge').hidden = !running || !state.route;
  $('resume-route').hidden = !running || state.route;
  panes.inert = !state.route;
  handle.hidden = !state.inSplit || !state.route;
  const touch = state.touch.get(focusedApp()) !== false;
  $('input-mode').innerHTML =
    icon(touch ? 'touch' : 'mouse') + '<span>' + (touch ? '触摸模式' : '鼠标模式') + '</span>';
  $('input-mode').setAttribute('aria-pressed', String(touch));
  $('panel').querySelector('[data-action="split"] span').textContent = state.inSplit
    ? '退出分屏'
    : '分屏';
  for (const b of screen.querySelectorAll('.host-controls [data-action="split"]'))
    b.textContent = state.inSplit ? '退出分屏' : '分屏';
}
function drawPanes() {
  panes.replaceChildren();
  panes.classList.toggle('split', state.inSplit);
  const ids = state.inSplit ? state.pair.slots : state.front ? [state.front] : [];
  ids.forEach((id, side) => {
    const pane = document.createElement('div');
    pane.className = 'pane';
    pane.dataset.side = String(side);
    pane.onpointerdown = () => {
      focusedPane = side;
    };
    pane.onfocusin = () => {
      focusedPane = side;
    };
    panes.append(pane);
    if (id) pane.append(getTask(id));
    else {
      const choices = orderedApps().filter((x) => !ids.includes(x));
      pane.innerHTML = `<div class="picker"><h3>选择分屏应用</h3><div class="picker-apps">${choices.map(appButton).join('')}</div><button class="picker-cancel" data-action="expand">退出分屏</button></div>`;
    }
  });
  if (state.inSplit) putRatio(state.pair.ratio);
}
function refresh() {
  setShade('closed');
  $('split-menu').hidden = true;
  handle.classList.remove('near');
  drawPanes();
  drawRecents();
  syncControls();
}
function activate(id, source) {
  if (!apps[id]) return;
  if (state.pair && (state.pair.slots.includes(id) || state.pair.slots.includes(null)))
    state.pair = null;
  state.inSplit = false;
  state.front = id;
  focusedPane = 0;
  remember(id);
  if (source === 'phone' || !state.route) state.route = true;
  if (source === 'phone' && $('auto-black').checked) sleepPhone();
  refresh();
  tip('正在运行' + apps[id].name + '。移到外接屏上沿，下拉或点击短线可打开快捷面板。');
  if (source === 'phone') scrollDevice('monitor-device');
}
function beginSplit() {
  if (!active()) return;
  if (state.inSplit) {
    expandPane(focusedPane);
    return;
  }
  state.pair = { slots: [state.front, null], ratio: 0.5 };
  state.front = null;
  state.inSplit = true;
  focusedPane = 0;
  refresh();
  tip('在空栏里点选第二个应用。');
}
function fillPane(id, side) {
  if (!state.inSplit || state.pair.slots[1 - side] === id) return;
  state.pair.slots[side] = id;
  focusedPane = side;
  remember(id);
  refresh();
  tip('靠近分界处约五分之一位置的滑块，拖动调宽，单击交换，长按管理。');
}
function restorePair() {
  if (!state.pair?.slots.every(Boolean)) return;
  state.inSplit = true;
  state.front = null;
  focusedPane = 0;
  refresh();
  tip('已恢复分屏组合。');
}
function expandPane(side) {
  if (!state.inSplit) return;
  const id = state.pair.slots[side] || state.pair.slots[1 - side];
  state.pair = null;
  state.inSplit = false;
  state.front = id;
  if (id) remember(id);
  refresh();
  tip('已返回单应用。可以从上沿的快捷条切换最近任务。');
}
function swapPanes() {
  if (!state.inSplit) return;
  state.pair.slots.reverse();
  focusedPane = 1 - focusedPane;
  refresh();
  tip('已交换两个分栏的位置。');
}
function stopOutput() {
  for (const id of [...tasks.keys()]) forget(id);
  state.front = null;
  state.pair = null;
  state.inSplit = false;
  state.recents = [];
  state.route = false;
  focusedPane = 0;
  wakePhone();
  refresh();
  tip('输出已停止。在手机上点选应用可以重新启动。');
}
function closeForeground() {
  if (!active()) return;
  if (state.inSplit) {
    state.pair.slots.filter(Boolean).forEach(forget);
    state.inSplit = false;
    state.pair = null;
  } else {
    forget(state.front);
    state.front = null;
    if (state.pair?.slots.every(Boolean)) {
      restorePair();
      return;
    }
  }
  state.front = state.recents[0] || null;
  if (!state.front) {
    stopOutput();
    return;
  }
  refresh();
  tip('已切换到' + apps[state.front].name + '。');
}
function rotateDisplay() {
  rotationAnimation?.cancel();
  const before = shell.getBoundingClientRect();
  state.portrait = !state.portrait;
  shell.classList.toggle('portrait', state.portrait);
  $('monitor-slot').classList.toggle('vertical', state.portrait);
  density();
  syncControls();
  setShade('closed');
  $('split-menu').hidden = true;
  if (!reduced.matches && shell.animate) {
    const after = shell.getBoundingClientRect();
    const angle = state.portrait ? -90 : 90;
    const dx = before.left - after.left + (before.width - after.width) / 2;
    const dy = before.top - after.top + (before.height - after.height) / 2;
    rotationAnimation = shell.animate(
      [
        {
          transform: `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) rotate(${angle}deg) scale(${before.height / after.width},${before.width / after.height})`,
        },
        { transform: 'translate(-50%,-50%) rotate(0deg) scale(1)' },
      ],
      { duration: 460, easing: 'cubic-bezier(.2,.75,.25,1)' }
    );
    screen.animate([{ opacity: 0.06 }, { opacity: 0.12, offset: 0.4 }, { opacity: 1 }], {
      duration: 460,
    });
  }
  tip(
    state.portrait ? '外接屏已转为竖屏，分屏应用上下排列。' : '外接屏已转为横屏，分屏应用左右排列。'
  );
}
function setRouting(enabled) {
  if (!active()) {
    tip('先从手机选择一个应用，启动输出后会自动开启鼠标。');
    return;
  }
  state.route = enabled;
  if (!enabled) wakePhone();
  setShade('closed');
  $('split-menu').hidden = true;
  syncControls();
  tip(enabled ? '鼠标已转发到外接屏。' : '鼠标已返回手机控制端。');
}
$('phone-settings').onclick = () => changeSettings(true);
$('phone-back').onclick = () => changeSettings(false);
$('auto-black').onchange = () =>
  tip($('auto-black').checked ? '启动示例应用时，手机将自动黑屏。' : '手机将保留控制界面。');
$('dark-mode').onchange = (e) => {
  phone.classList.toggle('dark', e.target.checked);
  screen.classList.toggle('dark', e.target.checked);
};
$('phone-apps').onclick = (e) => {
  const b = e.target.closest('[data-app]');
  if (!b) return;
  const id = b.dataset.app;
  if (state.editing) {
    if (state.favorites.has(id)) state.favorites.delete(id);
    else state.favorites.add(id);
    showPhoneApps();
  } else activate(id, 'phone');
};
$('favorites').onclick = () => {
  state.editing = !state.editing;
  showPhoneApps();
};
$('search').oninput = showPhoneApps;
$('mouse-route').onclick = () => setRouting(!state.route);
$('resume-route').onclick = () => setRouting(true);
$('blackout').onclick = () => {
  sleepPhone();
  tip('手机已黑屏，轻点手机可唤醒。');
};
$('wake').onclick = () => {
  wakePhone();
  tip('手机已唤醒，可以继续选择应用或切换外接屏方向。');
};
$('stop').onclick = stopOutput;
for (const slider of [$('phone-dpi'), $('panel-dpi')])
  slider.oninput = (e) => density(Number(e.target.value));
$('input-mode').onclick = () => {
  const id = focusedApp();
  state.touch.set(id, state.touch.get(id) === false);
  syncControls();
  tip(
    apps[id].name +
      ' · ' +
      (state.touch.get(id) ? '触摸模式，右键返回。' : '鼠标模式，按键由应用处理。')
  );
};
$('panel-host').onclick = () => activate('host', 'panel');
$('close-task').onclick = closeForeground;
document.addEventListener('click', (e) => {
  const action = e.target.closest('[data-action]')?.dataset.action;
  if (action === 'rotate') rotateDisplay();
  if (action === 'split') beginSplit();
  if (action === 'expand') expandPane(focusedPane);
});
screen.addEventListener('click', (e) => {
  if (e.target.closest('[data-restore-pair]')) {
    restorePair();
    return;
  }
  const b = e.target.closest('[data-app]');
  if (!b) return;
  const picker = b.closest('.picker');
  if (picker) fillPane(b.dataset.app, Number(picker.closest('.pane').dataset.side));
  else activate(b.dataset.app, 'monitor');
});
function requestShade() {
  setShade('panel');
  syncControls();
}
function toggleShade() {
  if (shade === 'panel') setShade('closed');
  else requestShade();
}
$('top-edge').onclick = requestShade;
$('pull').onclick = toggleShade;
screen.addEventListener('pointermove', (e) => {
  if (!active() || !state.route) return;
  const bounds = screen.getBoundingClientRect(),
    y = e.clientY - bounds.top;
  if (e.pointerType === 'mouse' && e.buttons === 0) {
    if (shade === 'closed' && y >= 0 && y <= 10 && hoverTimer == null) {
      hoverTimer = setTimeout(() => {
        if ($('split-menu').hidden) setShade('bar');
      }, 100);
    } else if (y > 10) {
      clearTimeout(hoverTimer);
      hoverTimer = null;
    }
    if (shade === 'bar' && y > $('shade').offsetHeight + 5) setShade('closed');
  }
  if (state.inSplit) {
    const r = handle.getBoundingClientRect();
    handle.classList.toggle(
      'near',
      e.clientX >= r.left - 14 &&
        e.clientX <= r.right + 14 &&
        e.clientY >= r.top - 10 &&
        e.clientY <= r.bottom + 10
    );
  }
});
screen.addEventListener('pointerenter', () => clearTimeout(leaveTimer));
screen.addEventListener('pointerleave', (e) => {
  clearTimeout(hoverTimer);
  hoverTimer = null;
  handle.classList.remove('near');
  if (e.pointerType === 'mouse' && !e.buttons)
    leaveTimer = setTimeout(() => setShade('closed'), 120);
});
screen.addEventListener(
  'pointerdown',
  (e) => {
    if (shade !== 'closed' && !e.target.closest('#shade,#top-edge')) setShade('closed');
  },
  true
);
let pullStart = null,
  swallowPullClick = false;
function bindPull(el) {
  el.addEventListener('pointerdown', (e) => {
    if (e.button !== 0 || e.target.closest('#recents button,#close-task')) return;
    pullStart = { id: e.pointerId, y: e.clientY };
    swallowPullClick = false;
    clearTimeout(hoverTimer);
    hoverTimer = null;
    const grip = e.target.closest('button') || el;
    grip.setPointerCapture(e.pointerId);
  });
  el.addEventListener('pointermove', (e) => {
    if (!pullStart || e.pointerId !== pullStart.id) return;
    const dy = e.clientY - pullStart.y;
    if (dy > 12 && shade !== 'panel') {
      requestShade();
      swallowPullClick = true;
    }
    if (dy < -12 && shade === 'panel') {
      setShade('closed');
      swallowPullClick = true;
    }
  });
  el.addEventListener('pointerup', () => {
    pullStart = null;
  });
  el.addEventListener('pointercancel', () => {
    pullStart = null;
    swallowPullClick = false;
  });
  el.addEventListener(
    'click',
    (e) => {
      if (swallowPullClick) {
        swallowPullClick = false;
        e.stopImmediatePropagation();
        return;
      }
      if (el === $('recent-bar') && !e.target.closest('button')) toggleShade();
    },
    true
  );
}
bindPull($('top-edge'));
bindPull($('recent-bar'));
// A horizontal drag out of the original task icon chooses the corresponding pane.
for (const strip of [$('recents'), $('panel-apps')]) {
  let grab = null,
    consumed = false;
  function clear() {
    grab = null;
    delete screen.dataset.drop;
  }
  strip.addEventListener('pointerdown', (e) => {
    const tile = e.target.closest('[data-app]');
    if (e.button !== 0 || !tile) return;
    consumed = false;
    grab = {
      tile,
      id: e.pointerId,
      x: e.clientX,
      y: e.clientY,
      rect: tile.getBoundingClientRect(),
    };
    tile.setPointerCapture(e.pointerId);
  });
  function destination(e) {
    if (!grab) return null;
    const r = grab.rect;
    if (e.clientY < r.top || e.clientY > r.bottom || Math.abs(e.clientX - grab.x) < 6) return null;
    return e.clientX < r.left ? 0 : e.clientX > r.right ? 1 : null;
  }
  strip.addEventListener('pointermove', (e) => {
    if (!grab || e.pointerId !== grab.id) return;
    const side = destination(e);
    if (side === null) delete screen.dataset.drop;
    else screen.dataset.drop = String(side);
  });
  strip.addEventListener('pointerup', (e) => {
    if (!grab || e.pointerId !== grab.id) return;
    const side = destination(e),
      id = grab.tile.dataset.app;
    consumed = Math.hypot(e.clientX - grab.x, e.clientY - grab.y) > 6;
    clear();
    if (side === null) return;
    if (!state.inSplit) {
      state.pair = { slots: [null, null], ratio: 0.5 };
      if (state.front !== id) state.pair.slots[1 - side] = state.front;
    } else if (state.pair.slots[1 - side] === id)
      state.pair.slots[1 - side] = state.pair.slots[side];
    state.pair.slots[side] = id;
    state.front = null;
    state.inSplit = true;
    focusedPane = side;
    remember(id);
    refresh();
    tip('已将' + apps[id].name + '放入分栏。');
  });
  strip.addEventListener('lostpointercapture', clear);
  strip.addEventListener(
    'click',
    (e) => {
      if (consumed) {
        e.stopImmediatePropagation();
        consumed = false;
      }
    },
    true
  );
}

function back() {
  if (!$('split-menu').hidden) {
    $('split-menu').hidden = true;
    return;
  }
  if (shade !== 'closed') {
    setShade('closed');
    return;
  }
  if (state.inSplit) expandPane(focusedPane);
  else closeForeground();
}
screen.addEventListener('contextmenu', (e) => {
  if (e.target === handle || e.target.closest('textarea,input')) return;
  if (state.route && state.touch.get(focusedApp()) !== false) {
    e.preventDefault();
    back();
  }
});
screen.addEventListener('auxclick', (e) => {
  if (e.button === 1 && state.route && state.touch.get(focusedApp()) !== false) {
    e.preventDefault();
    requestShade();
  }
});
document.addEventListener('keydown', (e) => {
  if (e.key !== 'Escape') return;
  if (!$('split-menu').hidden) $('split-menu').hidden = true;
  else if (shade !== 'closed') setShade('closed');
  else if (state.settings) changeSettings(false);
  else if (!$('wake').hidden) wakePhone();
});
function showSplitMenu() {
  if (!state.inSplit) return;
  const menu = $('split-menu');
  menu.hidden = false;
  menu.innerHTML = state.pair.slots
    .map(
      (id, i) =>
        `<div><b>${state.portrait ? ['上栏', '下栏'][i] : ['左栏', '右栏'][i]} · ${id ? apps[id].name : '空栏'}</b>${id ? ['最小化', '最大化', '关闭'].map((name, j) => '<button data-side="' + i + '" data-pane-action="' + j + '">' + name + '</button>').join('') : ''}</div>`
    )
    .join('');
}
$('split-menu').onclick = (e) => {
  const b = e.target.closest('[data-pane-action]');
  $('split-menu').hidden = true;
  if (!b || !state.inSplit) return;
  const side = Number(b.dataset.side),
    id = state.pair.slots[side],
    op = b.dataset.paneAction;
  if (op === '1') {
    expandPane(side);
    return;
  }
  if (op === '2') forget(id);
  state.pair.slots[side] = null;
  if (state.pair.slots.every((x) => x === null)) {
    state.pair = null;
    state.inSplit = false;
    state.front = state.recents[0] || null;
    if (!state.front) {
      stopOutput();
      return;
    }
  } else focusedPane = 1 - side;
  refresh();
};
let drag = null,
  holdTimer;
function clampSplit(value) {
  const length = Math.max(screen.clientWidth, screen.clientHeight);
  const cross = Math.min(screen.clientWidth, screen.clientHeight);
  if (length <= 1 || cross <= 0) return 0.5;
  // Keep the APK's 20:9 minimum pane size, rounded to whole display pixels.
  const limit = Math.min(0.5, Math.round((cross * 9) / 20) / length);
  return Math.max(limit, Math.min(1 - limit, value));
}
handle.addEventListener('pointerdown', (e) => {
  if (e.button !== 0 || !state.inSplit) return;
  e.preventDefault();
  handle.setPointerCapture(e.pointerId);
  drag = {
    id: e.pointerId,
    x: e.clientX,
    y: e.clientY,
    ratio: state.pair.ratio,
    moved: false,
    held: false,
  };
  holdTimer = setTimeout(() => {
    if (drag) {
      drag.held = true;
      showSplitMenu();
    }
  }, 500);
});
handle.addEventListener('pointermove', (e) => {
  if (!drag || drag.id !== e.pointerId || drag.held || !state.inSplit) return;
  const delta = state.portrait ? e.clientY - drag.y : e.clientX - drag.x;
  if (!drag.moved && Math.abs(delta) < 4) return;
  clearTimeout(holdTimer);
  drag.moved = true;
  const r = screen.getBoundingClientRect();
  putRatio(clampSplit(drag.ratio + delta / (state.portrait ? r.height : r.width)));
});
handle.addEventListener('pointerup', (e) => {
  if (!drag || drag.id !== e.pointerId) return;
  clearTimeout(holdTimer);
  const d = drag;
  drag = null;
  if (!state.inSplit || d.held) return;
  if (d.moved) state.pair.ratio = parseFloat(panes.style.getPropertyValue('--ratio')) / 100;
  else swapPanes();
});
handle.addEventListener('lostpointercapture', () => {
  clearTimeout(holdTimer);
  if (drag && state.inSplit) putRatio(state.pair.ratio);
  drag = null;
});
handle.onclick = (e) => {
  if (e.detail === 0) swapPanes();
};
handle.oncontextmenu = (e) => {
  e.preventDefault();
  showSplitMenu();
};
handle.onkeydown = (e) => {
  if (!state.inSplit) return;
  const delta = { ArrowLeft: -0.025, ArrowUp: -0.025, ArrowRight: 0.025, ArrowDown: 0.025 }[e.key];
  if (delta) {
    e.preventDefault();
    state.pair.ratio = clampSplit(state.pair.ratio + delta);
    putRatio(state.pair.ratio);
  }
  if (e.key === 'ContextMenu' || (e.key === 'F10' && e.shiftKey)) {
    e.preventDefault();
    showSplitMenu();
  }
};
function clock() {
  const time = new Date();
  document.querySelector('.local-time').textContent = time.toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });
}
clock();
setInterval(clock, 30000);
new ResizeObserver(() => {
  const shorter = Math.min(screen.clientWidth, screen.clientHeight);
  screen.style.setProperty('--app-unit', Math.max(10, Math.min(16, shorter / 23)) + 'px');
  if (state.inSplit) {
    state.pair.ratio = clampSplit(state.pair.ratio);
    putRatio(state.pair.ratio);
  }
}).observe(screen);
showPhoneApps();
density();
refresh();
// The device materials are decorative; the two screens work before WebGL loads.
import('./demo/hardware.js').then((m) => m.finishDevices($('phone-shell'), shell)).catch(() => {});
