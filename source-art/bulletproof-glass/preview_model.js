// NTM Doors preview workshop - bulletproof glass block (1 wide x 1 high x 1 deep).
// Preview space: 1 unit = 1 block, floor y = 0, front = +Z. 1 px = 1/16 block.
//
// Decorative 1x1x1 security-glass block: a black steel frame runs around all 12 cube
// edges (border width 0.0625 = 1 px on every face), with transparent wire-grid glass
// panes recessed 0.0625 behind the frame faces. The glass texture is a cool blue-green
// tinted sheet with an 8x8 welded square wire grid and light edge highlights.
//
// API (window.NTM.bulletproofGlass):
//   root / frame / glass groups, materials (frame, glass), dimensions

(() => {
  const N = window.NTM;
  if (!N) {
    console.error('NTM workshop API is missing.');
    return;
  }
  const THREE = N.THREE;

  // ---------------------------------------------------------------------------
  // Dimensions (blocks). Full block bounds: x/z -0.5..0.5, y 0..1.
  // ---------------------------------------------------------------------------
  const HALF = 0.5;
  const FRAME = 0.0625;          // 1 px black border width on every face
  const INNER = HALF - FRAME;    // 0.4375: inner glass cube half-width / y offsets
  const HEIGHT = 1.0;
  const PANE = INNER * 2;        // 0.875: glass opening between frame edges

  N.clearModel();
  N.setReference('off');
  N.renderer.localClippingEnabled = false;

  // ---------------------------------------------------------------------------
  // Materials
  // ---------------------------------------------------------------------------
  function makeNoiseTexture(rgb, variance, size = 64) {
    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = size;
    const ctx = canvas.getContext('2d');
    const image = ctx.createImageData(size, size);
    let state = 0x5ec1a11;
    const random = () => {
      state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
      return state / 4294967296;
    };
    for (let i = 0; i < size * size; i++) {
      const grain = Math.round((random() * 2 - 1) * variance);
      image.data[i * 4] = Math.max(0, Math.min(255, rgb[0] + grain));
      image.data[i * 4 + 1] = Math.max(0, Math.min(255, rgb[1] + grain));
      image.data[i * 4 + 2] = Math.max(0, Math.min(255, rgb[2] + grain));
      image.data[i * 4 + 3] = 255;
    }
    ctx.putImageData(image, 0, 0);
    const texture = new THREE.CanvasTexture(canvas);
    texture.wrapS = texture.wrapT = THREE.RepeatWrapping;
    texture.magFilter = THREE.NearestFilter;
    texture.minFilter = THREE.NearestFilter;
    texture.colorSpace = THREE.SRGBColorSpace;
    return texture;
  }

  // Black powder-coated steel frame, slightly cool and grainy so the bevels catch light
  // against the black scene.
  const frameMaterial = new THREE.MeshStandardMaterial({
    name: 'SecurityGlassFrame',
    color: 0xffffff,
    map: makeNoiseTexture([13, 15, 18], 2, 16),
    metalness: 0.1,
    roughness: 0.68
  });
  frameMaterial.envMapIntensity = 0.35;
  N.materials.SecurityGlassFrame = frameMaterial;

  function makeGlassTexture() {
    // Clean 64x64 glass: flat cool blue-green tint with only fine per-pixel grain, so no
    // blotches, gradients or glare marks repeat from block to block. The 8x8 wire grid sits
    // at cell starts (0, 8, ... 56) so the next block's 0 line is the shared seam line.
    const size = 64;
    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = size;
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, size, size);

    const image = ctx.createImageData(size, size);
    let state = 0x51a7c0de;
    const random = () => {
      state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
      return state / 4294967296;
    };
    for (let i = 0; i < size * size; i++) {
      const grain = Math.round((random() * 2 - 1) * 2.5);
      image.data[i * 4] = 104 + grain;
      image.data[i * 4 + 1] = 154 + grain;
      image.data[i * 4 + 2] = 164 + grain;
      image.data[i * 4 + 3] = Math.round(255 * (0.215 + (random() * 2 - 1) * 0.005));
    }
    ctx.putImageData(image, 0, 0);

    // Embedded welded square wire mesh: 8 x 8 cells across the pane, 1-pixel lines at
    // cell starts (0, 8, ... 56). Uniform opaque metallic colour at every crossing.
    const cells = 8;
    const step = size / cells;
    const positions = [];
    for (let i = 0; i < cells; i++) {
      positions.push(Math.round(i * step));
    }
    ctx.fillStyle = 'rgb(128, 158, 168)';
    for (const p of positions) {
      ctx.fillRect(p, 0, 1, size);
      ctx.fillRect(0, p, size, 1);
    }

    const texture = new THREE.CanvasTexture(canvas);
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.wrapS = texture.wrapT = THREE.ClampToEdgeWrapping;
    texture.magFilter = THREE.NearestFilter;
    texture.minFilter = THREE.LinearMipmapLinearFilter;
    texture.anisotropy = N.renderer.capabilities.getMaxAnisotropy();
    texture.needsUpdate = true;
    return texture;
  }

  const glassMaterial = new THREE.MeshPhysicalMaterial({
    name: 'SecurityGlass',
    map: makeGlassTexture(),
    color: 0xffffff,
    metalness: 0.0,
    roughness: 0.06,
    clearcoat: 1.0,
    clearcoatRoughness: 0.04,
    transparent: true,
    opacity: 1.0,
    depthWrite: false,
    side: THREE.DoubleSide
  });
  glassMaterial.envMapIntensity = 1.35;
  N.materials.SecurityGlass = glassMaterial;

  // ---------------------------------------------------------------------------
  // Model
  // ---------------------------------------------------------------------------
  const root = N.addGroup('BulletproofGlass', [0, 0, 0]);
  const frame = N.addGroup('Frame', [0, 0, 0]);
  const glass = N.addGroup('Glass', [0, 0, 0]);
  root.add(frame);
  root.add(glass);

  // 12 non-overlapping frame beams: 4 corner posts + 8 rails, forming a black border
  // around every cube face and leaving a 0.875 x 0.875 opening.
  const x0 = -HALF, x1 = HALF;
  const y0 = 0, y1 = HEIGHT;
  const z0 = -HALF, z1 = HALF;

  function frameBox(name, from, to) {
    return N.addBoxFromTo('Frame_' + name, from, to, frameMaterial, frame);
  }

  // Corner posts (full height).
  frameBox('Post_FrontLeft', [x0, y0, z1 - FRAME], [x0 + FRAME, y1, z1]);
  frameBox('Post_FrontRight', [x1 - FRAME, y0, z1 - FRAME], [x1, y1, z1]);
  frameBox('Post_BackLeft', [x0, y0, z0], [x0 + FRAME, y1, z0 + FRAME]);
  frameBox('Post_BackRight', [x1 - FRAME, y0, z0], [x1, y1, z0 + FRAME]);

  // Front/back top and bottom rails (between the posts).
  frameBox('Rail_TopFront', [x0 + FRAME, y1 - FRAME, z1 - FRAME], [x1 - FRAME, y1, z1]);
  frameBox('Rail_BottomFront', [x0 + FRAME, y0, z1 - FRAME], [x1 - FRAME, y0 + FRAME, z1]);
  frameBox('Rail_TopBack', [x0 + FRAME, y1 - FRAME, z0], [x1 - FRAME, y1, z0 + FRAME]);
  frameBox('Rail_BottomBack', [x0 + FRAME, y0, z0], [x1 - FRAME, y0 + FRAME, z0 + FRAME]);

  // Left/right top and bottom rails (between the posts, along Z).
  frameBox('Rail_TopLeft', [x0, y1 - FRAME, z0 + FRAME], [x0 + FRAME, y1, z1 - FRAME]);
  frameBox('Rail_BottomLeft', [x0, y0, z0 + FRAME], [x0 + FRAME, y0 + FRAME, z1 - FRAME]);
  frameBox('Rail_TopRight', [x1 - FRAME, y1 - FRAME, z0 + FRAME], [x1, y1, z1 - FRAME]);
  frameBox('Rail_BottomRight', [x1 - FRAME, y0, z0 + FRAME], [x1, y0 + FRAME, z1 - FRAME]);

  // Six glass panes form the inner 0.875-block cube: front/back, left/right and top/bottom.
  // The frame hides the pane edges; the panes are double-sided and do not write depth so
  // the far panes and frame stay visible through the glass.
  const paneGeometry = new THREE.PlaneGeometry(PANE, PANE);
  const panes = [
    { name: 'Glass_Front', position: [0, 0.5, INNER], rotation: [0, 0, 0] },
    { name: 'Glass_Back', position: [0, 0.5, -INNER], rotation: [0, Math.PI, 0] },
    { name: 'Glass_Left', position: [-INNER, 0.5, 0], rotation: [0, -Math.PI / 2, 0] },
    { name: 'Glass_Right', position: [INNER, 0.5, 0], rotation: [0, Math.PI / 2, 0] },
    { name: 'Glass_Top', position: [0, 1 - FRAME, 0], rotation: [-Math.PI / 2, 0, 0] },
    { name: 'Glass_Bottom', position: [0, FRAME, 0], rotation: [Math.PI / 2, 0, 0] }
  ];
  for (const pane of panes) {
    const mesh = new THREE.Mesh(paneGeometry, glassMaterial);
    mesh.name = pane.name;
    mesh.position.set(pane.position[0], pane.position[1], pane.position[2]);
    mesh.rotation.set(pane.rotation[0], pane.rotation[1], pane.rotation[2]);
    mesh.castShadow = false;
    mesh.receiveShadow = false;
    mesh.renderOrder = 2;
    glass.add(mesh);
  }

  const api = {
    root,
    frame,
    glass,
    materials: { frame: frameMaterial, glass: glassMaterial },
    frameWidth: FRAME,
    paneSize: PANE
  };
  N.bulletproofGlass = api;
  N.securityGlass = api;

  N.updateStats();

  // Frame the 1x1x1 block for review.
  N.controls.minDistance = 0.5;
  N.controls.maxDistance = 16;
  N.camera.position.set(1.75, 1.45, 2.65);
  N.controls.target.set(0, 0.5, 0);
  N.controls.update();
})();
