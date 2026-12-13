// Preview a two-way swap while the pointer is held. All hit boxes stay at the
// original slot positions, even while the displaced tile is animating.
export function tileEditor(grid, toggle, hint) {
  const name = (tile) => tile.dataset.action || tile.id;
  let order = [...grid.children],
    editing = false,
    press = null,
    selected = null,
    ignoreClick = false;
  try {
    const saved = JSON.parse(localStorage.getItem('boxscreen.demo.tiles.v1'));
    const byName = new Map(order.map((b) => [name(b), b]));
    if (
      Array.isArray(saved) &&
      saved.length === order.length &&
      new Set(saved).size === order.length &&
      saved.every((k) => byName.has(k))
    ) {
      order = saved.map((k) => byName.get(k));
      grid.append(...order);
    }
  } catch {}
  function save() {
    grid.append(...order);
    for (const b of order) b.style.order = '';
    try {
      localStorage.setItem('boxscreen.demo.tiles.v1', JSON.stringify(order.map(name)));
    } catch {}
  }
  function swapFrom(before, a, b, hiddenTile) {
    const last = new Map(before.map((tile) => [tile, tile.getBoundingClientRect()]));
    order = before.slice();
    [order[a], order[b]] = [order[b], order[a]];
    for (const [i, tile] of order.entries()) {
      tile.getAnimations().forEach((animation) => animation.cancel());
      tile.style.order = i;
    }
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    for (const tile of order) {
      if (tile === hiddenTile || !tile.animate) continue;
      const old = last.get(tile),
        now = tile.getBoundingClientRect();
      if (Math.abs(old.x - now.x) + Math.abs(old.y - now.y) > 1) {
        tile.animate(
          [
            { transform: `translate(${old.x - now.x}px,${old.y - now.y}px)` },
            { transform: 'none' },
          ],
          { duration: 190, easing: 'ease-out' }
        );
      }
    }
  }
  function deselect() {
    selected?.classList.remove('tile-selected');
    selected = null;
  }
  function endDrag(commit) {
    if (!press) return;
    if (press.ghost) {
      if (!commit) swapFrom(press.before, press.start, press.start, press.tile);
      press.ghost.remove();
      press.tile.style.visibility = '';
      save();
    }
    press = null;
  }
  function setEditing(on) {
    endDrag(false);
    deselect();
    editing = on;
    grid.classList.toggle('editing', on);
    hint.hidden = !on;
    toggle.textContent = on ? '完成' : '定制';
    toggle.setAttribute('aria-pressed', String(on));
  }
  toggle.onclick = () => setEditing(!editing);
  grid.addEventListener('pointerdown', (e) => {
    const tile = e.target.closest('button');
    if (!editing || !tile || e.button !== 0 || press) return;
    ignoreClick = false;
    press = {
      id: e.pointerId,
      tile,
      start: order.indexOf(tile),
      target: order.indexOf(tile),
      before: order.slice(),
      boxes: order.map((b) => b.getBoundingClientRect()),
      x: e.clientX,
      y: e.clientY,
    };
    grid.setPointerCapture(e.pointerId);
  });
  grid.addEventListener('pointermove', (e) => {
    if (!press || e.pointerId !== press.id) return;
    const dx = e.clientX - press.x,
      dy = e.clientY - press.y;
    if (!press.ghost && Math.hypot(dx, dy) < 5) return;
    if (!press.ghost) {
      deselect();
      const rect = press.boxes[press.start],
        base = grid.getBoundingClientRect(),
        ghost = press.tile.cloneNode(true);
      ghost.removeAttribute('id');
      ghost.removeAttribute('data-action');
      ghost.tabIndex = -1;
      ghost.setAttribute('aria-hidden', 'true');
      ghost.className = 'tile-ghost';
      Object.assign(ghost.style, {
        left: rect.left - base.left + 'px',
        top: rect.top - base.top + 'px',
        width: rect.width + 'px',
        height: rect.height + 'px',
      });
      grid.append(ghost);
      press.ghost = ghost;
      press.tile.style.visibility = 'hidden';
    }
    press.ghost.style.transform = `translate(${dx}px,${dy}px)`;
    const hit = press.boxes.findIndex(
      (r) =>
        e.clientX >= r.left && e.clientX <= r.right && e.clientY >= r.top && e.clientY <= r.bottom
    );
    if (hit !== press.target) {
      press.target = hit;
      swapFrom(press.before, press.start, hit < 0 ? press.start : hit, press.tile);
    }
  });
  grid.addEventListener('pointerup', (e) => {
    if (!press || e.pointerId !== press.id) return;
    ignoreClick = !!press.ghost;
    if (!press.ghost) pick(press.tile);
    endDrag(true);
  });
  grid.addEventListener('lostpointercapture', () => endDrag(false));
  function pick(tile) {
    if (selected && tile !== selected) {
      swapFrom(order, order.indexOf(selected), order.indexOf(tile));
      save();
      deselect();
    } else if (selected) deselect();
    else {
      selected = tile;
      tile.classList.add('tile-selected');
    }
  }
  grid.addEventListener(
    'click',
    (e) => {
      if (!editing) return;
      e.preventDefault();
      e.stopImmediatePropagation();
      const tile = e.target.closest('button');
      if (!ignoreClick && e.detail === 0 && tile) pick(tile);
      ignoreClick = false;
    },
    true
  );
  return {
    close: () => {
      if (editing) setEditing(false);
    },
  };
}
