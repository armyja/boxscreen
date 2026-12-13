import * as T from '../vendor/three-0.187.0.js';

// A fixed front elevation keeps the HTML screens and their input coordinates aligned.
// The two rigid bodies only need one render; the monitor and its face pivot together.
function machinedSurface() {
  const w = 256,
    h = 128,
    data = new Uint8Array(w * h * 4);
  let seed = 1307;
  function noise() {
    seed = (Math.imul(1664525, seed) + 1013904223) >>> 0;
    return seed / 4294967296;
  }
  for (let y = 0; y < h; y++) {
    const row = 101 + noise() * 66;
    for (let x = 0; x < w; x++) {
      const n = Math.round(row + 13 * (noise() - 0.5) + 7 * Math.sin(x / 32 + y));
      const offset = (y * w + x) * 4;
      data.set([n, n, n, 255], offset);
    }
  }
  const texture = new T.DataTexture(data, w, h);
  texture.wrapS = texture.wrapT = T.RepeatWrapping;
  texture.repeat.set(0.011, 0.09);
  texture.magFilter = T.LinearFilter;
  texture.minFilter = T.LinearMipmapLinearFilter;
  texture.generateMipmaps = true;
  texture.needsUpdate = true;
  return texture;
}
function softboxes() {
  const faces = Array.from({ length: 6 }, (_, side) => {
    const canvas = document.createElement('canvas');
    canvas.width = 128;
    canvas.height = 128;
    const ctx = canvas.getContext('2d');
    const gradient = ctx.createLinearGradient(0, 0, 0, 128);
    gradient.addColorStop(0, '#e2e4da');
    gradient.addColorStop(0.45, '#788480');
    gradient.addColorStop(0.56, '#242d2c');
    gradient.addColorStop(1, '#58625c');
    ctx.fillStyle = gradient;
    ctx.fillRect(0, 0, 128, 128);
    ctx.fillStyle = '#fffdf0';
    ctx.fillRect(9 + ((side * 17) % 56), 8, side % 2 ? 24 : 12, 94);
    ctx.fillStyle = '#b9c9ce';
    ctx.fillRect(94, 18, 5, 79);
    return canvas;
  });
  const env = new T.CubeTexture(faces);
  env.colorSpace = T.SRGBColorSpace;
  env.needsUpdate = true;
  return env;
}
function roundedPlate(w, h, r, bevel, mat) {
  const x = -w / 2,
    y = -h / 2,
    s = new T.Shape();
  s.moveTo(x + r, y);
  s.lineTo(x + w - r, y);
  s.quadraticCurveTo(x + w, y, x + w, y + r);
  s.lineTo(x + w, y + h - r);
  s.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  s.lineTo(x + r, y + h);
  s.quadraticCurveTo(x, y + h, x, y + h - r);
  s.lineTo(x, y + r);
  s.quadraticCurveTo(x, y, x + r, y);
  s.closePath();
  const geo = new T.ExtrudeGeometry(s, {
    depth: 0.6,
    curveSegments: 12,
    bevelEnabled: true,
    bevelSize: bevel,
    bevelThickness: bevel,
    bevelSegments: 4,
  });
  return new T.Mesh(geo, mat);
}
export function finishDevices(phone, monitor) {
  const canvas = document.createElement('canvas');
  const options = { antialias: true, alpha: true, powerPreference: 'low-power' };
  const context = canvas.getContext('webgl2', options);
  if (!context) return;
  const renderer = new T.WebGLRenderer({ canvas, context, ...options });
  const grain = machinedSurface(),
    env = softboxes();
  const metal = (color, reflectivity, shininess) =>
    new T.MeshPhongMaterial({
      color,
      shininess,
      specular: 0x9da7a0,
      specularMap: grain,
      bumpMap: grain,
      bumpScale: 0.018,
      envMap: env,
      combine: T.MixOperation,
      reflectivity,
    });
  const alloy = metal(0x7a857d, 0.56, 90),
    steel = metal(0x3c403e, 0.18, 50),
    lip = metal(0x151817, 0.09, 70);
  const gasket = new T.MeshLambertMaterial({ color: 0x101312 });
  const lamp = new T.DirectionalLight(0xfffaf0, 2.1);
  lamp.position.set(-30, 65, 60);
  const fill = new T.DirectionalLight(0xd3e1f6, 1);
  fill.position.set(70, -12, 40);
  const scene = new T.Scene();
  scene.add(lamp, fill, new T.HemisphereLight(0xf6f3eb, 0x53625b, 1));
  renderer.setClearColor(0x000000, 0);
  const geometries = [];
  function paint(shell, phoneBody) {
    const w = phoneBody ? 90 : 160,
      h = phoneBody ? 193 : 90,
      r = phoneBody ? 11 : 1.15;
    const unit = phoneBody ? 5 : 8;
    const camera = new T.OrthographicCamera(-w / 2, w / 2, h / 2, -h / 2, 0.1, 60);
    camera.position.z = 30;
    const body = new T.Group();
    function layer(width, height, radius, b, mat, z) {
      const mesh = roundedPlate(width, height, radius, b, mat);
      mesh.position.z = z;
      body.add(mesh);
      geometries.push(mesh.geometry);
    }
    layer(w - 1.6, h - 1.6, r, 0.76, phoneBody ? alloy : steel, 0);
    layer(w - (phoneBody ? 3.1 : 1.4), h - (phoneBody ? 3.1 : 1.4), r * 0.93, 0.28, lip, 1.1);
    layer(w - (phoneBody ? 4.6 : 2.1), h - (phoneBody ? 4.4 : 2), r * 0.84, 0.16, gasket, 1.85);
    scene.add(body);
    renderer.setSize(w * unit, h * unit, false);
    renderer.render(scene, camera);
    const target = shell.querySelector('.hardware');
    target.width = w * unit;
    target.height = h * unit;
    target.getContext('2d').drawImage(renderer.domElement, 0, 0);
    scene.remove(body);
  }
  try {
    paint(phone, true);
    paint(monitor, false);
  } finally {
    geometries.forEach((g) => g.dispose());
    [alloy, steel, lip, gasket].forEach((m) => m.dispose());
    grain.dispose();
    env.dispose();
    renderer.dispose();
    renderer.forceContextLoss();
  }
}
