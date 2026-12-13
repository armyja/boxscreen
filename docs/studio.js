import * as T from './vendor/three-0.187.0.js';

const stage = document.querySelector('#stage');
const renderer = createRenderer();
if (renderer) start(renderer);

function createRenderer() {
  try {
    return new T.WebGLRenderer({ antialias: true, powerPreference: 'low-power' });
  } catch {
    return null; // Keep the illustrated guide on devices without WebGL.
  }
}

function start(renderer) {
  const scene = new T.Scene();
  scene.background = new T.Color(0xdbe4d7);
  const camera = new T.OrthographicCamera(-5, 5, 3, -3, .1, 100);
  const focus = new T.Vector3(-.1, 1.72, .2);
  let angle = .26;
  let mode = 'video';
  const ratio = document.querySelector('#ratio');
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = T.PCFSoftShadowMap;
  scene.add(new T.HemisphereLight(0xffffff, 0x63776e, 2.1));
  const light = new T.DirectionalLight(0xfff1db, 3);
  light.position.set(-4, 8, 5);
  light.castShadow = true;
  light.shadow.mapSize.set(1024, 1024);
  light.shadow.normalBias = .025;
  scene.add(light);

  function box(parent, size, position, color) {
    const mesh = new T.Mesh(new T.BoxGeometry(...size), new T.MeshStandardMaterial({ color, roughness: .42, metalness: .28 }));
    mesh.position.set(...position);
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    parent.add(mesh);
    return mesh;
  }

  function screen(parent, width, height, depth, pixelsX, pixelsY) {
    const canvas = document.createElement('canvas');
    canvas.width = pixelsX;
    canvas.height = pixelsY;
    const texture = new T.CanvasTexture(canvas);
    texture.colorSpace = T.SRGBColorSpace;
    const panel = new T.Mesh(new T.PlaneGeometry(width, height), new T.MeshBasicMaterial({ map: texture }));
    panel.position.z = depth;
    parent.add(panel);
    return { ctx: canvas.getContext('2d'), texture };
  }

  box(scene, [200, .08, 200], [0, -.06, 0], 0xc1cdbf);
  box(scene, [1.9, .09, 1], [.35, .045, 0], 0x68736f);
  box(scene, [.36, 1.2, .18], [.35, .65, -.12], 0x586662);
  const monitor = new T.Group();
  monitor.position.set(.35, 2.1, 0);
  scene.add(monitor);
  box(monitor, [4.94, 2.84, .17], [0, 0, 0], 0x1c2322);
  const large = screen(monitor, 4.8, 2.7, .09, 960, 540);
  const phone = new T.Group();
  phone.position.set(-2.55, .84, 1.02);
  phone.rotation.set(-.17, .32, -.08);
  scene.add(phone);
  box(phone, [.85, 1.64, .1], [0, 0, 0], 0x38443f);
  const small = screen(phone, .77, 1.53, .054, 300, 600);
  const cable = new T.CatmullRomCurve3([
    new T.Vector3(-2.51, .04, 1.13), new T.Vector3(-2.16, .032, 1.62),
    new T.Vector3(-1.3, .032, 1.4), new T.Vector3(-.94, .04, .05),
    new T.Vector3(-.57, .28, -.18), new T.Vector3(-.57, .9, -.19)
  ]);
  scene.add(new T.Mesh(new T.TubeGeometry(cable, 48, .025, 8, false), new T.MeshStandardMaterial({color:0x394c43})));

  function title(ctx, value, x, y, size, color) {
    ctx.fillStyle = color;
    ctx.font = '600 ' + size + 'px system-ui, sans-serif';
    ctx.fillText(value, x, y);
  }
  function landscape(ctx, w) {
    const sky = ctx.createLinearGradient(0, 0, 0, 540);
    sky.addColorStop(0, '#505785');
    sky.addColorStop(.75, '#fdba8b');
    ctx.fillStyle = sky;
    ctx.fillRect(0, 0, w, 540);
    ctx.fillStyle = '#ffdda2';
    ctx.beginPath();
    ctx.arc(w * .68, 183, 56, 0, 2 * Math.PI);
    ctx.fill();
    ['#8b8298', '#585e79', '#324f58', '#203c40'].forEach((color, layer) => {
      ctx.beginPath();
      ctx.moveTo(0, 540);
      for (let x = 0; x <= w + 2; x += 2) {
        const t = x / w;
        ctx.lineTo(x, 275 + layer * 52 + Math.sin(t * 8 + layer * 2) * 37 + Math.cos(t * 17 + layer) * 12);
      }
      ctx.lineTo(w, 540);
      ctx.fillStyle = color;
      ctx.fill();
    });
    title(ctx, '山间日落', 26, 475, 32, '#ffffff');
    ctx.fillStyle = '#97a7a3';
    ctx.fillRect(26, 504, w - 52, 4);
    ctx.fillStyle = '#ecefc7';
    ctx.fillRect(26, 504, (w - 52) * .35, 4);
  }
  function notes(ctx, x, w) {
    ctx.fillStyle = '#f8f3e5';
    ctx.fillRect(x, 0, w, 540);
    title(ctx, '我的笔记', x + 22, 66, 24, '#586b59');
    title(ctx, '周末出行', x + 22, 155, 42, '#233e34');
    ['带上相机', '下载地图', '记录沿途风景'].forEach((line, i) => {
      title(ctx, '□  ' + line, x + 22, 238 + i * 69, 25, '#425349');
    });
  }
  function update() {
    const width = mode === 'split' ? Math.round(960 * ratio.value / 100) : 960;
    if (mode !== 'notes') landscape(large.ctx, width);
    if (mode !== 'video') notes(large.ctx, mode === 'split' ? width : 0, mode === 'split' ? 960 - width : 960);
    if (mode === 'split') {
      large.ctx.fillStyle = '#27392f';
      large.ctx.fillRect(width - 3, 0, 6, 540);
      large.ctx.fillStyle = '#efefdb';
      large.ctx.fillRect(width - 2, 78, 4, 38);
    }
    const ctx = small.ctx;
    ctx.fillStyle = '#e7eee5';
    ctx.fillRect(0, 0, 300, 600);
    title(ctx, 'BoxScreen', 18, 80, 44, '#18382e');
    title(ctx, '外接屏已连接', 18, 145, 27, '#476452');
    ['视频', '笔记', '分屏'].forEach((label, i) => {
      ctx.fillStyle = ['video', 'notes', 'split'][i] === mode ? '#b8d998' : '#fafbf4';
      ctx.fillRect(14, 204 + 92 * i, 272, 77);
      title(ctx, label, 34, 253 + 92 * i, 32, '#253e32');
    });
    large.texture.needsUpdate = small.texture.needsUpdate = true;
    document.querySelector('output').textContent = ratio.value + '%';
    render();
  }
  function render() {
    const w = stage.clientWidth, h = stage.clientHeight;
    const aspect = w / h;
    const halfHeight = Math.max(2.23, 3.6 / aspect);
    camera.left = -halfHeight * aspect;
    camera.right = halfHeight * aspect;
    camera.top = halfHeight;
    camera.bottom = -halfHeight;
    camera.position.set(focus.x + Math.sin(angle) * 9, 3.8, focus.z + Math.cos(angle) * 9);
    camera.lookAt(focus);
    camera.updateProjectionMatrix();
    renderer.render(scene, camera);
  }
  const canvas = renderer.domElement;
  stage.append(canvas);
  stage.querySelector('img').hidden = true;
  stage.querySelector('img').style.display = 'none';
  document.querySelector('#controls').hidden = false;
  document.querySelector('#hint').textContent = '3D 示意 · 左右拖动旋转视角';
  document.querySelectorAll('[data-mode]').forEach(button => button.onclick = () => {
    mode = button.dataset.mode;
    for (const item of document.querySelectorAll('[data-mode]')) item.setAttribute('aria-pressed', String(item === button));
    document.querySelector('#slider-group').hidden = mode !== 'split';
    update();
  });
  ratio.oninput = update;
  document.querySelector('#reset').onclick = () => { angle = .26; render(); };
  let lastX;
  canvas.onpointerdown = e => { canvas.setPointerCapture(e.pointerId); lastX = e.clientX; };
  canvas.onpointermove = e => {
    if (!canvas.hasPointerCapture(e.pointerId)) return;
    angle = T.MathUtils.clamp(angle - (e.clientX - lastX) * .007, -1, 1);
    lastX = e.clientX;
    render();
  };
  new ResizeObserver(() => { renderer.setSize(stage.clientWidth, stage.clientHeight, false); render(); }).observe(stage);
  update();
}
