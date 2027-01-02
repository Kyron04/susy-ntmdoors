// NTM Doors preview workshop - Facility Door template (1 wide x 2 high, front = +Z).
// Preview space: 1 unit = 1 block, floor y = 0, front = +Z. 1 px = 1/16 block.
//
// Single-leaf version of the white hospital double doors from the corridor reference:
// a warm off-white painted leaf in a brushed stainless steel frame with a stepped inner
// lip and dark rubber gasket reveal, a brushed steel kick plate on both faces, and a narrow
// vertical clear glass vision panel set toward the latch side. All textures are 16x16
// pixels, tiled at 16 px per block.
//
// Geometry: every part is built from outward axis-aligned quads; faces buried in flush
// contacts or hidden behind another part are omitted and quads are merged per material and
// group. 8 meshes / 104 quads = 208 triangles / 416 vertices (the closed-box version was
// 30 meshes / 350 triangles / 700 vertices). Floor-line bottoms stay closed.
//
// API (window.NTM.facilityDoor):
//   setOpen(0..1) / open() / close() / toggle()   swing the leaf toward +Z around the left hinge
//   frame / leaf groups, value, isOpen, openAngle
// Press O to toggle. First template to refine.

(() => {
  const N = window.NTM;
  if (!N) {
    console.error('NTM workshop API is missing.');
    return;
  }
  const THREE = N.THREE;

  // ---------------------------------------------------------------------------
  // 16x16 procedural textures and materials
  // ---------------------------------------------------------------------------
  function seededRandom(seed) {
    let state = seed >>> 0;
    return () => {
      state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
      return state / 4294967296;
    };
  }

  function makeTexture(name, draw, options = {}) {
    const canvas = document.createElement('canvas');
    canvas.width = 16;
    canvas.height = 16;
    const ctx = canvas.getContext('2d');
    const image = ctx.createImageData(16, 16);
    draw(image.data);
    ctx.putImageData(image, 0, 0);
    const texture = new THREE.CanvasTexture(canvas);
    texture.name = name;
    texture.wrapS = texture.wrapT = options.clamp ? THREE.ClampToEdgeWrapping : THREE.RepeatWrapping;
    texture.magFilter = THREE.NearestFilter;
    texture.minFilter = THREE.NearestFilter;
    texture.colorSpace = THREE.SRGBColorSpace;
    return texture;
  }

  function clampByte(value) {
    return Math.max(0, Math.min(255, Math.round(value)));
  }

  // Warm off-white painted steel leaf (the default Facility Door finish): subtle grain and faint
  // vertical brush variation. The runtime door keeps this as skin 0 and cycles seven alternate
  // leaf atlases painted in the Roller Curtin colours (grey-blue, red, yellow, blue, green,
  // black, orange); the preview shows the default finish.
  function paintPixels(data) {
    const random = seededRandom(0x40a17e1);
    const columns = [];
    for (let x = 0; x < 16; x++) columns.push(Math.round((random() * 2 - 1) * 1.4));
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        const i = (y * 16 + x) * 4;
        const grain = Math.round((random() * 2 - 1) * 1.8) + columns[x];
        data[i] = clampByte(245 + grain);
        data[i + 1] = clampByte(242 + grain);
        data[i + 2] = clampByte(233 + grain);
        data[i + 3] = 255;
      }
    }
  }

  // Kick plate: smooth saddle noise with no row bands or overt lines (seed 0x5ee1a11, +/-3).
  function kickPixels(data) {
    const random = seededRandom(0x5ee1a11);
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        const i = (y * 16 + x) * 4;
        const delta = Math.floor((random() * 2 - 1) * 3 + 0.5);
        data[i] = clampByte(186 + delta);
        data[i + 1] = clampByte(190 + delta);
        data[i + 2] = clampByte(195 + delta);
        data[i + 3] = 255;
      }
    }
  }

  // Satin brushed stainless for the casing and inner lip.
  function steelPixels(base) {
    return (data) => {
      const random = seededRandom(0x57ee1 + base);
      for (let i = 0; i < 16 * 16; i++) {
        const grain = Math.round((random() * 2 - 1) * 3.2) + ((i % 16) === 0 ? 2 : 0);
        data[i * 4] = clampByte(base + grain);
        data[i * 4 + 1] = clampByte(base + 4 + grain);
        data[i * 4 + 2] = clampByte(base + 8 + grain);
        data[i * 4 + 3] = 255;
      }
    };
  }

  function rubberPixels(data) {
    const random = seededRandom(0x2abbe12);
    for (let i = 0; i < 16 * 16; i++) {
      const grain = Math.round((random() * 2 - 1) * 3);
      data[i * 4] = clampByte(33 + grain);
      data[i * 4 + 1] = clampByte(35 + grain);
      data[i * 4 + 2] = clampByte(38 + grain);
      data[i * 4 + 3] = 255;
    }
  }

  // Uniform clear glass pane: transparent field with opaque pale side columns only (RGBA,
  // 16x16). The model adds thin top and bottom rim strips sampled from the left opaque column,
  // pane width / 16 tall, so all four rims have the same world thickness and mirror cleanly.
  function glassPixels(data) {
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        const i = (y * 16 + x) * 4;
        data[i] = 182;
        data[i + 1] = 208;
        data[i + 2] = 222;
        data[i + 3] = (x === 0 || x === 15) ? 255 : 0;
      }
    }
  }

  function addMaterial(key, name, options) {
    const material = new THREE.MeshStandardMaterial({
      color: 0xffffff,
      ...options
    });
    material.name = name;
    material.envMapIntensity = options.envMapIntensity ?? 0.8;
    N.materials[key] = material;
    return material;
  }

  const M = {
    paint: addMaterial('HospDoorPaint', 'HospDoorPaint', {
      map: makeTexture('HospDoorPaint', paintPixels),
      metalness: 0.0,
      roughness: 0.42,
      envMapIntensity: 0.65
    }),
    frame: addMaterial('HospSteelFrame', 'HospSteelFrame', {
      map: makeTexture('HospSteelFrame', steelPixels(174)),
      metalness: 0.66,
      roughness: 0.33,
      envMapIntensity: 1.4
    }),
    lip: addMaterial('HospSteelLip', 'HospSteelLip', {
      map: makeTexture('HospSteelLip', steelPixels(196)),
      metalness: 0.72,
      roughness: 0.25,
      envMapIntensity: 1.45
    }),
    kick: addMaterial('HospSteelKick', 'HospSteelKick', {
      map: makeTexture('HospSteelKick', kickPixels),
      metalness: 0.68,
      roughness: 0.27,
      envMapIntensity: 1.4
    }),
    trim: addMaterial('HospSteelTrim', 'HospSteelTrim', {
      map: makeTexture('HospSteelTrim', steelPixels(168)),
      metalness: 0.72,
      roughness: 0.27,
      envMapIntensity: 1.4
    }),
    rubber: addMaterial('HospRubber', 'HospRubber', {
      map: makeTexture('HospRubber', rubberPixels),
      metalness: 0.0,
      roughness: 0.82,
      envMapIntensity: 0.35
    })
  };
  M.glass = new THREE.MeshPhysicalMaterial({
    name: 'HospGlass',
    map: makeTexture('HospGlass', glassPixels, { clamp: true }),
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
  M.glass.envMapIntensity = 1.35;
  N.materials.HospGlass = M.glass;

  // ---------------------------------------------------------------------------
  // Model layout (assembly coordinates, blocks)
  // ---------------------------------------------------------------------------
  N.clearModel();
  N.setReference('off');
  N.renderer.localClippingEnabled = false;

  const HALF = 0.5;
  const DOOR_TOP = 2.0;
  const FRAME_W = 0.075;           // outer stainless casing width on the jambs
  const HEAD_H = 0.085;            // outer stainless head height
  const CASING_INNER_X = HALF - FRAME_W;      // 0.425
  const CASING_INNER_Y = DOOR_TOP - HEAD_H;   // 1.915
  const CASING_DEPTH = 0.085;
  const LIP_W = 0.015;             // stepped inner stainless lip, proud of the casing face
  const LIP_PROUD = 0.010;
  const LIP_DEPTH = CASING_DEPTH + LIP_PROUD; // 0.095, proud on both faces
  const OPENING_X = CASING_INNER_X - LIP_W;   // 0.410
  const OPENING_Y = CASING_INNER_Y - LIP_W;   // 1.900
  const GASKET_W = 0.009;
  const GASKET_Z = 0.032;
  const LEAF_X0 = -OPENING_X + GASKET_W;      // -0.401
  const LEAF_X1 = OPENING_X - GASKET_W;       // 0.401
  const LEAF_Y0 = 0.010;
  const LEAF_Y1 = OPENING_Y - GASKET_W;       // 1.891
  const LEAF_Z = 0.024;                       // leaf half thickness (0.048 total)
  const KICK_Y0 = 0.020;
  const KICK_Y1 = 0.338;
  const KICK_Z = 0.031;                       // kick plate front face (proud of leaf)
  const KICK_INSET = 0.004;
  const KICK_LIP = 0.008;                     // folded top edge height
  const KICK_LIP_Z = KICK_Z + 0.002;
  // Vision panel, offset toward the latch (right) side as on the reference doors.
  const WIN_X0 = 0.125;
  const WIN_X1 = 0.260;
  const WIN_Y0 = 1.055;
  const WIN_Y1 = 1.660;
  const WIN_GASKET = 0.006;
  const WIN_TRIM = 0.014;
  const TRIM_Z = LEAF_Z + 0.006;
  const TRIM_X0 = WIN_X0 - WIN_TRIM;
  const TRIM_X1 = WIN_X1 + WIN_TRIM;
  const TRIM_Y0 = WIN_Y0 - WIN_TRIM;
  const TRIM_Y1 = WIN_Y1 + WIN_TRIM;
  const GASKET_IN = 0.028;
  const GX0 = WIN_X0 + WIN_GASKET;
  const GX1 = WIN_X1 - WIN_GASKET;
  const GY0 = WIN_Y0 + WIN_GASKET;
  const GY1 = WIN_Y1 - WIN_GASKET;

  // ---------------------------------------------------------------------------
  // Visible-face geometry helpers
  // Each face is one axis-aligned quad listed counter-clockwise as seen from outside, so
  // the computed vertex normal points outward.
  // ---------------------------------------------------------------------------
  const face = {
    z(x0, x1, y0, y1, z, sign) {
      return sign > 0
        ? [[x0, y0, z], [x1, y0, z], [x1, y1, z], [x0, y1, z]]
        : [[x1, y0, z], [x0, y0, z], [x0, y1, z], [x1, y1, z]];
    },
    x(x, y0, y1, z0, z1, sign) {
      return sign > 0
        ? [[x, y0, z1], [x, y0, z0], [x, y1, z0], [x, y1, z1]]
        : [[x, y0, z0], [x, y0, z1], [x, y1, z1], [x, y1, z0]];
    },
    y(y, x0, x1, z0, z1, sign) {
      return sign > 0
        ? [[x0, y, z1], [x1, y, z1], [x1, y, z0], [x0, y, z0]]
        : [[x0, y, z0], [x1, y, z0], [x1, y, z1], [x0, y, z1]];
    }
  };

  // Builds one indexed mesh from axis-aligned quads (4 vertices + 2 triangles per face).
  // Tiled materials get model-space UVs (16 px = 1 block) computed from each face's normal;
  // the glass passes explicit 0..1 UVs. xOffset moves leaf geometry into its hinge-local frame.
  function addFaces(parent, name, mat, quads, options = {}) {
    const xOffset = options.xOffset || 0;
    const positions = new Float32Array(quads.length * 12);
    const normals = new Float32Array(quads.length * 12);
    const uvs = new Float32Array(quads.length * 8);
    const indices = new Uint16Array(quads.length * 6);
    quads.forEach((quad, q) => {
      const p0 = quad[0];
      const p1 = quad[1];
      const p3 = quad[3];
      const ax = p1[0] - p0[0];
      const ay = p1[1] - p0[1];
      const az = p1[2] - p0[2];
      const bx = p3[0] - p0[0];
      const by = p3[1] - p0[1];
      const bz = p3[2] - p0[2];
      let nx = ay * bz - az * by;
      let ny = az * bx - ax * bz;
      let nz = ax * by - ay * bx;
      const length = Math.hypot(nx, ny, nz) || 1;
      nx /= length;
      ny /= length;
      nz /= length;
      const absX = Math.abs(nx);
      const absY = Math.abs(ny);
      const absZ = Math.abs(nz);
      for (let i = 0; i < 4; i++) {
        const px = quad[i][0] + xOffset;
        const py = quad[i][1];
        const pz = quad[i][2];
        const base = q * 12 + i * 3;
        positions[base] = px;
        positions[base + 1] = py;
        positions[base + 2] = pz;
        normals[base] = nx;
        normals[base + 1] = ny;
        normals[base + 2] = nz;
        let u;
        let v;
        if (options.uvs) {
          u = options.uvs[i][0];
          v = options.uvs[i][1];
        } else if (absZ >= absX && absZ >= absY) {
          u = px;
          v = py;
        } else if (absX >= absY) {
          u = pz;
          v = py;
        } else {
          u = px;
          v = pz;
        }
        const uvBase = q * 8 + i * 2;
        uvs[uvBase] = u;
        uvs[uvBase + 1] = v;
      }
      const baseVertex = q * 4;
      indices.set([baseVertex, baseVertex + 1, baseVertex + 2,
        baseVertex, baseVertex + 2, baseVertex + 3], q * 6);
    });
    const geometry = new THREE.BufferGeometry();
    geometry.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    geometry.setAttribute('normal', new THREE.BufferAttribute(normals, 3));
    geometry.setAttribute('uv', new THREE.BufferAttribute(uvs, 2));
    geometry.setIndex(new THREE.BufferAttribute(indices, 1));
    const mesh = new THREE.Mesh(geometry, mat);
    mesh.name = name;
    mesh.castShadow = !options.glass;
    mesh.receiveShadow = !options.glass;
    if (options.glass) mesh.renderOrder = 2;
    parent.add(mesh);
    N.updateStats();
    return mesh;
  }

  const frame = N.addGroup('Frame', [0, 0, 0]);
  const HINGE_X = LEAF_X0;
  const leaf = N.addGroup('Leaf', [HINGE_X, 0, 0]);

  // ---------------------------------------------------------------------------
  // Frame: stainless casing, stepped inner lip and dark rubber gasket
  // ---------------------------------------------------------------------------
  const casingQuads = [];
  // Left jamb (x -0.5..-0.425, y 0..1.915, z +-0.085): inner side and top are covered by the
  // lip and head. Right jamb mirrors it.
  casingQuads.push(
    face.z(-HALF, -CASING_INNER_X, 0, CASING_INNER_Y, CASING_DEPTH, 1),
    face.z(-HALF, -CASING_INNER_X, 0, CASING_INNER_Y, -CASING_DEPTH, -1),
    face.x(-HALF, 0, CASING_INNER_Y, -CASING_DEPTH, CASING_DEPTH, -1),
    face.y(0, -HALF, -CASING_INNER_X, -CASING_DEPTH, CASING_DEPTH, -1),
    face.z(CASING_INNER_X, HALF, 0, CASING_INNER_Y, CASING_DEPTH, 1),
    face.z(CASING_INNER_X, HALF, 0, CASING_INNER_Y, -CASING_DEPTH, -1),
    face.x(HALF, 0, CASING_INNER_Y, -CASING_DEPTH, CASING_DEPTH, 1),
    face.y(0, CASING_INNER_X, HALF, -CASING_DEPTH, CASING_DEPTH, -1)
  );
  // Head (x -0.5..0.5, y 1.915..2.0): its bottom sits on the lip and both jamb tops.
  casingQuads.push(
    face.z(-HALF, HALF, CASING_INNER_Y, DOOR_TOP, CASING_DEPTH, 1),
    face.z(-HALF, HALF, CASING_INNER_Y, DOOR_TOP, -CASING_DEPTH, -1),
    face.y(DOOR_TOP, -HALF, HALF, -CASING_DEPTH, CASING_DEPTH, 1),
    face.x(-HALF, CASING_INNER_Y, DOOR_TOP, -CASING_DEPTH, CASING_DEPTH, -1),
    face.x(HALF, CASING_INNER_Y, DOOR_TOP, -CASING_DEPTH, CASING_DEPTH, 1)
  );

  const lipQuads = [];
  // Inner lip jambs (x +-0.410..0.425, y 0..1.900, z +-0.095): front, back, opening return,
  // exposed outer step and floor bottom. The head (y 1.900..1.915) sits across the top.
  lipQuads.push(
    face.z(-CASING_INNER_X, -OPENING_X, 0, OPENING_Y, LIP_DEPTH, 1),
    face.z(-CASING_INNER_X, -OPENING_X, 0, OPENING_Y, -LIP_DEPTH, -1),
    face.x(-OPENING_X, 0, OPENING_Y, -LIP_DEPTH, LIP_DEPTH, 1),
    face.x(-CASING_INNER_X, 0, OPENING_Y, -LIP_DEPTH, LIP_DEPTH, -1),
    face.y(0, -CASING_INNER_X, -OPENING_X, -LIP_DEPTH, LIP_DEPTH, -1)
  );
  lipQuads.push(
    face.z(OPENING_X, CASING_INNER_X, 0, OPENING_Y, LIP_DEPTH, 1),
    face.z(OPENING_X, CASING_INNER_X, 0, OPENING_Y, -LIP_DEPTH, -1),
    face.x(OPENING_X, 0, OPENING_Y, -LIP_DEPTH, LIP_DEPTH, -1),
    face.x(CASING_INNER_X, 0, OPENING_Y, -LIP_DEPTH, LIP_DEPTH, 1),
    face.y(0, OPENING_X, CASING_INNER_X, -LIP_DEPTH, LIP_DEPTH, -1)
  );
  lipQuads.push(
    face.z(-CASING_INNER_X, CASING_INNER_X, OPENING_Y, CASING_INNER_Y, LIP_DEPTH, 1),
    face.z(-CASING_INNER_X, CASING_INNER_X, OPENING_Y, CASING_INNER_Y, -LIP_DEPTH, -1),
    face.y(OPENING_Y, -CASING_INNER_X, CASING_INNER_X, -LIP_DEPTH, LIP_DEPTH, -1),
    face.x(-CASING_INNER_X, OPENING_Y, CASING_INNER_Y, -LIP_DEPTH, LIP_DEPTH, -1),
    face.x(CASING_INNER_X, OPENING_Y, CASING_INNER_Y, -LIP_DEPTH, LIP_DEPTH, 1)
  );

  const frameGasketQuads = [];
  // Dark rubber gasket lining the gap around the leaf: verticals run to the leaf top
  // (y 1.891), the head spans the full opening width above them.
  frameGasketQuads.push(
    face.z(-OPENING_X, LEAF_X0, 0, LEAF_Y1, GASKET_Z, 1),
    face.z(-OPENING_X, LEAF_X0, 0, LEAF_Y1, -GASKET_Z, -1),
    face.x(LEAF_X0, 0, LEAF_Y1, -GASKET_Z, GASKET_Z, 1),
    face.y(0, -OPENING_X, LEAF_X0, -GASKET_Z, GASKET_Z, -1),
    face.z(LEAF_X1, OPENING_X, 0, LEAF_Y1, GASKET_Z, 1),
    face.z(LEAF_X1, OPENING_X, 0, LEAF_Y1, -GASKET_Z, -1),
    face.x(LEAF_X1, 0, LEAF_Y1, -GASKET_Z, GASKET_Z, -1),
    face.y(0, LEAF_X1, OPENING_X, -GASKET_Z, GASKET_Z, -1),
    face.z(-OPENING_X, OPENING_X, LEAF_Y1, OPENING_Y, GASKET_Z, 1),
    face.z(-OPENING_X, OPENING_X, LEAF_Y1, OPENING_Y, -GASKET_Z, -1),
    face.y(LEAF_Y1, -OPENING_X, OPENING_X, -GASKET_Z, GASKET_Z, -1)
  );

  // ---------------------------------------------------------------------------
  // Leaf (hinged on the left edge, swings toward +Z)
  // ---------------------------------------------------------------------------
  const whiteQuads = [];
  // Front and back painted faces around the rectangular vision-panel cut (4 strips each),
  // plus the four outer rim faces exposed when the door swings open.
  for (let side = 0; side < 2; side++) {
    const sign = side === 0 ? 1 : -1;
    const z = sign * LEAF_Z;
    whiteQuads.push(
      face.z(LEAF_X0, WIN_X0, LEAF_Y0, LEAF_Y1, z, sign),
      face.z(WIN_X1, LEAF_X1, LEAF_Y0, LEAF_Y1, z, sign),
      face.z(WIN_X0, WIN_X1, LEAF_Y0, WIN_Y0, z, sign),
      face.z(WIN_X0, WIN_X1, WIN_Y1, LEAF_Y1, z, sign)
    );
  }
  whiteQuads.push(
    face.x(LEAF_X0, LEAF_Y0, LEAF_Y1, -LEAF_Z, LEAF_Z, -1),
    face.x(LEAF_X1, LEAF_Y0, LEAF_Y1, -LEAF_Z, LEAF_Z, 1),
    face.y(LEAF_Y1, LEAF_X0, LEAF_X1, -LEAF_Z, LEAF_Z, 1),
    face.y(LEAF_Y0, LEAF_X0, LEAF_X1, -LEAF_Z, LEAF_Z, -1)
  );

  // Brushed stainless kick plates on both leaf faces: the face, left/right/bottom returns;
  // the top return is covered by the folded top lip.
  const KICK_X0 = LEAF_X0 + KICK_INSET;
  const KICK_X1 = LEAF_X1 - KICK_INSET;
  const kickQuads = [];
  for (let side = 0; side < 2; side++) {
    const sign = side === 0 ? 1 : -1;
    const zFace = sign * KICK_Z;
    const z0 = Math.min(sign * LEAF_Z, zFace);
    const z1 = Math.max(sign * LEAF_Z, zFace);
    kickQuads.push(
      face.z(KICK_X0, KICK_X1, KICK_Y0, KICK_Y1, zFace, sign),
      face.x(KICK_X0, KICK_Y0, KICK_Y1, z0, z1, -1),
      face.x(KICK_X1, KICK_Y0, KICK_Y1, z0, z1, 1),
      face.y(KICK_Y0, KICK_X0, KICK_X1, z0, z1, -1)
    );
  }

  const trimQuads = [];
  // Folded top lips on the kick plates (front and back): front face, top and both ends.
  for (let side = 0; side < 2; side++) {
    const sign = side === 0 ? 1 : -1;
    const zOuter = sign * KICK_LIP_Z;
    const z0 = Math.min(sign * LEAF_Z, zOuter);
    const z1 = Math.max(sign * LEAF_Z, zOuter);
    trimQuads.push(
      face.z(KICK_X0, KICK_X1, KICK_Y1, KICK_Y1 + KICK_LIP, zOuter, sign),
      face.y(KICK_Y1 + KICK_LIP, KICK_X0, KICK_X1, z0, z1, 1),
      face.x(KICK_X0, KICK_Y1, KICK_Y1 + KICK_LIP, z0, z1, -1),
      face.x(KICK_X1, KICK_Y1, KICK_Y1 + KICK_LIP, z0, z1, 1)
    );
  }
  // Satin steel window trim on both faces: 4 ring face quads, 4 outer step returns and
  // 4 inner returns toward the rubber gasket.
  for (let side = 0; side < 2; side++) {
    const sign = side === 0 ? 1 : -1;
    const zFace = sign * TRIM_Z;
    const z0 = Math.min(sign * LEAF_Z, zFace);
    const z1 = Math.max(sign * LEAF_Z, zFace);
    trimQuads.push(
      face.z(TRIM_X0, WIN_X0, WIN_Y0, WIN_Y1, zFace, sign),
      face.z(WIN_X1, TRIM_X1, WIN_Y0, WIN_Y1, zFace, sign),
      face.z(TRIM_X0, TRIM_X1, TRIM_Y0, WIN_Y0, zFace, sign),
      face.z(TRIM_X0, TRIM_X1, WIN_Y1, TRIM_Y1, zFace, sign),
      face.x(TRIM_X0, WIN_Y0, WIN_Y1, z0, z1, -1),
      face.x(TRIM_X1, WIN_Y0, WIN_Y1, z0, z1, 1),
      face.y(TRIM_Y0, TRIM_X0, TRIM_X1, z0, z1, -1),
      face.y(TRIM_Y1, TRIM_X0, TRIM_X1, z0, z1, 1),
      face.x(WIN_X0, WIN_Y0, WIN_Y1, z0, z1, 1),
      face.x(WIN_X1, WIN_Y0, WIN_Y1, z0, z1, -1),
      face.y(WIN_Y0, WIN_X0, WIN_X1, z0, z1, 1),
      face.y(WIN_Y1, WIN_X0, WIN_X1, z0, z1, -1)
    );
  }

  // Dark rubber gasket ring inside the window cut: front and back rings plus the four inner
  // returns toward the glass. Its outer sides touch the leaf cut and trim returns.
  const windowGasketQuads = [];
  for (let side = 0; side < 2; side++) {
    const sign = side === 0 ? 1 : -1;
    const z = sign * GASKET_IN;
    windowGasketQuads.push(
      face.z(WIN_X0, GX0, WIN_Y0, WIN_Y1, z, sign),
      face.z(GX1, WIN_X1, WIN_Y0, WIN_Y1, z, sign),
      face.z(GX0, GX1, WIN_Y0, GY0, z, sign),
      face.z(GX0, GX1, GY1, WIN_Y1, z, sign)
    );
  }
  windowGasketQuads.push(
    face.x(GX0, WIN_Y0, WIN_Y1, -GASKET_IN, GASKET_IN, 1),
    face.x(GX1, WIN_Y0, WIN_Y1, -GASKET_IN, GASKET_IN, -1),
    face.y(GY0, GX0, GX1, -GASKET_IN, GASKET_IN, 1),
    face.y(GY1, GX0, GX1, -GASKET_IN, GASKET_IN, -1)
  );

  const leafUV = { xOffset: -HINGE_X };
  addFaces(frame, 'Frame_Casing', M.frame, casingQuads);
  addFaces(frame, 'Frame_Lip', M.lip, lipQuads);
  addFaces(frame, 'Frame_Gasket', M.rubber, frameGasketQuads);
  addFaces(leaf, 'Leaf_White', M.paint, whiteQuads, leafUV);
  addFaces(leaf, 'Leaf_KickPlates', M.kick, kickQuads, leafUV);
  addFaces(leaf, 'Leaf_Trim', M.trim, trimQuads, leafUV);
  addFaces(leaf, 'Leaf_WindowGasket', M.rubber, windowGasketQuads, leafUV);
  addFaces(leaf, 'Window_Glass', M.glass,
    [[[GX0, GY0, 0], [GX1, GY0, 0], [GX1, GY1, 0], [GX0, GY1, 0]]],
    { xOffset: -HINGE_X, uvs: [[0, 0], [1, 0], [1, 1], [0, 1]], glass: true });
  // Thin top/bottom glazing rims as thick as one side column in world space (glass pane
  // width / 16). Both strips sample the opaque left column of the glass tile.
  const GLASS_RIM = (GX1 - GX0) / 16;
  const rimUV = [0.5 / 16, 0.5];
  addFaces(leaf, 'Window_Glass_Rims', M.glass,
    [
      [[GX0, GY0, 0], [GX1, GY0, 0], [GX1, GY0 + GLASS_RIM, 0], [GX0, GY0 + GLASS_RIM, 0]],
      [[GX0, GY1 - GLASS_RIM, 0], [GX1, GY1 - GLASS_RIM, 0], [GX1, GY1, 0], [GX0, GY1, 0]]
    ],
    { xOffset: -HINGE_X, uvs: [rimUV, rimUV, rimUV, rimUV], glass: true });

  // ---------------------------------------------------------------------------
  // Swing animation and API
  // ---------------------------------------------------------------------------
  const OPEN_ANGLE = 1.62;         // about 93 degrees toward +Z
  const OPEN_DURATION = 750;
  let openPos = 0;
  let openFrom = 0;
  let openTo = 0;
  let openStart = 0;
  let openFrame = 0;

  function easeInOutCubic(t) {
    return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
  }

  function applyOpen() {
    leaf.rotation.y = -OPEN_ANGLE * openPos;
  }

  function stepOpen(now) {
    openFrame = 0;
    const t = Math.min(1, (now - openStart) / OPEN_DURATION);
    openPos = openFrom + (openTo - openFrom) * easeInOutCubic(t);
    applyOpen();
    if (t < 1) openFrame = requestAnimationFrame(stepOpen);
  }

  function animateOpen(target) {
    if (openFrame) cancelAnimationFrame(openFrame);
    openFrom = openPos;
    openTo = Math.max(0, Math.min(1, target));
    if (Math.abs(openTo - openFrom) < 0.0001) {
      openPos = openTo;
      applyOpen();
      return;
    }
    openStart = performance.now();
    openFrame = requestAnimationFrame(stepOpen);
  }

  function setOpen(value, animate = false) {
    const target = Math.max(0, Math.min(1, Number(value) || 0));
    if (animate) animateOpen(target);
    else {
      if (openFrame) cancelAnimationFrame(openFrame);
      openFrame = 0;
      openPos = target;
      applyOpen();
    }
  }

  function targetValue() {
    return openFrame ? openTo : openPos;
  }

  function frameCamera() {
    N.controls.minDistance = 0.6;
    N.controls.maxDistance = 12;
    N.controls.target.set(0, 1.0, 0);
    N.camera.position.set(2.15, 1.6, 3.9);
    N.controls.update();
  }

  window.addEventListener('keydown', (event) => {
    if (event.key === 'o' || event.key === 'O') api.toggle();
  });

  const api = {
    get frame() { return frame; },
    get leaf() { return leaf; },
    get door() { return leaf; },
    get value() { return openPos; },
    get isOpen() { return targetValue() > 0.5; },
    get openAngle() { return OPEN_ANGLE; },
    materials: M,
    setOpen(value) { setOpen(value, false); return api; },
    open() { animateOpen(1); return api; },
    close() { animateOpen(0); return api; },
    toggle() { animateOpen(targetValue() > 0.5 ? 0 : 1); return api; },
    frameCamera
  };
  N.facilityDoor = api;

  applyOpen();
  frameCamera();
  N.updateStats();
})();
