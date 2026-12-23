// 3 x 1 chain-link fence gate panel (3 blocks tall x 1 block wide x 1 block deep).
//
// Same design as the 1 x 2 Chain Link Fence Gate, extended to 48 px tall:
// round tubular steel frame with welded square corners, two horizontal round
// middle bars at y = 16 / 32 px, flat inner tension bars on both edges, fine
// woven galvanized chain-link diamonds with knuckle loops, and three left-side
// hinge barrels centred on the panel plane.
//
// Geometry in preview pixels (1 block = 16 px, floor y = 0, front +Z):
//   Frame        16 x 48 px outer, round 1 px tubes: vertical rails at
//                x = -7.5 / +7.5, top/bottom rails at y = 47.5 / 0.5.
//   Middle bars  two round 0.9 px tubes across at y = 16 and y = 32 px.
//   Tension bars flat 0.45 x 0.8 px bars just inside both side tubes
//                (x -7..-6.55 and 6.55..7 px, y 1..47 px).
//   Lattice      woven diamond mesh between the tension bars
//                (x -6.55..6.55, y 1..47 px); 1.2 slope, 3 px intercept pitch,
//                0.3 px wires offset in z (+0.10 / -0.10 px).
//   Hinges       upper, middle and lower 1.5 px barrels on the left frame rail
//                at x = -7.25 px, z = 0, centres y = 44 / 24 / 4 px.
//
// Material: ChainLinkSilver — darker galvanized-silver 16x16 noise map
// (textures/chain_link_steel.png, base RGB 112/120/130 with +/-5 grain).

