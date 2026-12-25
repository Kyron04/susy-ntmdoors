// NTM Doors preview workshop - crude air vent hatch template for review only.
// Not registered in the mod. 1 unit = 1 block. Wall plane is z = 0, front is +Z.
// Black Mesa style: grey metal frame, wide recessed opening and thin horizontal louvres.
(() => {
  const N = window.NTM;
  const THREE = N.THREE;
  const M = N.materials;

  function pixelNoise(x, y, seed) {
    let n = (Math.imul(x, 374761393) + Math.imul(y, 668265263) +
      Math.imul(seed, 1442695041)) | 0;
    n = n ^ (n >>> 13);
    n = (Math.imul(n, 1103515245) + 12345) | 0;
    return ((n >>> 0) % 1000) / 1000;
  }

  function applyTexture(mat, image) {
    const canvas = document.createElement('canvas');
    canvas.width = 16;
    canvas.height = 16;
    const ctx = canvas.getContext('2d');
    ctx.putImageData(image, 0, 0);
    const texture = new THREE.CanvasTexture(canvas);
    texture.wrapS = THREE.RepeatWrapping;
    texture.wrapT = THREE.RepeatWrapping;
    texture.magFilter = THREE.NearestFilter;
    texture.minFilter = THREE.NearestFilter;
    texture.colorSpace = THREE.SRGBColorSpace;
    mat.map = texture;
    mat.color.setHex(0xffffff);
    mat.metalness = 0.35;
    mat.roughness = 0.8;
    mat.envMapIntensity = 0.35;
    mat.needsUpdate = true;
  }

  function flatTexture(mat, r, g, b) {
    const image = new ImageData(16, 16);
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        const i = (y * 16 + x) * 4;
        image.data[i] = r;
        image.data[i + 1] = g;
        image.data[i + 2] = b;
        image.data[i + 3] = 255;
      }
    }
    applyTexture(mat, image);
  }

  function frameTexture(mat, r, g, b, seed) {
    const image = new ImageData(16, 16);
    for (let y = 0; y < 16; y++) {
      for (let x = 0; x < 16; x++) {
        // Matte dark coated-metal housing: faint vertical brushing and a soft bevel.
        const column = pixelNoise(x, 0, seed + 3) - 0.5;
        const fine = pixelNoise(x, y, seed) - 0.5;
        let delta = column * 6 + fine * 2;
        if (y === 0) delta += 4;
        if (y === 15) delta -= 4;
        if (x === 0) delta += 2;
        if (x === 15) delta -= 2;
        const i = (y * 16 + x) * 4;
        image.data[i] = Math.max(0, Math.min(255, Math.round(r + delta)));
        image.data[i + 1] = Math.max(0, Math.min(255, Math.round(g + delta)));
        image.data[i + 2] = Math.max(0, Math.min(255, Math.round(b + delta)));
        image.data[i + 3] = 255;
      }
    }
    applyTexture(mat, image);
  }

  frameTexture(M.steelDark, 52, 56, 60, 11);
  flatTexture(M.steel, 138, 138, 138);
  flatTexture(M.steelLight, 152, 154, 156);
  const frameMat = M.steelDark;
  const grilleMat = M.steel;
  const lightMat = M.steelLight;

  N.setReference('off');

  // Preview-only wall backing around the 0.89 x 0.89 opening. Added directly to the
  // scene, not N.model, so it is not part of the exported OBJ.
  const wallMat = new THREE.MeshStandardMaterial({
    color: 0x2a3037,
    metalness: 0.08,
    roughness: 0.86
  });
  wallMat.name = 'PreviewWall';
  const wallParts = [
    [[-1.55, -0.55, -0.14], [-0.445, 1.55, 0.0]],
    [[0.445, -0.55, -0.14], [1.55, 1.55, 0.0]],
    [[-0.445, 0.945, -0.14], [0.445, 1.55, 0.0]],
    [[-0.445, -0.55, -0.14], [0.445, 0.055, 0.0]]
  ];
  wallParts.forEach(([from, to], i) => {
    const mesh = new THREE.Mesh(
      new THREE.BoxGeometry(to[0] - from[0], to[1] - from[1], to[2] - from[2]),
      wallMat
    );
    mesh.name = `PreviewWall_${i}`;
    mesh.position.set((from[0] + to[0]) / 2, (from[1] + to[1]) / 2, (from[2] + to[2]) / 2);
    mesh.receiveShadow = true;
    mesh.castShadow = true;
    N.model.parent.add(mesh);
  });

  // Outer frame: 1 x 1 block footprint, thin 0.055 rails, 0.09 block deep.
  const frame = N.addGroup('Vent_Frame', [0, 0, 0]);
  N.addBoxFromTo('Vent_Frame_Left', [-0.50, 0.00, 0.00], [-0.445, 1.00, 0.09],
    frameMat, frame);
  N.addBoxFromTo('Vent_Frame_Right', [0.445, 0.00, 0.00], [0.50, 1.00, 0.09],
    frameMat, frame);
  N.addBoxFromTo('Vent_Frame_Top', [-0.445, 0.945, 0.00], [0.445, 1.00, 0.09],
    frameMat, frame);
  N.addBoxFromTo('Vent_Frame_Bottom', [-0.445, 0.00, 0.00], [0.445, 0.055, 0.09],
    frameMat, frame);
  // Narrow steel lip framing the wider opening.
  N.addBoxFromTo('Vent_Frame_LipLeft', [-0.445, 0.055, 0.06], [-0.425, 0.945, 0.105],
    grilleMat, frame);
  N.addBoxFromTo('Vent_Frame_LipRight', [0.425, 0.055, 0.06], [0.445, 0.945, 0.105],
    grilleMat, frame);
  N.addBoxFromTo('Vent_Frame_LipTop', [-0.425, 0.925, 0.06], [0.425, 0.945, 0.105],
    grilleMat, frame);
  N.addBoxFromTo('Vent_Frame_LipBottom', [-0.425, 0.055, 0.06], [0.425, 0.075, 0.105],
    grilleMat, frame);

  // No rear duct housing: the vent is just the frame and hinged grille over the wall sheet.

  // Fixed hinge knuckles on the left frame edge - steel only, no yellow accents.
  N.addCylinder('Vent_HingeTop', 0.024, 0.024, 0.13, [-0.458, 0.74, 0.105],
    grilleMat, 12, [0, 0, 0], frame);
  N.addCylinder('Vent_HingeBottom', 0.024, 0.024, 0.13, [-0.458, 0.26, 0.105],
    grilleMat, 12, [0, 0, 0], frame);
  // Fixed dark latch keeper on the right frame edge.
  N.addBoxFromTo('Vent_LatchPlate', [0.445, 0.445, 0.075], [0.495, 0.555, 0.105],
    frameMat, frame);

  // Hinged grille door. Local coordinates are relative to the left-edge pivot.
  const pivot = [-0.435, 0.50, 0.11];
  const grille = N.addGroup('Vent_Grille', pivot);
  const localBox = (name, from, to, mat) => N.addBoxFromTo(name,
    [from[0] - pivot[0], from[1] - pivot[1], from[2] - pivot[2]],
    [to[0] - pivot[0], to[1] - pivot[1], to[2] - pivot[2]], mat, grille);

  // Door leaf outer frame with thin stiles; inner clear width 0.82 blocks.
  localBox('Vent_Grille_StileLeft', [-0.435, 0.065, 0.085], [-0.410, 0.935, 0.125],
    grilleMat);
  localBox('Vent_Grille_StileRight', [0.410, 0.065, 0.085], [0.435, 0.935, 0.125],
    grilleMat);
  localBox('Vent_Grille_RailTop', [-0.410, 0.910, 0.085], [0.410, 0.935, 0.125],
    grilleMat);
  localBox('Vent_Grille_RailBottom', [-0.410, 0.065, 0.085], [0.410, 0.090, 0.125],
    grilleMat);

  // Seven thin louvres spanning the full inner width and touching both stiles.
  function addLouver(name, centerY) {
    const mesh = new THREE.Mesh(
      new THREE.BoxGeometry(0.824, 0.018, 0.042),
      grilleMat
    );
    mesh.name = name;
    mesh.position.set(0.0 - pivot[0], centerY - pivot[1], 0.108 - pivot[2]);
    mesh.rotation.x = 0.32;
    mesh.castShadow = true;
    mesh.receiveShadow = true;
    grille.add(mesh);
    N.updateStats();
    return mesh;
  }
  [0.20, 0.30, 0.40, 0.50, 0.60, 0.70, 0.80].forEach((cy, i) => {
    addLouver(`Vent_Grille_Louver_${i + 1}`, cy);
  });

  // Door-side hinge barrels.
  N.addCylinder('Vent_Grille_HingeTop', 0.026, 0.026, 0.09,
    [0.0, 0.24, 0.0], lightMat, 12, [0, 0, 0], grille);
  N.addCylinder('Vent_Grille_HingeBottom', 0.026, 0.026, 0.09,
    [0.0, -0.24, 0.0], lightMat, 12, [0, 0, 0], grille);

  let open = false;
  function setOpen(value) {
    open = Boolean(value);
    grille.rotation.y = open ? -Math.PI / 2 : 0;
  }
  setOpen(false);
  window.addEventListener('keydown', (event) => {
    if (event.key === 'o' || event.key === 'O') setOpen(!open);
  });
  N.vent = { grille, pivot, setOpen, isOpen: () => open };

  // Match the Blockbench UVs: one texture tile per 16 units, scaled to each face's real size.
  N.model.traverse((object) => {
    if (!object.isMesh || !object.geometry) return;
    const geometry = object.geometry;
    const uv = geometry.getAttribute('uv');
    if (!uv) return;
    if (geometry.type === 'BoxGeometry') {
      const { width, height, depth } = geometry.parameters;
      const scales = [
        [depth, height], [depth, height],
        [width, depth], [width, depth],
        [width, height], [width, height]
      ];
      for (let face = 0; face < 6; face++) {
        const [su, sv] = scales[face];
        for (let i = 0; i < 4; i++) {
          const idx = face * 4 + i;
          uv.setXY(idx, uv.getX(idx) * su, uv.getY(idx) * sv);
        }
      }
      uv.needsUpdate = true;
    } else if (geometry.type === 'CylinderGeometry') {
      const { radiusTop, radiusBottom, height } = geometry.parameters;
      const circumference = 2 * Math.PI * Math.max(radiusTop, radiusBottom);
      for (let i = 0; i < uv.count; i++) {
        uv.setXY(i, uv.getX(i) * circumference, uv.getY(i) * height);
      }
      uv.needsUpdate = true;
    }
  });

  // Neutral preview lighting so the grey metal review is not tinted by the workshop's warm rim.
  N.scene.traverse((object) => {
    if (object.isPointLight) {
      object.color.setHex(0xb8c8dc);
      object.intensity = 7;
    }
  });

  // Frame the review view.
  N.camera.position.set(2.35, 1.95, 3.75);
  N.controls.target.set(0, 0.52, 0);
  N.controls.update();
})();
