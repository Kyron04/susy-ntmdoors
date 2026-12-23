// 1 x 2 chain-link fence set: straight panel, inner corner, outer corner and
// diagonal-beam panels (1 block wide, 2 blocks tall), wide 2-across x 1-tall
// panels and corners, 2-across x 2-tall panels, and 3-across x 3-tall panels
// and corners with optional diagonal beams, plus single-cell T junctions and
// four-way junctions at all three heights.
//
// Same design language as the Chain Link Fence Gate: round 1 px tubular steel
// frame, flat inner tension bars, fine woven diamond lattice (1.2 slope, 3 px
// pitch, 0.3 px wires, flattened knuckle loops). Removed from the gate design:
// the horizontal middle bar and the hinge barrels. Corners follow the Barred
// Fence set: the inner corner bends at the block centre to join the +X and +Z
// face centres; the outer corner wraps the front-right block corner along the
// cell edges and joins the same two face centres (panel planes at 7.5 px).
//
// All rational geometry is authored in preview pixels (1 block = 16 px, floor
// y = 0, front +Z), material ChainLinkSilver (textures/chain_link_steel.png).

(() => {
  const N = window.NTM;
  if (!N) {
    console.error('NTM workshop API is missing.');
    return;
  }

  const P = 1 / 16;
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

  // Shared panel dimensions (preview pixels).
  const tubeRadius = 0.5;
  const tensionHalfDepth = 0.4;
  const xMin = -6.55;
  const xMax = 6.55;
  const yMin = 1;
  const yMax = 31;
  const slope = 1.2;
  const pitch = 3;
  const wireWidth = 0.3;
  const wireDepth = 0.3;
  const loopRadius = 0.32;
  const loopTube = 0.09;
  const loopElongation = 1.55;
  const riseAngle = Math.atan(slope);
  const loopMargin = 0.35;

  function subGroup(parent, name, pos = [0, 0, 0], rotY = 0) {
    const group = new N.THREE.Group();
    group.name = name;
    group.position.set(pos[0], pos[1], pos[2]);
    group.rotation.y = rotY;
    parent.add(group);
    return group;
  }

  function box(parent, name, x0, x1, y0, y1, z0, z1) {
    return N.addBoxFromTo(
      name,
      [x0 * P, y0 * P, z0 * P],
      [x1 * P, y1 * P, z1 * P],
      metalMat,
      parent
    );
  }

  function tube(parent, name, radius, length, center, axis) {
    const rotation = axis === 'x' ? [0, 0, Math.PI / 2]
      : axis === 'z' ? [Math.PI / 2, 0, 0]
      : [0, 0, 0];
    return N.addCylinder(
      name,
      radius * P, radius * P, length * P,
      [center[0] * P, center[1] * P, center[2] * P],
      metalMat, 12, rotation, parent
    );
  }

  // Thin lattice wire in a group's local XY plane at depth zCenter (pixels).
  function addWireLocal(parent, name, x1, y1, x2, y2, zCenter) {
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

  // Flattened knuckle torus in a group's local XY plane, long axis at theta.
  function addKnuckleLocal(parent, name, x, y, theta) {
    const mesh = new N.THREE.Mesh(
      new N.THREE.TorusGeometry(loopRadius * P, loopTube * P, 6, 14),
      metalMat
    );
    mesh.name = name;
    mesh.position.set(x * P, y * P, 0);
    mesh.rotation.z = theta;
    mesh.scale.x = loopElongation;
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    parent.add(mesh);
    return mesh;
  }

  // -------------------------------------------------------------------------
  // Unwrapped chain-link pattern in (u, y) panel coordinates.
  // -------------------------------------------------------------------------
  function clipDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [xMin, xMax]) {
      const y = lineSlope * u + intercept;
      if (y >= yMin - 1e-9 && y <= yMax + 1e-9) points.push([u, y]);
    }
    for (const y of [yMin, yMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= xMin - 1e-9 && u <= xMax + 1e-9) points.push([u, y]);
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

  const intercepts = [];
  for (let k = -7; k <= 7; k++) intercepts.push(16 + k * pitch);

  const wireSegments = [];
  let riseCount = 0;
  let fallCount = 0;
  for (const value of intercepts) {
    const rise = clipDiagonal(slope, value);
    if (rise) {
      riseCount++;
      wireSegments.push({
        name: 'Wire_Rise_' + String(riseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipDiagonal(-slope, value);
    if (fall) {
      fallCount++;
      wireSegments.push({
        name: 'Wire_Fall_' + String(fallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const knuckleLoops = [];
  for (let ri = 0; ri < intercepts.length; ri++) {
    for (let fi = 0; fi < intercepts.length; fi++) {
      const b = intercepts[ri];
      const c = intercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < xMin + loopMargin || u > xMax - loopMargin) continue;
      if (y < yMin + loopMargin || y > yMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      knuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  // Splits an unwrapped wire at the fold line u = 0. Returns coordinates in
  // each arm's local frame: arm A uses x = u (u >= 0), arm B uses x = -u.
  function splitForCorner(seg) {
    let u1 = seg.u1, y1 = seg.y1, u2 = seg.u2, y2 = seg.y2;
    if (u1 > u2) {
      const tu = u1; u1 = u2; u2 = tu;
      const ty = y1; y1 = y2; y2 = ty;
    }
    if (u1 >= 0) return { a: [u1, y1, u2, y2], b: null };
    if (u2 <= 0) return { a: null, b: [-u1, y1, -u2, y2] };
    const t = (0 - u1) / (u2 - u1);
    const y0 = y1 + (y2 - y1) * t;
    return { a: [0, y0, u2, y2], b: [-u1, y1, 0, y0] };
  }

  function addArmGeometry(armGroup, prefix, tag, wirePieces, knuckleItems) {
    const frameGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Frame');
    const latticeGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Lattice');
    const knuckleGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Knuckles');

    // Top/bottom rails run from the bend to the end tube centre (7.5 px).
    tube(frameGroup, prefix + 'Frame_' + tag + '_Top', tubeRadius, 7.5, [3.75, 31.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_Bottom', tubeRadius, 7.5, [3.75, 0.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_End', tubeRadius, 32, [7.5, 16, 0], 'y');
    box(
      frameGroup, prefix + 'Tension_Bar_' + tag,
      6.55, 7.0, 1, 31, -tensionHalfDepth, tensionHalfDepth
    );

    for (const piece of wirePieces) {
      addWireLocal(
        latticeGroup,
        prefix + piece.name + '_' + tag,
        piece.x1, piece.y1, piece.x2, piece.y2,
        piece.zOffset
      );
    }
    for (const loop of knuckleItems) {
      addKnuckleLocal(knuckleGroup, prefix + loop.name, loop.x, loop.y, loop.theta);
    }
  }

  // -------------------------------------------------------------------------
  // Straight panel
  // -------------------------------------------------------------------------
  function buildStraight(parent, prefix) {
    const frameGroup = subGroup(parent, prefix + 'Frame');
    const latticeGroup = subGroup(parent, prefix + 'Lattice');
    const knuckleGroup = subGroup(parent, prefix + 'Knuckles');

    tube(frameGroup, prefix + 'Frame_Left', tubeRadius, 32, [-7.5, 16, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Right', tubeRadius, 32, [7.5, 16, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Top', tubeRadius, 15, [0, 31.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_Bottom', tubeRadius, 15, [0, 0.5, 0], 'x');
    box(
      frameGroup, prefix + 'Tension_Bar_Left',
      -7.0, -6.55, 1, 31, -tensionHalfDepth, tensionHalfDepth
    );
    box(
      frameGroup, prefix + 'Tension_Bar_Right',
      6.55, 7.0, 1, 31, -tensionHalfDepth, tensionHalfDepth
    );

    for (const seg of wireSegments) {
      addWireLocal(
        latticeGroup, prefix + seg.name,
        seg.u1, seg.y1, seg.u2, seg.y2,
        seg.zOffset
      );
    }
    let knuckleIndex = 0;
    for (const loop of knuckleLoops) {
      knuckleIndex++;
      addKnuckleLocal(
        knuckleGroup,
        prefix + 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
        loop.u, loop.y, loop.theta
      );
    }
  }

  // -------------------------------------------------------------------------
  // Corners: inner bends at the block centre (origin), outer wraps the
  // front-right block corner at (7.5, 7.5) px. Each arm is 7.5 px centre-to-
  // centre from the bend/corner post to its end tube at the +X/+Z face centres.
  // -------------------------------------------------------------------------
  function buildCorner(parent, prefix, kind) {
    const isOuter = kind === 'outer';
    const cornerX = isOuter ? 7.5 : 0;
    const cornerZ = isOuter ? 7.5 : 0;

    // Arm A (u >= 0, local +X): inner -> +X; outer -> front edge toward -X.
    const armAPos = [cornerX * P, 0, cornerZ * P];
    const armARot = isOuter ? Math.PI : 0;
    // Arm B (u <= 0, local +X = -u): inner -> +Z; outer -> right edge toward -Z.
    const armBPos = [cornerX * P, 0, cornerZ * P];
    const armBRot = isOuter ? Math.PI / 2 : -Math.PI / 2;

    const armA = subGroup(parent, prefix + 'Arm_A', armAPos, armARot);
    const armB = subGroup(parent, prefix + 'Arm_B', armBPos, armBRot);

    if (isOuter) {
      const frameGroup = subGroup(parent, prefix + 'Frame');
      tube(frameGroup, prefix + 'Corner_Post', tubeRadius, 32, [cornerX, 16, cornerZ], 'y');
    }

    const wiresA = [];
    const wiresB = [];
    for (const seg of wireSegments) {
      const parts = splitForCorner(seg);
      if (parts.a) {
        wiresA.push({
          name: seg.name, x1: parts.a[0], y1: parts.a[1], x2: parts.a[2], y2: parts.a[3],
          zOffset: seg.zOffset
        });
      }
      if (parts.b) {
        // Right arm world rotation mirrors local u to -u, so flip the local
        // wire angle by swapping endpoints is unnecessary (theta follows the
        // endpoints); the knuckle torus axis is mirrored with -theta below.
        wiresB.push({
          name: seg.name, x1: parts.b[0], y1: parts.b[1], x2: parts.b[2], y2: parts.b[3],
          zOffset: seg.zOffset
        });
      }
    }

    const knucklesA = [];
    const knucklesB = [];
    let knuckleIndex = 0;
    for (const loop of knuckleLoops) {
      if (loop.u >= loopMargin) {
        knuckleIndex++;
        knucklesA.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: loop.u, y: loop.y, theta: loop.theta
        });
      } else if (loop.u <= -loopMargin) {
        knuckleIndex++;
        knucklesB.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: -loop.u, y: loop.y, theta: -loop.theta
        });
      }
    }

    addArmGeometry(armA, prefix, 'A', wiresA, knucklesA);
    addArmGeometry(armB, prefix, 'B', wiresB, knucklesB);
  }

  // -------------------------------------------------------------------------
  // Straight 1 x 2 panels with a diagonal beam across the face.
  // "left" beam has its upper end at the top-left corner (top-left to
  // bottom-right); "right" beam has its upper end at the top-right corner
  // (bottom-left to top-right). The beam is a 1 px round tube matching the
  // frame, running between the frame corner centre lines on the panel plane.
  // -------------------------------------------------------------------------
  function buildBeamPanel(parent, prefix, side) {
    buildStraight(parent, prefix);
    const beamGroup = subGroup(parent, prefix + 'Beam');
    const start = side === 'left' ? [-7.5, 31.5] : [-7.5, 0.5];
    const end = side === 'left' ? [7.5, 0.5] : [7.5, 31.5];
    const dx = end[0] - start[0];
    const dy = end[1] - start[1];
    const length = Math.hypot(dx, dy);
    const theta = Math.atan2(dy, dx);
    N.addCylinder(
      prefix + 'Diagonal_Beam',
      tubeRadius * P, tubeRadius * P, length * P,
      [0, 16 * P, 0],
      metalMat, 12, [0, 0, theta - Math.PI / 2], beamGroup
    );
  }

  // -------------------------------------------------------------------------
  // Wide panels: 2 blocks across x 1 block tall, centred on x = 0.
  // Same frame tubes, tension bars and 1.2-slope lattice, clipped to the
  // 32 x 16 px panel face (lattice region x -14.55..14.55, y 1..15).
  // -------------------------------------------------------------------------
  const wideXMin = -14.55;
  const wideXMax = 14.55;
  const wideYMin = 1;
  const wideYMax = 15;
  const wideCenterY = 8;

  function clipWideDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [wideXMin, wideXMax]) {
      const y = lineSlope * u + intercept;
      if (y >= wideYMin - 1e-9 && y <= wideYMax + 1e-9) points.push([u, y]);
    }
    for (const y of [wideYMin, wideYMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= wideXMin - 1e-9 && u <= wideXMax + 1e-9) points.push([u, y]);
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

  const wideIntercepts = [];
  for (let k = -8; k <= 8; k++) wideIntercepts.push(wideCenterY + k * pitch);

  const wideWireSegments = [];
  let wideRiseCount = 0;
  let wideFallCount = 0;
  for (const value of wideIntercepts) {
    const rise = clipWideDiagonal(slope, value);
    if (rise) {
      wideRiseCount++;
      wideWireSegments.push({
        name: 'Wire_Rise_' + String(wideRiseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipWideDiagonal(-slope, value);
    if (fall) {
      wideFallCount++;
      wideWireSegments.push({
        name: 'Wire_Fall_' + String(wideFallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const wideKnuckleLoops = [];
  for (let ri = 0; ri < wideIntercepts.length; ri++) {
    for (let fi = 0; fi < wideIntercepts.length; fi++) {
      const b = wideIntercepts[ri];
      const c = wideIntercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < wideXMin + loopMargin || u > wideXMax - loopMargin) continue;
      if (y < wideYMin + loopMargin || y > wideYMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      wideKnuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  function buildWideStraight(parent, prefix) {
    const frameGroup = subGroup(parent, prefix + 'Frame');
    const latticeGroup = subGroup(parent, prefix + 'Lattice');
    const knuckleGroup = subGroup(parent, prefix + 'Knuckles');

    tube(frameGroup, prefix + 'Frame_Left', tubeRadius, 16, [-15.5, 8, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Right', tubeRadius, 16, [15.5, 8, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Top', tubeRadius, 31, [0, 15.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_Bottom', tubeRadius, 31, [0, 0.5, 0], 'x');
    box(
      frameGroup, prefix + 'Tension_Bar_Left',
      -15.0, -14.55, 1, 15, -tensionHalfDepth, tensionHalfDepth
    );
    box(
      frameGroup, prefix + 'Tension_Bar_Right',
      14.55, 15.0, 1, 15, -tensionHalfDepth, tensionHalfDepth
    );

    for (const seg of wideWireSegments) {
      addWireLocal(
        latticeGroup, prefix + seg.name,
        seg.u1, seg.y1, seg.u2, seg.y2,
        seg.zOffset
      );
    }
    let knuckleIndex = 0;
    for (const loop of wideKnuckleLoops) {
      knuckleIndex++;
      addKnuckleLocal(
        knuckleGroup,
        prefix + 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
        loop.u, loop.y, loop.theta
      );
    }
  }

  // Wide diagonal beams: Left Beam runs top-left to bottom-right; Right Beam
  // runs bottom-left to top-right. Same 1 px round tube, centred on the panel.
  function buildWideBeamPanel(parent, prefix, side) {
    buildWideStraight(parent, prefix);
    const beamGroup = subGroup(parent, prefix + 'Beam');
    const start = side === 'left' ? [-15.5, 15.5] : [-15.5, 0.5];
    const end = side === 'left' ? [15.5, 0.5] : [15.5, 15.5];
    const dx = end[0] - start[0];
    const dy = end[1] - start[1];
    const length = Math.hypot(dx, dy);
    const theta = Math.atan2(dy, dx);
    N.addCylinder(
      prefix + 'Diagonal_Beam',
      tubeRadius * P, tubeRadius * P, length * P,
      [0, wideCenterY * P, 0],
      metalMat, 12, [0, 0, theta - Math.PI / 2], beamGroup
    );
  }

  // -------------------------------------------------------------------------
  // 2-across x 2-tall panels centered on x = 0, spanning y 0..32 px.
  // Same frame tubes, tension bars and 1.2-slope lattice, clipped to the
  // 32 x 32 px panel face (lattice region x -14.55..14.55, y 1..31).
  // -------------------------------------------------------------------------
  const twoByTwoXMin = -14.55;
  const twoByTwoXMax = 14.55;
  const twoByTwoYMin = 1;
  const twoByTwoYMax = 31;
  const twoByTwoCenterY = 16;

  function clipTwoByTwoDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [twoByTwoXMin, twoByTwoXMax]) {
      const y = lineSlope * u + intercept;
      if (y >= twoByTwoYMin - 1e-9 && y <= twoByTwoYMax + 1e-9) points.push([u, y]);
    }
    for (const y of [twoByTwoYMin, twoByTwoYMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= twoByTwoXMin - 1e-9 && u <= twoByTwoXMax + 1e-9) points.push([u, y]);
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

  const twoByTwoIntercepts = [];
  for (let k = -10; k <= 10; k++) twoByTwoIntercepts.push(twoByTwoCenterY + k * pitch);

  const twoByTwoWireSegments = [];
  let twoByTwoRiseCount = 0;
  let twoByTwoFallCount = 0;
  for (const value of twoByTwoIntercepts) {
    const rise = clipTwoByTwoDiagonal(slope, value);
    if (rise) {
      twoByTwoRiseCount++;
      twoByTwoWireSegments.push({
        name: 'Wire_Rise_' + String(twoByTwoRiseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipTwoByTwoDiagonal(-slope, value);
    if (fall) {
      twoByTwoFallCount++;
      twoByTwoWireSegments.push({
        name: 'Wire_Fall_' + String(twoByTwoFallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const twoByTwoKnuckleLoops = [];
  for (let ri = 0; ri < twoByTwoIntercepts.length; ri++) {
    for (let fi = 0; fi < twoByTwoIntercepts.length; fi++) {
      const b = twoByTwoIntercepts[ri];
      const c = twoByTwoIntercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < twoByTwoXMin + loopMargin || u > twoByTwoXMax - loopMargin) continue;
      if (y < twoByTwoYMin + loopMargin || y > twoByTwoYMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      twoByTwoKnuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  function buildTwoByTwoStraight(parent, prefix) {
    const frameGroup = subGroup(parent, prefix + 'Frame');
    const latticeGroup = subGroup(parent, prefix + 'Lattice');
    const knuckleGroup = subGroup(parent, prefix + 'Knuckles');

    tube(frameGroup, prefix + 'Frame_Left', tubeRadius, 32, [-15.5, 16, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Right', tubeRadius, 32, [15.5, 16, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Top', tubeRadius, 31, [0, 31.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_Bottom', tubeRadius, 31, [0, 0.5, 0], 'x');
    box(
      frameGroup, prefix + 'Tension_Bar_Left',
      -15.0, -14.55, 1, 31, -tensionHalfDepth, tensionHalfDepth
    );
    box(
      frameGroup, prefix + 'Tension_Bar_Right',
      14.55, 15.0, 1, 31, -tensionHalfDepth, tensionHalfDepth
    );

    for (const seg of twoByTwoWireSegments) {
      addWireLocal(
        latticeGroup, prefix + seg.name,
        seg.u1, seg.y1, seg.u2, seg.y2,
        seg.zOffset
      );
    }
    let knuckleIndex = 0;
    for (const loop of twoByTwoKnuckleLoops) {
      knuckleIndex++;
      addKnuckleLocal(
        knuckleGroup,
        prefix + 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
        loop.u, loop.y, loop.theta
      );
    }
  }

  // 2x2 diagonal beams: Left Beam runs top-left to bottom-right; Right Beam
  // runs bottom-left to top-right. Same 1 px round tube, centred on the panel.
  function buildTwoByTwoBeamPanel(parent, prefix, side) {
    buildTwoByTwoStraight(parent, prefix);
    const beamGroup = subGroup(parent, prefix + 'Beam');
    const start = side === 'left' ? [-15.5, 31.5] : [-15.5, 0.5];
    const end = side === 'left' ? [15.5, 0.5] : [15.5, 31.5];
    const dx = end[0] - start[0];
    const dy = end[1] - start[1];
    const length = Math.hypot(dx, dy);
    const theta = Math.atan2(dy, dx);
    N.addCylinder(
      prefix + 'Diagonal_Beam',
      tubeRadius * P, tubeRadius * P, length * P,
      [0, twoByTwoCenterY * P, 0],
      metalMat, 12, [0, 0, theta - Math.PI / 2], beamGroup
    );
  }

  // -------------------------------------------------------------------------
  // 1 by 2 wide corners: one cell footprint, 16 px tall. Each arm runs 7.5 px
  // from the bend (inner) or corner post (outer) to its end tube. The lattice
  // uses the 16 x 16 px unwrapped arm pattern (x -6.55..6.55, y 1..15) split
  // at the fold line u = 0, the same split as the column corners.
  // -------------------------------------------------------------------------
  const wideCornerXMin = -6.55;
  const wideCornerXMax = 6.55;
  const wideCornerYMin = 1;
  const wideCornerYMax = 15;
  const wideCornerCenterY = 8;

  function clipWideCornerDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [wideCornerXMin, wideCornerXMax]) {
      const y = lineSlope * u + intercept;
      if (y >= wideCornerYMin - 1e-9 && y <= wideCornerYMax + 1e-9) points.push([u, y]);
    }
    for (const y of [wideCornerYMin, wideCornerYMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= wideCornerXMin - 1e-9 && u <= wideCornerXMax + 1e-9) points.push([u, y]);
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

  const wideCornerIntercepts = [];
  for (let k = -4; k <= 4; k++) wideCornerIntercepts.push(wideCornerCenterY + k * pitch);

  const wideCornerWireSegments = [];
  let wideCornerRiseCount = 0;
  let wideCornerFallCount = 0;
  for (const value of wideCornerIntercepts) {
    const rise = clipWideCornerDiagonal(slope, value);
    if (rise) {
      wideCornerRiseCount++;
      wideCornerWireSegments.push({
        name: 'Wire_Rise_' + String(wideCornerRiseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipWideCornerDiagonal(-slope, value);
    if (fall) {
      wideCornerFallCount++;
      wideCornerWireSegments.push({
        name: 'Wire_Fall_' + String(wideCornerFallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const wideCornerKnuckleLoops = [];
  for (let ri = 0; ri < wideCornerIntercepts.length; ri++) {
    for (let fi = 0; fi < wideCornerIntercepts.length; fi++) {
      const b = wideCornerIntercepts[ri];
      const c = wideCornerIntercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < wideCornerXMin + loopMargin || u > wideCornerXMax - loopMargin) continue;
      if (y < wideCornerYMin + loopMargin || y > wideCornerYMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      wideCornerKnuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  function addWideCornerArmGeometry(armGroup, prefix, tag, wirePieces, knuckleItems) {
    const frameGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Frame');
    const latticeGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Lattice');
    const knuckleGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Knuckles');

    tube(frameGroup, prefix + 'Frame_' + tag + '_Top', tubeRadius, 7.5, [3.75, 15.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_Bottom', tubeRadius, 7.5, [3.75, 0.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_End', tubeRadius, 16, [7.5, 8, 0], 'y');
    box(
      frameGroup, prefix + 'Tension_Bar_' + tag,
      6.55, 7.0, 1, 15, -tensionHalfDepth, tensionHalfDepth
    );

    for (const piece of wirePieces) {
      addWireLocal(
        latticeGroup,
        prefix + piece.name + '_' + tag,
        piece.x1, piece.y1, piece.x2, piece.y2,
        piece.zOffset
      );
    }
    for (const loop of knuckleItems) {
      addKnuckleLocal(knuckleGroup, prefix + loop.name, loop.x, loop.y, loop.theta);
    }
  }

  function buildWideCorner(parent, prefix, cornerKind) {
    const isOuter = cornerKind === 'outer';
    const cornerX = isOuter ? 7.5 : 0;
    const cornerZ = isOuter ? 7.5 : 0;

    const armAPos = [cornerX * P, 0, cornerZ * P];
    const armARot = isOuter ? Math.PI : 0;
    const armBPos = [cornerX * P, 0, cornerZ * P];
    const armBRot = isOuter ? Math.PI / 2 : -Math.PI / 2;

    const armA = subGroup(parent, prefix + 'Arm_A', armAPos, armARot);
    const armB = subGroup(parent, prefix + 'Arm_B', armBPos, armBRot);

    if (isOuter) {
      const frameGroup = subGroup(parent, prefix + 'Frame');
      tube(frameGroup, prefix + 'Corner_Post', tubeRadius, 16, [cornerX, 8, cornerZ], 'y');
    }

    const wiresA = [];
    const wiresB = [];
    for (const seg of wideCornerWireSegments) {
      const parts = splitForCorner(seg);
      if (parts.a) {
        wiresA.push({
          name: seg.name, x1: parts.a[0], y1: parts.a[1], x2: parts.a[2], y2: parts.a[3],
          zOffset: seg.zOffset
        });
      }
      if (parts.b) {
        wiresB.push({
          name: seg.name, x1: parts.b[0], y1: parts.b[1], x2: parts.b[2], y2: parts.b[3],
          zOffset: seg.zOffset
        });
      }
    }

    const knucklesA = [];
    const knucklesB = [];
    let knuckleIndex = 0;
    for (const loop of wideCornerKnuckleLoops) {
      if (loop.u >= loopMargin) {
        knuckleIndex++;
        knucklesA.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: loop.u, y: loop.y, theta: loop.theta
        });
      } else if (loop.u <= -loopMargin) {
        knuckleIndex++;
        knucklesB.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: -loop.u, y: loop.y, theta: -loop.theta
        });
      }
    }

    addWideCornerArmGeometry(armA, prefix, 'A', wiresA, knucklesA);
    addWideCornerArmGeometry(armB, prefix, 'B', wiresB, knucklesB);
  }

  // -------------------------------------------------------------------------
  // 3-across x 3-tall panels centered on x = 0, spanning y 0..48 px.
  // Same frame tubes, tension bars and 1.2-slope lattice, clipped to the
  // 48 x 48 px panel face (lattice region x -22.55..22.55, y 1..47).
  // -------------------------------------------------------------------------
  const threeByThreeXMin = -22.55;
  const threeByThreeXMax = 22.55;
  const threeByThreeYMin = 1;
  const threeByThreeYMax = 47;
  const threeByThreeCenterY = 24;

  function clipThreeByThreeDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [threeByThreeXMin, threeByThreeXMax]) {
      const y = lineSlope * u + intercept;
      if (y >= threeByThreeYMin - 1e-9 && y <= threeByThreeYMax + 1e-9) points.push([u, y]);
    }
    for (const y of [threeByThreeYMin, threeByThreeYMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= threeByThreeXMin - 1e-9 && u <= threeByThreeXMax + 1e-9) points.push([u, y]);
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

  const threeByThreeIntercepts = [];
  for (let k = -16; k <= 16; k++) threeByThreeIntercepts.push(threeByThreeCenterY + k * pitch);

  const threeByThreeWireSegments = [];
  let threeByThreeRiseCount = 0;
  let threeByThreeFallCount = 0;
  for (const value of threeByThreeIntercepts) {
    const rise = clipThreeByThreeDiagonal(slope, value);
    if (rise) {
      threeByThreeRiseCount++;
      threeByThreeWireSegments.push({
        name: 'Wire_Rise_' + String(threeByThreeRiseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipThreeByThreeDiagonal(-slope, value);
    if (fall) {
      threeByThreeFallCount++;
      threeByThreeWireSegments.push({
        name: 'Wire_Fall_' + String(threeByThreeFallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const threeByThreeKnuckleLoops = [];
  for (let ri = 0; ri < threeByThreeIntercepts.length; ri++) {
    for (let fi = 0; fi < threeByThreeIntercepts.length; fi++) {
      const b = threeByThreeIntercepts[ri];
      const c = threeByThreeIntercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < threeByThreeXMin + loopMargin || u > threeByThreeXMax - loopMargin) continue;
      if (y < threeByThreeYMin + loopMargin || y > threeByThreeYMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      threeByThreeKnuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  function buildThreeByThreeStraight(parent, prefix) {
    const frameGroup = subGroup(parent, prefix + 'Frame');
    const latticeGroup = subGroup(parent, prefix + 'Lattice');
    const knuckleGroup = subGroup(parent, prefix + 'Knuckles');

    tube(frameGroup, prefix + 'Frame_Left', tubeRadius, 48, [-23.5, 24, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Right', tubeRadius, 48, [23.5, 24, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Top', tubeRadius, 47, [0, 47.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_Bottom', tubeRadius, 47, [0, 0.5, 0], 'x');
    box(
      frameGroup, prefix + 'Tension_Bar_Left',
      -23.0, -22.55, 1, 47, -tensionHalfDepth, tensionHalfDepth
    );
    box(
      frameGroup, prefix + 'Tension_Bar_Right',
      22.55, 23.0, 1, 47, -tensionHalfDepth, tensionHalfDepth
    );

    for (const seg of threeByThreeWireSegments) {
      addWireLocal(
        latticeGroup, prefix + seg.name,
        seg.u1, seg.y1, seg.u2, seg.y2,
        seg.zOffset
      );
    }
    let knuckleIndex = 0;
    for (const loop of threeByThreeKnuckleLoops) {
      knuckleIndex++;
      addKnuckleLocal(
        knuckleGroup,
        prefix + 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
        loop.u, loop.y, loop.theta
      );
    }
  }

  function buildThreeByThreeBeamPanel(parent, prefix, side) {
    buildThreeByThreeStraight(parent, prefix);
    const beamGroup = subGroup(parent, prefix + 'Beam');
    const start = side === 'left' ? [-23.5, 47.5] : [-23.5, 0.5];
    const end = side === 'left' ? [23.5, 0.5] : [23.5, 47.5];
    const dx = end[0] - start[0];
    const dy = end[1] - start[1];
    const length = Math.hypot(dx, dy);
    const theta = Math.atan2(dy, dx);
    N.addCylinder(
      prefix + 'Diagonal_Beam',
      tubeRadius * P, tubeRadius * P, length * P,
      [0, threeByThreeCenterY * P, 0],
      metalMat, 12, [0, 0, theta - Math.PI / 2], beamGroup
    );
  }

  // -------------------------------------------------------------------------
  // 3 by 3 corners: one cell footprint, 48 px tall. Each arm runs 7.5 px from
  // the bend (inner) or corner post (outer) to its end tube. The lattice uses
  // the 16 x 48 px unwrapped arm pattern (x -6.55..6.55, y 1..47) split at
  // the fold line u = 0.
  // -------------------------------------------------------------------------
  const threeByThreeCornerXMin = -6.55;
  const threeByThreeCornerXMax = 6.55;
  const threeByThreeCornerYMin = 1;
  const threeByThreeCornerYMax = 47;
  const threeByThreeCornerCenterY = 24;

  function clipThreeByThreeCornerDiagonal(lineSlope, intercept) {
    const points = [];
    for (const u of [threeByThreeCornerXMin, threeByThreeCornerXMax]) {
      const y = lineSlope * u + intercept;
      if (y >= threeByThreeCornerYMin - 1e-9 && y <= threeByThreeCornerYMax + 1e-9) points.push([u, y]);
    }
    for (const y of [threeByThreeCornerYMin, threeByThreeCornerYMax]) {
      const u = (y - intercept) / lineSlope;
      if (u >= threeByThreeCornerXMin - 1e-9 && u <= threeByThreeCornerXMax + 1e-9) points.push([u, y]);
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

  const threeByThreeCornerIntercepts = [];
  for (let k = -10; k <= 10; k++) threeByThreeCornerIntercepts.push(threeByThreeCornerCenterY + k * pitch);

  const threeByThreeCornerWireSegments = [];
  let threeByThreeCornerRiseCount = 0;
  let threeByThreeCornerFallCount = 0;
  for (const value of threeByThreeCornerIntercepts) {
    const rise = clipThreeByThreeCornerDiagonal(slope, value);
    if (rise) {
      threeByThreeCornerRiseCount++;
      threeByThreeCornerWireSegments.push({
        name: 'Wire_Rise_' + String(threeByThreeCornerRiseCount).padStart(2, '0'),
        u1: rise[0][0], y1: rise[0][1], u2: rise[1][0], y2: rise[1][1],
        zOffset: 0.10, theta: riseAngle
      });
    }
    const fall = clipThreeByThreeCornerDiagonal(-slope, value);
    if (fall) {
      threeByThreeCornerFallCount++;
      threeByThreeCornerWireSegments.push({
        name: 'Wire_Fall_' + String(threeByThreeCornerFallCount).padStart(2, '0'),
        u1: fall[0][0], y1: fall[0][1], u2: fall[1][0], y2: fall[1][1],
        zOffset: -0.10, theta: -riseAngle
      });
    }
  }

  const threeByThreeCornerKnuckleLoops = [];
  for (let ri = 0; ri < threeByThreeCornerIntercepts.length; ri++) {
    for (let fi = 0; fi < threeByThreeCornerIntercepts.length; fi++) {
      const b = threeByThreeCornerIntercepts[ri];
      const c = threeByThreeCornerIntercepts[fi];
      const u = (c - b) / (2 * slope);
      const y = (b + c) / 2;
      if (u < threeByThreeCornerXMin + loopMargin || u > threeByThreeCornerXMax - loopMargin) continue;
      if (y < threeByThreeCornerYMin + loopMargin || y > threeByThreeCornerYMax - loopMargin) continue;
      const alongRise = ((ri + fi) & 1) === 0;
      threeByThreeCornerKnuckleLoops.push({ u, y, theta: alongRise ? riseAngle : -riseAngle });
    }
  }

  function addThreeByThreeCornerArmGeometry(armGroup, prefix, tag, wirePieces, knuckleItems) {
    const frameGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Frame');
    const latticeGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Lattice');
    const knuckleGroup = subGroup(armGroup, prefix + 'Arm_' + tag + '_Knuckles');

    tube(frameGroup, prefix + 'Frame_' + tag + '_Top', tubeRadius, 7.5, [3.75, 47.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_Bottom', tubeRadius, 7.5, [3.75, 0.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_' + tag + '_End', tubeRadius, 48, [7.5, 24, 0], 'y');
    box(
      frameGroup, prefix + 'Tension_Bar_' + tag,
      6.55, 7.0, 1, 47, -tensionHalfDepth, tensionHalfDepth
    );

    for (const piece of wirePieces) {
      addWireLocal(
        latticeGroup,
        prefix + piece.name + '_' + tag,
        piece.x1, piece.y1, piece.x2, piece.y2,
        piece.zOffset
      );
    }
    for (const loop of knuckleItems) {
      addKnuckleLocal(knuckleGroup, prefix + loop.name, loop.x, loop.y, loop.theta);
    }
  }

  function buildThreeByThreeCorner(parent, prefix, cornerKind) {
    const isOuter = cornerKind === 'outer';
    const cornerX = isOuter ? 7.5 : 0;
    const cornerZ = isOuter ? 7.5 : 0;

    const armAPos = [cornerX * P, 0, cornerZ * P];
    const armARot = isOuter ? Math.PI : 0;
    const armBPos = [cornerX * P, 0, cornerZ * P];
    const armBRot = isOuter ? Math.PI / 2 : -Math.PI / 2;

    const armA = subGroup(parent, prefix + 'Arm_A', armAPos, armARot);
    const armB = subGroup(parent, prefix + 'Arm_B', armBPos, armBRot);

    if (isOuter) {
      const frameGroup = subGroup(parent, prefix + 'Frame');
      tube(frameGroup, prefix + 'Corner_Post', tubeRadius, 48, [cornerX, 24, cornerZ], 'y');
    }

    const wiresA = [];
    const wiresB = [];
    for (const seg of threeByThreeCornerWireSegments) {
      const parts = splitForCorner(seg);
      if (parts.a) {
        wiresA.push({
          name: seg.name, x1: parts.a[0], y1: parts.a[1], x2: parts.a[2], y2: parts.a[3],
          zOffset: seg.zOffset
        });
      }
      if (parts.b) {
        wiresB.push({
          name: seg.name, x1: parts.b[0], y1: parts.b[1], x2: parts.b[2], y2: parts.b[3],
          zOffset: seg.zOffset
        });
      }
    }

    const knucklesA = [];
    const knucklesB = [];
    let knuckleIndex = 0;
    for (const loop of threeByThreeCornerKnuckleLoops) {
      if (loop.u >= loopMargin) {
        knuckleIndex++;
        knucklesA.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: loop.u, y: loop.y, theta: loop.theta
        });
      } else if (loop.u <= -loopMargin) {
        knuckleIndex++;
        knucklesB.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: -loop.u, y: loop.y, theta: -loop.theta
        });
      }
    }

    addThreeByThreeCornerArmGeometry(armA, prefix, 'A', wiresA, knucklesA);
    addThreeByThreeCornerArmGeometry(armB, prefix, 'B', wiresB, knucklesB);
  }

  // -------------------------------------------------------------------------
  // 3 by 1 panels: 1 block across x 3 blocks tall (16 x 48 px), using the same
  // 1.2-slope lattice region as the 3-tall corner arms without the fold split.
  // -------------------------------------------------------------------------
  function buildThreeByOneStraight(parent, prefix) {
    const frameGroup = subGroup(parent, prefix + 'Frame');
    const latticeGroup = subGroup(parent, prefix + 'Lattice');
    const knuckleGroup = subGroup(parent, prefix + 'Knuckles');

    tube(frameGroup, prefix + 'Frame_Left', tubeRadius, 48, [-7.5, 24, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Right', tubeRadius, 48, [7.5, 24, 0], 'y');
    tube(frameGroup, prefix + 'Frame_Top', tubeRadius, 15, [0, 47.5, 0], 'x');
    tube(frameGroup, prefix + 'Frame_Bottom', tubeRadius, 15, [0, 0.5, 0], 'x');
    box(
      frameGroup, prefix + 'Tension_Bar_Left',
      -7.0, -6.55, 1, 47, -tensionHalfDepth, tensionHalfDepth
    );
    box(
      frameGroup, prefix + 'Tension_Bar_Right',
      6.55, 7.0, 1, 47, -tensionHalfDepth, tensionHalfDepth
    );

    for (const seg of threeByThreeCornerWireSegments) {
      addWireLocal(
        latticeGroup, prefix + seg.name,
        seg.u1, seg.y1, seg.u2, seg.y2,
        seg.zOffset
      );
    }
    let knuckleIndex = 0;
    for (const loop of threeByThreeCornerKnuckleLoops) {
      knuckleIndex++;
      addKnuckleLocal(
        knuckleGroup,
        prefix + 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
        loop.u, loop.y, loop.theta
      );
    }
  }

  function buildThreeByOneBeamPanel(parent, prefix, side) {
    buildThreeByOneStraight(parent, prefix);
    const beamGroup = subGroup(parent, prefix + 'Beam');
    const start = side === 'left' ? [-7.5, 47.5] : [-7.5, 0.5];
    const end = side === 'left' ? [7.5, 0.5] : [7.5, 47.5];
    const dx = end[0] - start[0];
    const dy = end[1] - start[1];
    const length = Math.hypot(dx, dy);
    const theta = Math.atan2(dy, dx);
    N.addCylinder(
      prefix + 'Diagonal_Beam',
      tubeRadius * P, tubeRadius * P, length * P,
      [0, 24 * P, 0],
      metalMat, 12, [0, 0, theta - Math.PI / 2], beamGroup
    );
  }

  // -------------------------------------------------------------------------
  // T junctions and four-way junctions: one single-cell piece per fence height
  // (1, 2 or 3 blocks tall). Each arm reuses the matching corner's 7.5 px arm
  // (frame rails, end tube, tension bar and half of the folded lattice),
  // pivoting on the cell centre. In preview space the T joins the +X, -X and
  // +Z face centres; the four-way junction adds the -Z arm.
  // -------------------------------------------------------------------------
  function junctionHalves(segments, loops) {
    const positive = { wires: [], knuckles: [] };
    const negative = { wires: [], knuckles: [] };
    for (const seg of segments) {
      const parts = splitForCorner(seg);
      if (parts.a) {
        positive.wires.push({
          name: seg.name, x1: parts.a[0], y1: parts.a[1], x2: parts.a[2], y2: parts.a[3],
          zOffset: seg.zOffset
        });
      }
      if (parts.b) {
        negative.wires.push({
          name: seg.name, x1: parts.b[0], y1: parts.b[1], x2: parts.b[2], y2: parts.b[3],
          zOffset: seg.zOffset
        });
      }
    }
    let knuckleIndex = 0;
    for (const loop of loops) {
      if (loop.u >= loopMargin) {
        knuckleIndex++;
        positive.knuckles.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: loop.u, y: loop.y, theta: loop.theta
        });
      } else if (loop.u <= -loopMargin) {
        knuckleIndex++;
        negative.knuckles.push({
          name: 'Knuckle_' + String(knuckleIndex).padStart(2, '0'),
          x: -loop.u, y: loop.y, theta: -loop.theta
        });
      }
    }
    return { positive, negative };
  }

  const junctionArmsT = [
    { tag: 'East', half: 'positive', rot: 0 },
    { tag: 'West', half: 'positive', rot: Math.PI },
    { tag: 'Front', half: 'negative', rot: -Math.PI / 2 }
  ];
  const junctionArmsFour = junctionArmsT.concat([
    { tag: 'Back', half: 'negative', rot: Math.PI / 2 }
  ]);

  function buildJunction(parent, prefix, segments, loops, addArm, arms) {
    const halves = junctionHalves(segments, loops);
    for (const arm of arms) {
      const half = halves[arm.half];
      // Knuckle names are unique per arm; the shared arm helpers append the tag to wires.
      const knuckles = half.knuckles.map((k) => ({
        name: k.name + '_' + arm.tag, x: k.x, y: k.y, theta: k.theta
      }));
      const armGroup = subGroup(parent, prefix + 'Arm_' + arm.tag, [0, 0, 0], arm.rot);
      addArm(armGroup, prefix, arm.tag, half.wires, knuckles);
    }
  }

  function buildWideJunction(parent, prefix, arms) {
    buildJunction(parent, prefix, wideCornerWireSegments, wideCornerKnuckleLoops,
      addWideCornerArmGeometry, arms);
  }

  function buildTallJunction(parent, prefix, arms) {
    buildJunction(parent, prefix, wireSegments, knuckleLoops, addArmGeometry, arms);
  }

  function buildThreeByThreeJunction(parent, prefix, arms) {
    buildJunction(parent, prefix, threeByThreeCornerWireSegments, threeByThreeCornerKnuckleLoops,
      addThreeByThreeCornerArmGeometry, arms);
  }

  const builders = {
    straight: buildStraight,
    inner: (parent, prefix) => buildCorner(parent, prefix, 'inner'),
    outer: (parent, prefix) => buildCorner(parent, prefix, 'outer'),
    leftBeam: (parent, prefix) => buildBeamPanel(parent, prefix, 'left'),
    rightBeam: (parent, prefix) => buildBeamPanel(parent, prefix, 'right'),
    wideStraight: buildWideStraight,
    wideLeftBeam: (parent, prefix) => buildWideBeamPanel(parent, prefix, 'left'),
    wideRightBeam: (parent, prefix) => buildWideBeamPanel(parent, prefix, 'right'),
    wideInnerCorner: (parent, prefix) => buildWideCorner(parent, prefix, 'inner'),
    wideOuterCorner: (parent, prefix) => buildWideCorner(parent, prefix, 'outer'),
    twoByTwoStraight: buildTwoByTwoStraight,
    twoByTwoLeftBeam: (parent, prefix) => buildTwoByTwoBeamPanel(parent, prefix, 'left'),
    twoByTwoRightBeam: (parent, prefix) => buildTwoByTwoBeamPanel(parent, prefix, 'right'),
    threeByThreeStraight: buildThreeByThreeStraight,
    threeByThreeLeftBeam: (parent, prefix) => buildThreeByThreeBeamPanel(parent, prefix, 'left'),
    threeByThreeRightBeam: (parent, prefix) => buildThreeByThreeBeamPanel(parent, prefix, 'right'),
    threeByThreeInnerCorner: (parent, prefix) => buildThreeByThreeCorner(parent, prefix, 'inner'),
    threeByThreeOuterCorner: (parent, prefix) => buildThreeByThreeCorner(parent, prefix, 'outer'),
    threeByOneStraight: buildThreeByOneStraight,
    threeByOneLeftBeam: (parent, prefix) => buildThreeByOneBeamPanel(parent, prefix, 'left'),
    threeByOneRightBeam: (parent, prefix) => buildThreeByOneBeamPanel(parent, prefix, 'right'),
    wideTJunction: (parent, prefix) => buildWideJunction(parent, prefix, junctionArmsT),
    wideFourWayJunction: (parent, prefix) => buildWideJunction(parent, prefix, junctionArmsFour),
    tJunction: (parent, prefix) => buildTallJunction(parent, prefix, junctionArmsT),
    fourWayJunction: (parent, prefix) => buildTallJunction(parent, prefix, junctionArmsFour),
    threeByThreeTJunction: (parent, prefix) => buildThreeByThreeJunction(parent, prefix, junctionArmsT),
    threeByThreeFourWayJunction: (parent, prefix) => buildThreeByThreeJunction(parent, prefix, junctionArmsFour)
  };

  const groupNames = {
    straight: 'ChainLinkFence',
    inner: 'ChainLinkFence_InnerCorner',
    outer: 'ChainLinkFence_OuterCorner',
    leftBeam: 'ChainLinkFence_LeftBeam',
    rightBeam: 'ChainLinkFence_RightBeam',
    wideStraight: 'ChainLinkFence_Wide',
    wideLeftBeam: 'ChainLinkFence_Wide_LeftBeam',
    wideRightBeam: 'ChainLinkFence_Wide_RightBeam',
    wideInnerCorner: 'ChainLinkFence_Wide_InnerCorner',
    wideOuterCorner: 'ChainLinkFence_Wide_OuterCorner',
    twoByTwoStraight: 'ChainLinkFence_2x2',
    twoByTwoLeftBeam: 'ChainLinkFence_2x2_LeftBeam',
    twoByTwoRightBeam: 'ChainLinkFence_2x2_RightBeam',
    threeByThreeStraight: 'ChainLinkFence_3x3',
    threeByThreeLeftBeam: 'ChainLinkFence_3x3_LeftBeam',
    threeByThreeRightBeam: 'ChainLinkFence_3x3_RightBeam',
    threeByThreeInnerCorner: 'ChainLinkFence_3x3_InnerCorner',
    threeByThreeOuterCorner: 'ChainLinkFence_3x3_OuterCorner',
    threeByOneStraight: 'ChainLinkFence_3x1',
    threeByOneLeftBeam: 'ChainLinkFence_3x1_LeftBeam',
    threeByOneRightBeam: 'ChainLinkFence_3x1_RightBeam',
    wideTJunction: 'ChainLinkFence_Wide_TJunction',
    wideFourWayJunction: 'ChainLinkFence_Wide_FourWayJunction',
    tJunction: 'ChainLinkFence_TJunction',
    fourWayJunction: 'ChainLinkFence_FourWayJunction',
    threeByThreeTJunction: 'ChainLinkFence_3x3_TJunction',
    threeByThreeFourWayJunction: 'ChainLinkFence_3x3_FourWayJunction'
  };
  const prefixes = {
    straight: 'Straight_',
    inner: 'Inner_',
    outer: 'Outer_',
    leftBeam: 'LeftBeam_',
    rightBeam: 'RightBeam_',
    wideStraight: 'Wide_',
    wideLeftBeam: 'WideLeftBeam_',
    wideRightBeam: 'WideRightBeam_',
    wideInnerCorner: 'WideInnerCorner_',
    wideOuterCorner: 'WideOuterCorner_',
    twoByTwoStraight: 'TwoByTwo_',
    twoByTwoLeftBeam: 'TwoByTwoLeftBeam_',
    twoByTwoRightBeam: 'TwoByTwoRightBeam_',
    threeByThreeStraight: 'ThreeByThree_',
    threeByThreeLeftBeam: 'ThreeByThreeLeftBeam_',
    threeByThreeRightBeam: 'ThreeByThreeRightBeam_',
    threeByThreeInnerCorner: 'ThreeByThreeInnerCorner_',
    threeByThreeOuterCorner: 'ThreeByThreeOuterCorner_',
    threeByOneStraight: 'ThreeByOne_',
    threeByOneLeftBeam: 'ThreeByOneLeftBeam_',
    threeByOneRightBeam: 'ThreeByOneRightBeam_',
    wideTJunction: 'WideTJunction_',
    wideFourWayJunction: 'WideFourWayJunction_',
    tJunction: 'TJunction_',
    fourWayJunction: 'FourWayJunction_',
    threeByThreeTJunction: 'ThreeByThreeTJunction_',
    threeByThreeFourWayJunction: 'ThreeByThreeFourWayJunction_'
  };
  const rowOrder = [
    ['straight', -3.0],
    ['inner', -1.5],
    ['outer', 0],
    ['leftBeam', 1.5],
    ['rightBeam', 3.0]
  ];
  const wideRowOrder = [
    ['wideStraight', -2.5],
    ['wideLeftBeam', 0],
    ['wideRightBeam', 2.5]
  ];
  const wideCornerRowOrder = [
    ['wideInnerCorner', -0.65],
    ['wideOuterCorner', 0.9]
  ];
  const twoByTwoRowOrder = [
    ['twoByTwoStraight', -2.5],
    ['twoByTwoLeftBeam', 0],
    ['twoByTwoRightBeam', 2.5]
  ];
  const threeByThreeRowOrder = [
    ['threeByThreeStraight', -3.3],
    ['threeByThreeLeftBeam', 0],
    ['threeByThreeRightBeam', 3.3]
  ];
  const threeByThreeCornerRowOrder = [
    ['threeByThreeInnerCorner', -0.65],
    ['threeByThreeOuterCorner', 0.9]
  ];
  const threeByOneRowOrder = [
    ['threeByOneStraight', -1.6],
    ['threeByOneLeftBeam', 0],
    ['threeByOneRightBeam', 1.6]
  ];
  const wideJunctionRowOrder = [
    ['wideTJunction', -1.0],
    ['wideFourWayJunction', 1.0]
  ];
  const junctionRowOrder = [
    ['tJunction', -1.0],
    ['fourWayJunction', 1.0]
  ];
  const threeByThreeJunctionRowOrder = [
    ['threeByThreeTJunction', -1.0],
    ['threeByThreeFourWayJunction', 1.0]
  ];

  let currentMode = 'junctionRow';

  function show(mode = 'junctionRow') {
    const rows = {
      row: rowOrder,
      wideRow: wideRowOrder,
      wideCornerRow: wideCornerRowOrder,
      twoByTwoRow: twoByTwoRowOrder,
      threeByThreeRow: threeByThreeRowOrder,
      threeByThreeCornerRow: threeByThreeCornerRowOrder,
      threeByOneRow: threeByOneRowOrder,
      wideJunctionRow: wideJunctionRowOrder,
      junctionRow: junctionRowOrder,
      threeByThreeJunctionRow: threeByThreeJunctionRowOrder
    };
    const target = (builders[mode] || rows[mode]) ? mode : 'junctionRow';
    N.clearModel();
    if (rows[target]) {
      for (const [piece, offset] of rows[target]) {
        builders[piece](N.addGroup(groupNames[piece], [offset, 0, 0]), prefixes[piece]);
      }
      if (target === 'row') {
        N.camera.position.set(4.6, 2.7, 8.2);
        N.controls.target.set(0, 1.0, 0);
      } else if (target === 'wideRow') {
        N.camera.position.set(3.6, 2.0, 7.2);
        N.controls.target.set(0.15, 0.5, 0);
      } else if (target === 'wideCornerRow') {
        N.camera.position.set(2.3, 1.6, 4.0);
        N.controls.target.set(0.1, 0.5, 0.2);
      } else if (target === 'twoByTwoRow') {
        N.camera.position.set(4.2, 2.8, 8.2);
        N.controls.target.set(0.15, 1.0, 0);
      } else if (target === 'threeByThreeRow') {
        N.camera.position.set(5.4, 3.45, 9.8);
        N.controls.target.set(0.25, 1.5, 0);
      } else if (target === 'threeByThreeCornerRow') {
        N.camera.position.set(2.9, 2.6, 6.2);
        N.controls.target.set(0.1, 1.5, 0.2);
      } else if (target === 'wideJunctionRow') {
        N.camera.position.set(3.4, 2.1, 5.2);
        N.controls.target.set(0, 0.5, 0.15);
      } else if (target === 'junctionRow') {
        N.camera.position.set(3.7, 2.7, 6.2);
        N.controls.target.set(0, 1.0, 0.15);
      } else if (target === 'threeByThreeJunctionRow') {
        N.camera.position.set(4.1, 3.5, 7.6);
        N.controls.target.set(0, 1.5, 0.2);
      } else {
        N.camera.position.set(3.6, 2.8, 6.8);
        N.controls.target.set(0.1, 1.5, 0);
      }
      N.controls.update();
    } else {
      builders[target](N.addGroup(groupNames[target], [0, 0, 0]), prefixes[target]);
      if (target === 'wideStraight' || target === 'wideLeftBeam' || target === 'wideRightBeam') {
        N.camera.position.set(2.0, 1.35, 3.7);
        N.controls.target.set(0, 0.5, 0);
        N.controls.update();
      } else if (target === 'wideInnerCorner' || target === 'wideOuterCorner') {
        N.camera.position.set(1.9, 1.4, 3.3);
        N.controls.target.set(0.15, 0.5, 0.15);
        N.controls.update();
      } else if (target === 'twoByTwoStraight' || target === 'twoByTwoLeftBeam'
          || target === 'twoByTwoRightBeam') {
        N.camera.position.set(2.8, 2.0, 5.0);
        N.controls.target.set(0, 1.0, 0);
        N.controls.update();
      } else if (target === 'threeByThreeStraight' || target === 'threeByThreeLeftBeam'
          || target === 'threeByThreeRightBeam') {
        N.camera.position.set(4.2, 3.4, 8.4);
        N.controls.target.set(0, 1.5, 0);
        N.controls.update();
      } else if (target === 'threeByThreeInnerCorner' || target === 'threeByThreeOuterCorner') {
        N.camera.position.set(2.9, 2.5, 6.3);
        N.controls.target.set(0.15, 1.5, 0.15);
        N.controls.update();
      } else if (target === 'threeByOneStraight' || target === 'threeByOneLeftBeam'
          || target === 'threeByOneRightBeam') {
        N.camera.position.set(2.4, 2.4, 5.8);
        N.controls.target.set(0, 1.5, 0);
        N.controls.update();
      } else if (target === 'wideTJunction' || target === 'wideFourWayJunction') {
        N.camera.position.set(1.9, 1.5, 3.2);
        N.controls.target.set(0.05, 0.5, 0.15);
        N.controls.update();
      } else if (target === 'tJunction' || target === 'fourWayJunction') {
        N.camera.position.set(2.3, 2.1, 4.1);
        N.controls.target.set(0.05, 1.0, 0.15);
        N.controls.update();
      } else if (target === 'threeByThreeTJunction' || target === 'threeByThreeFourWayJunction') {
        N.camera.position.set(3.1, 3.0, 5.8);
        N.controls.target.set(0.05, 1.5, 0.2);
        N.controls.update();
      } else {
        N.resetView();
      }
    }
    N.applySurfaceUVs();
    N.updateStats();
    currentMode = target;
    return target;
  }

  N.chainFence = {
    pieces: ['straight', 'inner', 'outer', 'leftBeam', 'rightBeam',
      'wideStraight', 'wideLeftBeam', 'wideRightBeam',
      'wideInnerCorner', 'wideOuterCorner',
      'twoByTwoStraight', 'twoByTwoLeftBeam', 'twoByTwoRightBeam',
      'threeByThreeStraight', 'threeByThreeLeftBeam', 'threeByThreeRightBeam',
      'threeByThreeInnerCorner', 'threeByThreeOuterCorner',
      'threeByOneStraight', 'threeByOneLeftBeam', 'threeByOneRightBeam',
      'wideTJunction', 'wideFourWayJunction',
      'tJunction', 'fourWayJunction',
      'threeByThreeTJunction', 'threeByThreeFourWayJunction'],
    rows: ['row', 'wideRow', 'wideCornerRow', 'twoByTwoRow',
      'threeByThreeRow', 'threeByThreeCornerRow', 'threeByOneRow',
      'wideJunctionRow', 'junctionRow', 'threeByThreeJunctionRow'],
    groupNames,
    get current() { return currentMode; },
    show
  };

  show('junctionRow');
})();