(() => {
  const N = window.NTM;
  if (!N) {
    console.error('NTM workshop API is missing.');
    return;
  }

  const P = 1 / 16;
  N.clearModel();
  N.setReference('off');

  const silverTexture = new N.THREE.TextureLoader().load('textures/chain_link_steel.png');
  silverTexture.wrapS = silverTexture.wrapT = N.THREE.RepeatWrapping;
  silverTexture.magFilter = N.THREE.NearestFilter;
  silverTexture.minFilter = N.THREE.NearestFilter;
  silverTexture.colorSpace = N.THREE.SRGBColorSpace;

  const metalMat = new N.THREE.MeshStandardMaterial({
    map: silverTexture,
    color: 0xffffff,
    metalness: 0.82,
    roughness: 0.34
  });
  metalMat.name = 'ChainLinkSilver';
  metalMat.envMapIntensity = 0.9;
  N.materials.chainLinkSilver = metalMat;

  const frame = N.addGroup('ChainLinkFence_Frame', [0, 0, 0]);
  const hinges = N.addGroup('ChainLinkFence_Hinges', [0, 0, 0]);
  const lattice = N.addGroup('ChainLinkFence_Lattice', [0, 0, 0]);

  function box(name, x0, x1, y0, y1, z0, z1, mat, parent) {
    return N.addBoxFromTo(
      name,
      [x0 * P, y0 * P, z0 * P],
      [x1 * P, y1 * P, z1 * P],
      mat,
      parent
    );
  }

  function tube(name, radius, length, position, rotation, mat, parent, segments = 12) {
    return N.addCylinder(
      name,
      radius * P, radius * P, length * P,
      [position[0] * P, position[1] * P, position[2] * P],
      mat, segments, rotation, parent
    );
  }

  // -------------------------------------------------------------------------
  // Round tubular outer frame, 1 px tube diameter, 16 x 48 px outer bounds.
  // -------------------------------------------------------------------------
  tube('Frame_Left', 0.5, 48, [-7.5, 24, 0], [0, 0, 0], metalMat, frame);
  tube('Frame_Right', 0.5, 48, [7.5, 24, 0], [0, 0, 0], metalMat, frame);
  tube('Frame_Top', 0.5, 15, [0, 47.5, 0], [0, 0, Math.PI / 2], metalMat, frame);
  tube('Frame_Bottom', 0.5, 15, [0, 0.5, 0], [0, 0, Math.PI / 2], metalMat, frame);

  // Two round horizontal middle bars at the one-third and two-third heights.
  tube('Middle_Bar_Lower', 0.45, 14, [0, 16, 0], [0, 0, Math.PI / 2], metalMat, frame);
  tube('Middle_Bar_Upper', 0.45, 14, [0, 32, 0], [0, 0, Math.PI / 2], metalMat, frame);

  // Flat vertical tension bars on the inside of both side tubes, full height.
  box('Tension_Bar_Left', -7.0, -6.55, 1, 47, -0.4, 0.4, metalMat, frame);
  box('Tension_Bar_Right', 6.55, 7.0, 1, 47, -0.4, 0.4, metalMat, frame);

  // -------------------------------------------------------------------------
  // Hinges on the left frame rail: upper, middle and lower vertical barrels
  // centred on the panel plane (z = 0) so the panel can spin in place on this axis.
  // -------------------------------------------------------------------------
  const hingeAxisX = -7.25;
  function addHinge(label, centerY) {
    N.addCylinder(
      'Hinge_' + label + '_Barrel',
      0.75 * P, 0.75 * P, 3 * P,
      [hingeAxisX * P, centerY * P, 0],
      metalMat, 16, [0, 0, 0], hinges
    );
  }
  addHinge('Upper', 44);
  addHinge('Middle', 24);
  addHinge('Lower', 4);

  // -------------------------------------------------------------------------
  // Chain-link diamond lattice between the tension bars.
  // Inner opening: x -6.55..6.55 px, y 1..47 px. Lines y = slope*x + intercept
  // with slope +/-1.2 and 3 px intercept pitch.
  // -------------------------------------------------------------------------
  const xMin = -6.55;
  const xMax = 6.55;
  const yMin = 1;
  const yMax = 47;
  const slope = 1.2;
  const pitch = 3;
  const wireWidth = 0.3;
  const wireDepth = 0.3;

  function clipDiagonal(lineSlope, intercept) {
    const points = [];
    for (const x of [xMin, xMax]) {
      const y = lineSlope * x + intercept;
      if (y >= yMin - 1e-9 && y <= yMax + 1e-9) points.push([x, y]);
    }
    for (const y of [yMin, yMax]) {
      const x = (y - intercept) / lineSlope;
      if (x >= xMin - 1e-9 && x <= xMax + 1e-9) points.push([x, y]);
    }
    const unique = [];
    for (const p of points) {
      if (!unique.some((q) => Math.abs(q[0] - p[0]) < 1e-6 && Math.abs(q[1] - p[1]) < 1e-6)) {
        unique.push(p);
      }
    }
    if (unique.length < 2) return null;
    unique.sort((a, b) => a[0] - b[0] || a[1] - b[1]);
    return [unique[0], unique[unique.length - 1]];
  }

  function addWire(name, x1, y1, x2, y2, zCenter, parent) {
    const dx = x2 - x1;
    const dy = y2 - y1;
    const length = Math.hypot(dx, dy);
    const mesh = new N.THREE.Mesh(
      new N.THREE.BoxGeometry(length * P, wireWidth * P, wireDepth * P),
      metalMat
    );
    mesh.name = name;
    mesh.position.set(((x1 + x2) / 2) * P, ((y1 + y2) / 2) * P, zCenter * P);
    mesh.rotation.z = Math.atan2(dy, dx);
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    parent.add(mesh);
    return mesh;
  }

  // Symmetric about the opening centre (x = 0, y = 24): intercepts 24 + 3k.
  const intercepts = [];
  for (let k = -10; k <= 10; k++) intercepts.push(24 + k * pitch);

  let riseIndex = 0;
  let fallIndex = 0;
  for (const value of intercepts) {
    const rise = clipDiagonal(slope, value);
    if (rise) {
      riseIndex++;
      addWire(
        'Wire_Rise_' + String(riseIndex).padStart(2, '0'),
        rise[0][0], rise[0][1], rise[1][0], rise[1][1],
        0.10, lattice
      );
    }
    const fall = clipDiagonal(-slope, value);
    if (fall) {
      fallIndex++;
      addWire(
        'Wire_Fall_' + String(fallIndex).padStart(2, '0'),
        fall[0][0], fall[0][1], fall[1][0], fall[1][1],
        -0.10, lattice
      );
    }
  }

  // Small woven knuckle loops at alternating crossings.
  const loopRadius = 0.32;
  const loopTube = 0.09;
  const loopElongation = 1.55;
  const riseAngle = Math.atan(slope);
  const margin = 0.35;
  let loopIndex = 0;
  for (let ri = 0; ri < intercepts.length; ri++) {
    for (let fi = 0; fi < intercepts.length; fi++) {
      const b = intercepts[ri];
      const c = intercepts[fi];
      const ix = (c - b) / (2 * slope);
      const iy = (b + c) / 2;
      if (ix < xMin + margin || ix > xMax - margin) continue;
      if (iy < yMin + margin || iy > yMax - margin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      const loop = new N.THREE.Mesh(
        new N.THREE.TorusGeometry(loopRadius * P, loopTube * P, 6, 14),
        metalMat
      );
      loopIndex++;
      loop.name = 'Knuckle_' + String(loopIndex).padStart(2, '0');
      loop.position.set(ix * P, iy * P, 0);
      loop.rotation.z = alongRise ? riseAngle : -riseAngle;
      loop.scale.x = loopElongation;
      loop.castShadow = true;
      loop.receiveShadow = true;
      lattice.add(loop);
    }
  }

  N.applySurfaceUVs();
  N.updateStats();
  N.camera.position.set(2.6, 2.55, 4.8);
  N.controls.target.set(0, 1.5, 0);
  N.controls.update();
})();
