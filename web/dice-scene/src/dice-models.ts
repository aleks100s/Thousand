import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { designColors } from './design-tokens';
import { createFaceTextures, createPipTextures } from './dice-textures';
import { faceNormals, orientationFor, pipOrientationFor } from './orientation';

const diceColors = {
  standard: { body: '#fffdf4', pip: '#202625' },
  inverted: { body: '#101212', pip: '#fffdf4' },
  wooden: { body: '#c8945e', pip: '#302015' },
  red: { body: '#c51e32', pip: '#151515' },
  starry: { body: '#101212', pip: '#ffc656' },
  winter: { body: '#8ed6e8', pip: '#17536b' },
  roman: { body: '#801b29', pip: '#ffd978' },
  digital: { body: '#202629', pip: '#ff4a3e' },
  spider: { body: '#e4e0d5', pip: '#ffffff' },
  space: { body: '#101b49', pip: '#ffffff' },
  brick: { body: '#a44d39', pip: '#ffffff' },
  cake: { body: '#f5d2ad', pip: '#ffffff' },
  brass: { body: '#bb8c46', pip: '#ffffff' },
  building_blocks: { body: '#0873bc', pip: '#ffffff' },
  fire: { body: '#e75e22', pip: '#151515' },
  iron: { body: '#9ea3a8', pip: '#535c66' },
  rotten: { body: '#f4eedd', pip: '#ffffff' },
  shine: { body: '#dfab3c', pip: '#bceaff' },
  monster: { body: '#7d4877', pip: '#ffffff' },
  classic: { body: '#fffdf4', pip: '#c51e32' },
  mystic: { body: '#69369a', pip: '#8cea50' },
  fluffy: { body: '#e4b58f', pip: '#ffffff' },
  plush: { body: '#a3d8d1', pip: '#ffffff' },
  bone: { body: '#d9c3a0', pip: '#ffffff' },
  toy: { body: '#ffffff', pip: '#1e2c55' },
  glass: { body: '#cce8ed', pip: '#000000' },
  transparent: { body: '#eaf8ff', pip: '#000000' },
  love: { body: '#f5a6c7', pip: '#c41638' },
  flower: { body: '#2c673c', pip: '#ffffff' },
  mummy: { body: '#cbb18a', pip: '#ffffff' },
  luck: { body: '#dfab3c', pip: '#14684b' },
  leopard: { body: '#d6a467', pip: '#392318' },
};
const toyFaceColors = ['#f87171', '#ffd359', '#6ad49f', '#63c8f4', '#b38cf0', '#ff9dc4'];
export type DiceSkin = keyof typeof diceColors;
const scoringColors: Record<DiceSkin, string> = {
  standard: designColors.Scoring,
  inverted: '#E5F0F0',
  wooden: '#E9B878',
  red: '#F05A68',
  starry: '#FFC656',
  winter: '#8ED6E8',
  roman: '#FFD978',
  digital: '#FF4A3E',
  spider: '#C9D0D0',
  space: '#62E6DF',
  brick: '#E8896E',
  cake: '#F47A9B',
  brass: '#E2BC6C',
  building_blocks: '#FFD359',
  fire: '#FF9B42',
  iron: '#B8CBD7',
  rotten: '#A4BD6B',
  shine: '#FFE08A',
  monster: '#D58BCB',
  classic: '#EF6673',
  mystic: '#8CEA50',
  fluffy: '#F3C39D',
  plush: '#A3E4DA',
  bone: '#E9D5B3',
  toy: '#63C8F4',
  glass: '#A8E5F0',
  transparent: '#D8E4E8',
  love: '#F5A6C7',
  flower: '#8DCE88',
  mummy: '#E2C79C',
  luck: '#58C792',
  leopard: '#E9B86F',
};

const cornerRadius = .09;

/** Vertical extent of the rotated inner box plus its rounded shell. */
export function dieHalfHeight(rotation: THREE.Quaternion) {
  const up = new THREE.Vector3(0, 1, 0).applyQuaternion(rotation.clone().invert());
  return (.5 - cornerRadius) * up.manhattanLength() + cornerRadius;
}

export function createDiceModels(renderer: THREE.WebGLRenderer, onFaceTextureLoad: (texture: THREE.Texture) => void) {
  const geometry = new RoundedBoxGeometry(1, 1, 1, 4, cornerRadius);
  const vertices = geometry.getAttribute('position');
  const toyColors = new THREE.Float32BufferAttribute(new Float32Array(vertices.count * 3), 3);
  // Rounded box groups are ordered +X, -X, +Y, -Y, +Z, -Z.
  const valuesByGroup = [2, 5, 1, 6, 3, 4];
  geometry.groups.forEach(({ start, count }, group) => {
    const color = new THREE.Color(toyFaceColors[valuesByGroup[group] - 1]);
    for (let index = start; index < start + count; index++) {
      toyColors.setXYZ(index, color.r, color.g, color.b);
    }
  });
  geometry.setAttribute('color', toyColors);
  const silhouetteVertices = [...new Map(Array.from({ length: vertices.count }, (_, i) => {
    const point = new THREE.Vector3().fromBufferAttribute(vertices, i);
    return [point.toArray().map(v => v.toFixed(5)).join(','), point] as const;
  })).values()];
  const bodyMaterial = new THREE.MeshStandardMaterial({ color: '#fffdf4', roughness: .28, metalness: .02 });
  // Nested back-face shells create a bright silhouette without a bloom pass or an idle render loop.
  const haloMaterials = [.55, .34, .2, .11, .05, .02].map(opacity => new THREE.MeshBasicMaterial({
    color: designColors.Scoring, transparent: true, opacity, side: THREE.BackSide, depthWrite: false, toneMapped: false,
  }));
  const pipMaterial = new THREE.MeshStandardMaterial({ color: '#202625', roughness: .6 });
  const faceTextures: Partial<Record<DiceSkin, THREE.Texture>> = createFaceTextures(
    Math.min(renderer.capabilities.getMaxAnisotropy(), 4), diceColors.love.body, onFaceTextureLoad,
  );
  const roundPipGeometry = new THREE.CircleGeometry(.075, 20);
  const pipTextures: Partial<Record<DiceSkin, THREE.Texture>> = createPipTextures();

  const eyeRadius = .105;
  const eyeGeometry = new THREE.SphereGeometry(eyeRadius, 20, 8, 0, Math.PI * 2, 0, Math.PI / 2)
    .rotateX(Math.PI / 2)
    .scale(1, 1, .38);
  const eyePositions = eyeGeometry.getAttribute('position');
  const eyeUVs = eyeGeometry.getAttribute('uv');
  // Project the iris straight onto the dome so its pupil stays upright.
  for (let index = 0; index < eyePositions.count; index++) {
    eyeUVs.setXY(index, .5 + eyePositions.getX(index) / (2 * eyeRadius), .5 + eyePositions.getY(index) / (2 * eyeRadius));
  }

  const starShape = new THREE.Shape();
  for (let index = 0; index < 10; index++) {
    const angle = Math.PI / 2 + index * Math.PI / 5;
    const radius = index % 2 === 0 ? .105 : .046;
    const x = Math.cos(angle) * radius, y = Math.sin(angle) * radius;
    if (index === 0) starShape.moveTo(x, y);
    else starShape.lineTo(x, y);
  }
  starShape.closePath();
  const heartShape = new THREE.Shape();
  heartShape.moveTo(0, .48);
  heartShape.bezierCurveTo(-.55, 1.23, -1.23, .8, -1, .19);
  heartShape.bezierCurveTo(-.83, -.25, -.29, -.69, 0, -.94);
  heartShape.bezierCurveTo(.29, -.69, .83, -.25, 1, .19);
  heartShape.bezierCurveTo(1.23, .8, .55, 1.23, 0, .48);
  heartShape.closePath();
  const cloverShape = new THREE.Shape();
  cloverShape.moveTo(0, .3);
  cloverShape.bezierCurveTo(.42, 1.2, 1.3, .82, .93, .31);
  cloverShape.quadraticCurveTo(.72, .02, .28, .02);
  cloverShape.bezierCurveTo(1.19, .08, 1.17, -.88, .6, -.75);
  cloverShape.quadraticCurveTo(.3, -.69, .04, -.26);
  cloverShape.quadraticCurveTo(-.04, -.77, -.5, -.99);
  cloverShape.lineTo(-.62, -.82);
  cloverShape.quadraticCurveTo(-.28, -.65, -.19, -.25);
  cloverShape.bezierCurveTo(-.6, -1.02, -1.32, -.67, -.91, -.16);
  cloverShape.quadraticCurveTo(-.72, .09, -.31, .03);
  cloverShape.bezierCurveTo(-1.22, .15, -1.22, 1.03, -.61, .89);
  cloverShape.quadraticCurveTo(-.27, .84, 0, .3);
  cloverShape.closePath();
  const leopardSpot = new THREE.Shape([
    [-.91, -.14], [-.75, -.53], [-.36, -.78], [.04, -.77], [.35, -.93],
    [.72, -.77], [.94, -.42], [.85, -.03], [.68, .17], [.7, .49],
    [.44, .75], [.03, .86], [-.43, .73], [-.78, .48], [-.99, .13],
  ].map(([x, y]) => new THREE.Vector2(x, -y)));
  leopardSpot.closePath();
  const pipGeometries: Partial<Record<DiceSkin, THREE.BufferGeometry>> = {
    starry: new THREE.ShapeGeometry(starShape),
    iron: new THREE.CylinderGeometry(.077, .094, .038, 6)
      .rotateX(Math.PI / 2)
      .translate(0, 0, .015),
    rotten: new THREE.CircleGeometry(.092, 24),
    shine: new THREE.OctahedronGeometry(.105).scale(.9, 1, .34).translate(0, 0, .024),
    monster: eyeGeometry,
    fluffy: eyeGeometry,
    plush: new THREE.CylinderGeometry(.096, .105, .026, 24)
      .rotateX(Math.PI / 2)
      .translate(0, 0, .01),
    bone: new THREE.PlaneGeometry(.227, .227),
    love: new THREE.ShapeGeometry(heartShape).scale(.105, .105, 1),
    flower: new THREE.PlaneGeometry(.23, .23),
    mummy: new THREE.PlaneGeometry(.275, .275),
    spider: new THREE.PlaneGeometry(.24, .24),
    space: new THREE.PlaneGeometry(.24, .24),
    brick: new THREE.PlaneGeometry(.23, .23),
    cake: new THREE.PlaneGeometry(.29, .29),
    brass: new THREE.CircleGeometry(.085, 24),
    building_blocks: new THREE.BoxGeometry(.17, .17, .045).translate(0, 0, .0225),
    luck: new THREE.ShapeGeometry(cloverShape).scale(.11, .11, 1),
    leopard: new THREE.ShapeGeometry(leopardSpot).scale(.099, .099, 1),
  };
  let pipGeometry: THREE.BufferGeometry = roundPipGeometry;
  let pips: THREE.Mesh[] = [];
  let numerals: THREE.Mesh[] = [];
  const numeralGeometry = new THREE.PlaneGeometry(.72, .72);
  const numeralMaterials = ['I', 'II', 'III', 'IV', 'V', 'VI'].map(numeral => {
    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = 256;
    const context = canvas.getContext('2d')!;
    context.fillStyle = '#ffd978';
    context.font = 'bold 180px Georgia, serif';
    context.textAlign = 'center';
    context.textBaseline = 'middle';
    context.fillText(numeral, 128, 132, 220);
    const texture = new THREE.CanvasTexture(canvas);
    texture.colorSpace = THREE.SRGBColorSpace;
    return new THREE.MeshBasicMaterial({ map: texture, transparent: true, depthWrite: false });
  });
  const digitalSegments = [
    [[.35, .22], [.65, .22]], [[.69, .26], [.69, .46]],
    [[.69, .54], [.69, .74]], [[.35, .78], [.65, .78]],
    [[.31, .54], [.31, .74]], [[.31, .26], [.31, .46]],
    [[.35, .5], [.65, .5]],
  ];
  const digitalDigits = [[1, 2], [0, 1, 6, 4, 3], [0, 1, 6, 2, 3],
    [5, 6, 1, 2], [0, 5, 6, 2, 3], [0, 5, 6, 4, 2, 3]];
  const digitalMaterials = digitalDigits.map(segments => {
    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = 256;
    const context = canvas.getContext('2d')!;
    context.strokeStyle = '#ff4a3e';
    context.lineWidth = 256 * .075;
    context.lineCap = 'square';
    segments.forEach(index => {
      const [start, end] = digitalSegments[index];
      context.beginPath();
      context.moveTo(start[0] * 256, start[1] * 256);
      context.lineTo(end[0] * 256, end[1] * 256);
      context.stroke();
    });
    const texture = new THREE.CanvasTexture(canvas);
    texture.colorSpace = THREE.SRGBColorSpace;
    return new THREE.MeshBasicMaterial({ map: texture, transparent: true, depthWrite: false });
  });

  function applySkin(skin?: DiceSkin) {
    const selectedSkin = skin ?? 'standard';
    haloMaterials.forEach(material => material.color.set(scoringColors[selectedSkin] ?? scoringColors.standard));
    const numbered = selectedSkin === 'roman' || selectedSkin === 'digital';
    pips.forEach(pip => { pip.visible = !numbered; });
    numerals.forEach((numeral, index) => {
      numeral.visible = numbered;
      if (numbered) numeral.material = (selectedSkin === 'digital' ? digitalMaterials : numeralMaterials)[index % 6];
    });
    const colors = diceColors[selectedSkin] ?? diceColors.standard;
    const iron = selectedSkin === 'iron';
    const shine = selectedSkin === 'shine';
    const gold = shine || selectedSkin === 'luck' || selectedSkin === 'brass';
    const fluffy = selectedSkin === 'fluffy';
    const toy = selectedSkin === 'toy';
    const glass = selectedSkin === 'glass' || selectedSkin === 'transparent';
    const fabric = fluffy || selectedSkin === 'plush' || selectedSkin === 'leopard';
    const texture = faceTextures[selectedSkin];
    const map = texture?.image ? texture : null;
    if (bodyMaterial.map !== map || bodyMaterial.vertexColors !== toy || bodyMaterial.transparent !== glass) {
      bodyMaterial.map = map;
      bodyMaterial.vertexColors = toy;
      bodyMaterial.transparent = glass;
      bodyMaterial.depthWrite = !glass;
      bodyMaterial.bumpMap = fabric ? map : null;
      bodyMaterial.bumpScale = .025;
      bodyMaterial.needsUpdate = true;
    }
    bodyMaterial.color.set(map ? diceColors.standard.body : colors.body);
    bodyMaterial.opacity = selectedSkin === 'transparent' ? .06 : glass ? .76 : 1;
    bodyMaterial.roughness = fabric ? .86 : gold ? .32 : texture ? .64 : .28;
    if (glass || selectedSkin === 'winter') bodyMaterial.roughness = .1;
    bodyMaterial.metalness = gold ? .43 : iron ? .24 : texture ? 0 : .02;
    pipMaterial.color.set(colors.pip);
    const pipMap = pipTextures[selectedSkin] ?? null;
    if (pipMaterial.map !== pipMap) {
      pipMaterial.map = pipMap;
      pipMaterial.needsUpdate = true;
    }
    pipMaterial.roughness = shine || fluffy || selectedSkin === 'monster' ? .18 : iron ? .35 : .6;
    pipMaterial.metalness = iron ? .3 : 0;
    pipMaterial.alphaTest = selectedSkin === 'bone' || selectedSkin === 'flower' || selectedSkin === 'mummy' || selectedSkin === 'spider' || selectedSkin === 'space' || selectedSkin === 'brick' || selectedSkin === 'cake' ? .35 : 0;
    const nextPipGeometry = pipGeometries[selectedSkin] ?? roundPipGeometry;
    if (nextPipGeometry !== pipGeometry) {
      pipGeometry = nextPipGeometry;
      pips.forEach(pip => { pip.geometry = pipGeometry; });
    }
  }

  const patterns: [number, number][][] = [
    [[0, 0]], [[-.23, .23], [.23, -.23]],
    [[-.23, .23], [0, 0], [.23, -.23]],
    [[-.23, .23], [.23, .23], [-.23, -.23], [.23, -.23]],
    [[-.23, .23], [.23, .23], [0, 0], [-.23, -.23], [.23, -.23]],
    [[-.23, .25], [.23, .25], [-.23, 0], [.23, 0], [-.23, -.25], [.23, -.25]],
  ];

  function buildDice(values: number[], skin?: DiceSkin, scoringIndices?: number[]) {
    const halos: THREE.Group[] = [];
    pips = [];
    numerals = [];
    const dice = values.map((value, index) => {
      const die = new THREE.Group();
      const settledRotation = orientationFor(value);
      const body = new THREE.Mesh(geometry, bodyMaterial);
      body.castShadow = true;
      body.receiveShadow = true;
      die.add(body);
      const halo = new THREE.Group();
      halo.visible = false;
      if (scoringIndices?.includes(index)) {
        haloMaterials.forEach((material, layer) => {
          const shell = new THREE.Mesh(geometry, material);
          shell.scale.setScalar(1.05 + layer * .045);
          shell.renderOrder = 1;
          halo.add(shell);
        });
      }
      die.add(halo);
      halos.push(halo);
      faceNormals.forEach((normal, index) => {
        const rotation = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 0, 1), normal);
        const pipRotation = pipOrientationFor(normal, settledRotation);
        patterns[index].forEach(([x, y]) => {
          const pip = new THREE.Mesh(pipGeometry, pipMaterial);
          pip.position.copy(new THREE.Vector3(x, y, .501).applyQuaternion(rotation));
          pip.quaternion.copy(pipRotation);
          pip.visible = skin !== 'roman' && skin !== 'digital';
          die.add(pip);
          pips.push(pip);
        });
        const numeral = new THREE.Mesh(numeralGeometry, (skin === 'digital' ? digitalMaterials : numeralMaterials)[index]);
        numeral.position.copy(normal).multiplyScalar(.502);
        numeral.quaternion.copy(pipRotation);
        numeral.visible = skin === 'roman' || skin === 'digital';
        die.add(numeral);
        numerals.push(numeral);
      });
      return die;
    });
    return { dice, halos };
  }

  return { applySkin, buildDice, faceTextures, silhouetteVertices };
}
