import * as THREE from 'three';
import woodGrain from '../../../composeApp/src/commonMain/composeResources/drawable/wood_dice_grain.jpg?inline';
import winterFrost from '../../../composeApp/src/commonMain/composeResources/drawable/winter_dice_frost.jpg?inline';
import fireFlames from '../../../composeApp/src/commonMain/composeResources/drawable/fire_dice_flames.jpg?inline';
import ironSurface from '../../../composeApp/src/commonMain/composeResources/drawable/iron_dice_surface.jpg?inline';
import rottenMold from '../../../composeApp/src/commonMain/composeResources/drawable/rotten_dice_mold.jpg?inline';
import shineGold from '../../../composeApp/src/commonMain/composeResources/drawable/shine_dice_gold.jpg?inline';
import monsterSkin from '../../../composeApp/src/commonMain/composeResources/drawable/monster_dice_skin.jpg?inline';
import fluffyFur from '../../../composeApp/src/commonMain/composeResources/drawable/fluffy_dice_fur.jpg?inline';
import plushFabric from '../../../composeApp/src/commonMain/composeResources/drawable/plush_dice_fabric.jpg?inline';
import boneSurface from '../../../composeApp/src/commonMain/composeResources/drawable/bone_dice_surface.jpg?inline';
import flowerLeaves from '../../../composeApp/src/commonMain/composeResources/drawable/flower_dice_leaves.jpg?inline';
import mummyBandages from '../../../composeApp/src/commonMain/composeResources/drawable/mummy_dice_bandages.jpg?inline';
import leopardFur from '../../../composeApp/src/commonMain/composeResources/drawable/leopard_dice_fur.jpg?inline';

export function createFaceTextures(anisotropy: number, loveBodyColor: string, onLoad: (texture: THREE.Texture) => void) {
  const textureLoader = new THREE.TextureLoader();
  function loadFaceTexture(source: string) {
    const texture = textureLoader.load(source, onLoad);
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.anisotropy = anisotropy;
    return texture;
  }

  const loveCanvas = document.createElement('canvas');
  const loveSize = 128;
  loveCanvas.width = loveCanvas.height = loveSize;
  const loveContext = loveCanvas.getContext('2d')!;
  const loveGradient = loveContext.createLinearGradient(0, 0, loveSize, loveSize);
  loveGradient.addColorStop(0, '#ffdae8');
  loveGradient.addColorStop(1, loveBodyColor);
  loveContext.fillStyle = loveGradient;
  loveContext.fillRect(0, 0, loveSize, loveSize);
  loveContext.strokeStyle = 'rgba(255, 238, 245, .5)';
  loveContext.lineWidth = loveSize * .016;
  loveContext.beginPath();
  for (let index = 0; index <= 8; index++) {
    const x = loveSize * index / 4;
    loveContext.moveTo(x - loveSize, 0);
    loveContext.lineTo(x, loveSize);
    loveContext.moveTo(x, 0);
    loveContext.lineTo(x - loveSize, loveSize);
  }
  loveContext.stroke();
  const loveTexture = new THREE.CanvasTexture(loveCanvas);
  loveTexture.colorSpace = THREE.SRGBColorSpace;
  const webCanvas = document.createElement('canvas');
  webCanvas.width = webCanvas.height = 256;
  const webContext = webCanvas.getContext('2d')!;
  const webGradient = webContext.createLinearGradient(0, 0, 256, 256);
  webGradient.addColorStop(0, '#f0ede3');
  webGradient.addColorStop(1, '#cac6b9');
  webContext.fillStyle = webGradient;
  webContext.fillRect(0, 0, 256, 256);
  webContext.strokeStyle = 'rgba(75, 75, 72, .6)';
  webContext.lineWidth = 2.3;
  const webX = 256 * .15;
  const webY = 256 * .15;
  webContext.beginPath();
  for (let index = 0; index < 16; index++) {
    const angle = index * 2 * Math.PI / 16;
    webContext.moveTo(webX, webY);
    webContext.lineTo(webX + Math.cos(angle) * 384, webY + Math.sin(angle) * 384);
  }
  for (let ring = 1; ring <= 13; ring++) {
    const radius = 256 * ring * .105;
    for (let index = 0; index <= 16; index++) {
      const angle = index * 2 * Math.PI / 16;
      const x = webX + Math.cos(angle) * radius;
      const y = webY + Math.sin(angle) * radius;
      if (index === 0) webContext.moveTo(x, y); else webContext.lineTo(x, y);
    }
    webContext.closePath();
  }
  webContext.stroke();
  const webTexture = new THREE.CanvasTexture(webCanvas);
  webTexture.colorSpace = THREE.SRGBColorSpace;
  const spaceCanvas = document.createElement('canvas');
  spaceCanvas.width = spaceCanvas.height = 256;
  const spaceContext = spaceCanvas.getContext('2d')!;
  const spaceGradient = spaceContext.createLinearGradient(0, 0, 256, 256);
  spaceGradient.addColorStop(0, '#263b7d');
  spaceGradient.addColorStop(1, '#0b102e');
  spaceContext.fillStyle = spaceGradient;
  spaceContext.fillRect(0, 0, 256, 256);
  const nebula = spaceContext.createRadialGradient(166, 82, 0, 166, 82, 166);
  nebula.addColorStop(0, 'rgba(94, 72, 168, .4)');
  nebula.addColorStop(1, 'rgba(94, 72, 168, 0)');
  spaceContext.fillStyle = nebula;
  spaceContext.fillRect(0, 0, 256, 256);
  spaceContext.fillStyle = 'rgba(229, 244, 255, .87)';
  const spaceStars = [
    [.12, .20], [.32, .12], [.55, .19], [.78, .12], [.90, .31], [.12, .45], [.41, .36], [.63, .41],
    [.85, .55], [.19, .65], [.48, .62], [.71, .70], [.10, .84], [.36, .89], [.58, .83], [.88, .86],
  ];
  spaceStars.forEach(([x, y], index) => {
    spaceContext.beginPath();
    spaceContext.arc(x * 256, y * 256, 256 * (index % 4 === 0 ? .013 : .007), 0, Math.PI * 2);
    spaceContext.fill();
  });
  const spaceTexture = new THREE.CanvasTexture(spaceCanvas);
  spaceTexture.colorSpace = THREE.SRGBColorSpace;
  const brickCanvas = document.createElement('canvas');
  brickCanvas.width = brickCanvas.height = 256;
  const brickContext = brickCanvas.getContext('2d')!;
  const brickGradient = brickContext.createLinearGradient(0, 0, 256, 256);
  brickGradient.addColorStop(0, '#bd6046');
  brickGradient.addColorStop(1, '#843c30');
  brickContext.fillStyle = brickGradient;
  brickContext.fillRect(0, 0, 256, 256);
  brickContext.strokeStyle = '#cead91';
  brickContext.lineWidth = 256 * .018;
  brickContext.beginPath();
  for (let row = 0; row <= 4; row++) {
    brickContext.moveTo(0, row * 64);
    brickContext.lineTo(256, row * 64);
  }
  for (let row = 0; row < 4; row++) {
    const shift = row % 2 === 0 ? 0 : 64;
    for (let column = 0; column <= 2; column++) {
      const x = column * 128 + shift;
      brickContext.moveTo(x, row * 64);
      brickContext.lineTo(x, (row + 1) * 64);
    }
  }
  brickContext.stroke();
  const brickTexture = new THREE.CanvasTexture(brickCanvas);
  brickTexture.colorSpace = THREE.SRGBColorSpace;
  const cakeCanvas = document.createElement('canvas');
  cakeCanvas.width = cakeCanvas.height = 256;
  const cakeContext = cakeCanvas.getContext('2d')!;
  const cakeGradient = cakeContext.createLinearGradient(0, 0, 256, 256);
  cakeGradient.addColorStop(0, '#ffe9cf');
  cakeGradient.addColorStop(1, '#e6b98d');
  cakeContext.fillStyle = cakeGradient;
  cakeContext.fillRect(0, 0, 256, 256);
  cakeContext.fillStyle = 'rgba(213, 140, 105, .6)';
  cakeContext.fillRect(0, 256 * .72, 256, 256 * .065);
  cakeContext.beginPath();
  cakeContext.moveTo(0, 0);
  cakeContext.lineTo(256, 0);
  cakeContext.lineTo(256, 256 * .14);
  for (let index = 3; index >= 0; index--) {
    const x = index * .25 * 256;
    cakeContext.quadraticCurveTo(x + .125 * 256, 256 * .25, x, 256 * .14);
  }
  cakeContext.closePath();
  cakeContext.fillStyle = '#ffc7d3';
  cakeContext.fill();
  cakeContext.strokeStyle = '#d98da1';
  cakeContext.lineWidth = 256 * .012;
  cakeContext.stroke();
  const cakeTexture = new THREE.CanvasTexture(cakeCanvas);
  cakeTexture.colorSpace = THREE.SRGBColorSpace;
  const brassCanvas = document.createElement('canvas');
  brassCanvas.width = brassCanvas.height = 256;
  const brassContext = brassCanvas.getContext('2d')!;
  const brassGradient = brassContext.createLinearGradient(0, 0, 256, 256);
  brassGradient.addColorStop(0, '#e2bc6c');
  brassGradient.addColorStop(1, '#755025');
  brassContext.fillStyle = brassGradient;
  brassContext.fillRect(0, 0, 256, 256);
  for (const [x, y, size] of [[.20, .22, .20], [.73, .68, .23], [.72, .20, .13]]) {
    const cx = x * 256, cy = y * 256, radius = size * 256;
    brassContext.beginPath();
    for (let index = 0; index < 48; index++) {
      const angle = index * 2 * Math.PI / 48;
      const toothRadius = index % 4 === 1 || index % 4 === 2 ? radius : radius * .8;
      const px = cx + Math.cos(angle) * toothRadius, py = cy + Math.sin(angle) * toothRadius;
      if (index === 0) brassContext.moveTo(px, py); else brassContext.lineTo(px, py);
    }
    brassContext.closePath();
    brassContext.fillStyle = '#755024';
    brassContext.fill();
    brassContext.strokeStyle = '#edc676';
    brassContext.lineWidth = 256 * .009;
    brassContext.stroke();
    brassContext.beginPath();
    brassContext.arc(cx, cy, radius * .68, 0, Math.PI * 2);
    brassContext.fillStyle = '#bd8d42';
    brassContext.fill();
    brassContext.beginPath();
    brassContext.arc(cx, cy, radius * .48, 0, Math.PI * 2);
    brassContext.strokeStyle = '#68431d';
    brassContext.lineWidth = 256 * .012;
    brassContext.stroke();
    brassContext.beginPath();
    brassContext.arc(cx, cy, radius * .14, 0, Math.PI * 2);
    brassContext.fillStyle = '#5a3919';
    brassContext.fill();
    for (let index = 0; index < 4; index++) {
      const angle = index * Math.PI / 2;
      brassContext.beginPath();
      brassContext.moveTo(cx + Math.cos(angle) * radius * .18, cy + Math.sin(angle) * radius * .18);
      brassContext.lineTo(cx + Math.cos(angle) * radius * .45, cy + Math.sin(angle) * radius * .45);
      brassContext.stroke();
    }
  }
  const brassTexture = new THREE.CanvasTexture(brassCanvas);
  brassTexture.colorSpace = THREE.SRGBColorSpace;
  const goldTexture = loadFaceTexture(shineGold);
  return {
    wooden: loadFaceTexture(woodGrain),
    winter: loadFaceTexture(winterFrost),
    fire: loadFaceTexture(fireFlames),
    iron: loadFaceTexture(ironSurface),
    rotten: loadFaceTexture(rottenMold),
    shine: goldTexture,
    monster: loadFaceTexture(monsterSkin),
    fluffy: loadFaceTexture(fluffyFur),
    plush: loadFaceTexture(plushFabric),
    bone: loadFaceTexture(boneSurface),
    love: loveTexture,
    spider: webTexture,
    space: spaceTexture,
    brick: brickTexture,
    cake: cakeTexture,
    brass: brassTexture,
    flower: loadFaceTexture(flowerLeaves),
    mummy: loadFaceTexture(mummyBandages),
    luck: goldTexture,
    leopard: loadFaceTexture(leopardFur),
  };
}

export function createPipTextures() {
  const holeCanvas = document.createElement('canvas');
  holeCanvas.width = holeCanvas.height = 64;
  const holeContext = holeCanvas.getContext('2d')!;
  const holeGradient = holeContext.createRadialGradient(30, 29, 0, 30, 29, 32);
  holeGradient.addColorStop(0, '#050604');
  holeGradient.addColorStop(.67, '#080a06');
  holeGradient.addColorStop(.84, '#25281b');
  holeGradient.addColorStop(1, '#a4a88a');
  holeContext.fillStyle = holeGradient;
  holeContext.fillRect(0, 0, 64, 64);
  const holeTexture = new THREE.CanvasTexture(holeCanvas);
  holeTexture.colorSpace = THREE.SRGBColorSpace;

  const eyeCanvas = document.createElement('canvas');
  eyeCanvas.width = eyeCanvas.height = 64;
  const eyeContext = eyeCanvas.getContext('2d')!;
  const iris = eyeContext.createRadialGradient(32, 32, 0, 32, 32, 32);
  iris.addColorStop(0, '#ffe297');
  iris.addColorStop(.7, '#ffc351');
  iris.addColorStop(.87, '#b26e25');
  iris.addColorStop(1, '#4d211d');
  eyeContext.fillStyle = iris;
  eyeContext.fillRect(0, 0, 64, 64);
  eyeContext.fillStyle = '#210c19';
  eyeContext.beginPath();
  eyeContext.moveTo(32, 11);
  eyeContext.quadraticCurveTo(47, 32, 32, 53);
  eyeContext.quadraticCurveTo(17, 32, 32, 11);
  eyeContext.fill();
  eyeContext.fillStyle = '#fff5d9';
  eyeContext.beginPath();
  eyeContext.arc(22, 21, 4.5, 0, Math.PI * 2);
  eyeContext.fill();
  const eyeTexture = new THREE.CanvasTexture(eyeCanvas);
  eyeTexture.colorSpace = THREE.SRGBColorSpace;

  const fluffyEyeCanvas = document.createElement('canvas');
  fluffyEyeCanvas.width = fluffyEyeCanvas.height = 64;
  const fluffyEyeContext = fluffyEyeCanvas.getContext('2d')!;
  const fluffyIris = fluffyEyeContext.createRadialGradient(32, 32, 0, 32, 32, 32);
  fluffyIris.addColorStop(0, '#1d1720');
  fluffyIris.addColorStop(.56, '#1d1720');
  fluffyIris.addColorStop(.72, '#694234');
  fluffyIris.addColorStop(.77, '#ffeedc');
  fluffyIris.addColorStop(.89, '#ffeedc');
  fluffyIris.addColorStop(1, '#734a36');
  fluffyEyeContext.fillStyle = fluffyIris;
  fluffyEyeContext.fillRect(0, 0, 64, 64);
  fluffyEyeContext.fillStyle = '#fffaf0';
  fluffyEyeContext.beginPath();
  fluffyEyeContext.arc(24, 23, 6, 0, Math.PI * 2);
  fluffyEyeContext.fill();
  fluffyEyeContext.fillStyle = '#ffdbba';
  fluffyEyeContext.beginPath();
  fluffyEyeContext.arc(40, 39, 3, 0, Math.PI * 2);
  fluffyEyeContext.fill();
  const fluffyEyeTexture = new THREE.CanvasTexture(fluffyEyeCanvas);
  fluffyEyeTexture.colorSpace = THREE.SRGBColorSpace;

  const buttonCanvas = document.createElement('canvas');
  buttonCanvas.width = buttonCanvas.height = 64;
  const buttonContext = buttonCanvas.getContext('2d')!;
  const buttonGradient = buttonContext.createRadialGradient(28, 24, 4, 32, 32, 32);
  buttonGradient.addColorStop(0, '#e8a0ab');
  buttonGradient.addColorStop(.72, '#bb6d83');
  buttonGradient.addColorStop(.82, '#eea0a7');
  buttonGradient.addColorStop(1, '#663443');
  buttonContext.fillStyle = buttonGradient;
  buttonContext.fillRect(0, 0, 64, 64);
  buttonContext.fillStyle = '#381f31';
  buttonContext.beginPath();
  for (const [x, y] of [[23, 23], [41, 23], [23, 41], [41, 41]]) {
    buttonContext.moveTo(x + 5, y);
    buttonContext.arc(x, y, 5, 0, Math.PI * 2);
  }
  buttonContext.fill();
  const buttonTexture = new THREE.CanvasTexture(buttonCanvas);
  buttonTexture.colorSpace = THREE.SRGBColorSpace;

  const skullCanvas = document.createElement('canvas');
  skullCanvas.width = skullCanvas.height = 64;
  const skullContext = skullCanvas.getContext('2d')!;
  const skullGradient = skullContext.createLinearGradient(16, 4, 45, 59);
  skullGradient.addColorStop(0, '#fff1d9');
  skullGradient.addColorStop(1, '#c7a983');
  skullContext.fillStyle = skullGradient;
  skullContext.strokeStyle = '#493527';
  skullContext.lineWidth = 3;
  skullContext.lineJoin = 'round';
  skullContext.beginPath();
  skullContext.moveTo(17, 43);
  skullContext.bezierCurveTo(7, 39, 4, 31, 5, 22);
  skullContext.bezierCurveTo(6, 9, 17, 3, 32, 3);
  skullContext.bezierCurveTo(47, 3, 58, 9, 59, 22);
  skullContext.bezierCurveTo(60, 31, 57, 39, 47, 43);
  skullContext.lineTo(47, 55);
  skullContext.quadraticCurveTo(46, 60, 40, 60);
  skullContext.lineTo(24, 60);
  skullContext.quadraticCurveTo(18, 60, 17, 55);
  skullContext.closePath();
  skullContext.fill();
  skullContext.stroke();
  skullContext.fillStyle = '#493527';
  skullContext.beginPath();
  skullContext.arc(22, 27, 6.5, 0, Math.PI * 2);
  skullContext.moveTo(48.5, 27);
  skullContext.arc(42, 27, 6.5, 0, Math.PI * 2);
  skullContext.moveTo(32, 34);
  skullContext.lineTo(27, 42);
  skullContext.lineTo(37, 42);
  skullContext.closePath();
  skullContext.fill();
  skullContext.lineWidth = 2.5;
  skullContext.beginPath();
  skullContext.moveTo(27, 51);
  skullContext.lineTo(27, 59);
  skullContext.moveTo(37, 51);
  skullContext.lineTo(37, 59);
  skullContext.stroke();
  const skullTexture = new THREE.CanvasTexture(skullCanvas);
  skullTexture.colorSpace = THREE.SRGBColorSpace;

  const flowerCanvas = document.createElement('canvas');
  flowerCanvas.width = flowerCanvas.height = 64;
  const flowerContext = flowerCanvas.getContext('2d')!;
  const flowerCenter = flowerCanvas.width / 2;
  const flowerRadius = 30;
  const petalRadius = flowerRadius * .42;
  flowerContext.fillStyle = '#fff3dd';
  flowerContext.beginPath();
  for (let index = 0; index < 5; index++) {
    const angle = index * 2 * Math.PI / 5 - Math.PI / 2;
    const x = flowerCenter + Math.cos(angle) * flowerRadius * .58;
    const y = flowerCenter + Math.sin(angle) * flowerRadius * .58;
    flowerContext.moveTo(x + petalRadius, y);
    flowerContext.arc(x, y, petalRadius, 0, Math.PI * 2);
  }
  flowerContext.fill();
  flowerContext.fillStyle = '#f5ab34';
  flowerContext.beginPath();
  flowerContext.arc(flowerCenter, flowerCenter, flowerRadius * .34, 0, Math.PI * 2);
  flowerContext.fill();
  flowerContext.fillStyle = '#ffdf7d';
  flowerContext.beginPath();
  flowerContext.arc(flowerCenter, flowerCenter, flowerRadius * .2, 0, Math.PI * 2);
  flowerContext.fill();
  const flowerTexture = new THREE.CanvasTexture(flowerCanvas);
  flowerTexture.colorSpace = THREE.SRGBColorSpace;

  const mummyCanvas = document.createElement('canvas');
  mummyCanvas.width = mummyCanvas.height = 64;
  const mummyContext = mummyCanvas.getContext('2d')!;
  const mummyCenter = mummyCanvas.width / 2;
  const mummyRadius = 27;
  const opening = new Path2D();
  opening.moveTo(mummyCenter - mummyRadius, mummyCenter + .02 * mummyRadius);
  for (const [x, y] of [
    [-.72, -.37], [-.19, -.43], [.19, -.52], [.72, -.42], [1, -.15],
    [.8, .17], [.43, .31], [-.19, .52], [-.71, .44],
  ]) {
    opening.lineTo(mummyCenter + x * mummyRadius, mummyCenter + y * mummyRadius);
  }
  opening.closePath();
  mummyContext.fillStyle = '#321a19';
  mummyContext.fill(opening);
  mummyContext.save();
  mummyContext.clip(opening);
  for (const [color, x, y, rx, ry] of [
    ['#af1925', 0, 0, .45, .45],
    ['#ff3d35', 0, 0, .32, .32],
    ['#4b1119', 0, 0, .105, .24],
    ['#ffbea1', -.16, -.16, .085, .085],
  ] as const) {
    mummyContext.fillStyle = color;
    mummyContext.beginPath();
    mummyContext.ellipse(mummyCenter + x * mummyRadius, mummyCenter + y * mummyRadius,
      rx * mummyRadius, ry * mummyRadius, 0, 0, Math.PI * 2);
    mummyContext.fill();
  }
  mummyContext.restore();
  mummyContext.strokeStyle = '#dcc49f';
  mummyContext.lineJoin = 'round';
  mummyContext.lineWidth = mummyRadius * .13;
  mummyContext.stroke(opening);
  const mummyEyeTexture = new THREE.CanvasTexture(mummyCanvas);
  mummyEyeTexture.colorSpace = THREE.SRGBColorSpace;

  const spiderCanvas = document.createElement('canvas');
  spiderCanvas.width = spiderCanvas.height = 128;
  const spiderContext = spiderCanvas.getContext('2d')!;
  const spiderRadius = 56;
  spiderContext.strokeStyle = '#151515';
  spiderContext.fillStyle = '#151515';
  spiderContext.lineWidth = spiderRadius * .12;
  spiderContext.lineCap = 'round';
  for (const direction of [-1, 1]) {
    for (let leg = 0; leg < 4; leg++) {
      const y = (leg - 1.5) * .28;
      spiderContext.beginPath();
      spiderContext.moveTo(64 + direction * .15 * spiderRadius, 64 + y * .35 * spiderRadius);
      spiderContext.lineTo(64 + direction * .52 * spiderRadius, 64 + (y - .12) * spiderRadius);
      spiderContext.lineTo(64 + direction * .92 * spiderRadius, 64 + (y + .12) * spiderRadius);
      spiderContext.stroke();
    }
  }
  spiderContext.beginPath();
  spiderContext.ellipse(64, 64 + .08 * spiderRadius, .30 * spiderRadius, .34 * spiderRadius, 0, 0, Math.PI * 2);
  spiderContext.arc(64, 64 - .36 * spiderRadius, .22 * spiderRadius, 0, Math.PI * 2);
  spiderContext.fill();
  const spiderTexture = new THREE.CanvasTexture(spiderCanvas);
  spiderTexture.colorSpace = THREE.SRGBColorSpace;

  const planetCanvas = document.createElement('canvas');
  planetCanvas.width = planetCanvas.height = 128;
  const planetContext = planetCanvas.getContext('2d')!;
  const planetRadius = 56;
  planetContext.strokeStyle = '#c9baed';
  planetContext.lineWidth = planetRadius * .16;
  planetContext.beginPath();
  planetContext.ellipse(64, 64, planetRadius, planetRadius * .32, 0, 0, Math.PI * 2);
  planetContext.stroke();
  const planetGradient = planetContext.createRadialGradient(53, 53, 0, 53, 53, planetRadius * .72);
  planetGradient.addColorStop(0, '#9ff7f2');
  planetGradient.addColorStop(.5, '#2789b2');
  planetGradient.addColorStop(1, '#154c85');
  planetContext.fillStyle = planetGradient;
  planetContext.beginPath();
  planetContext.arc(64, 64, planetRadius * .62, 0, Math.PI * 2);
  planetContext.fill();
  const planetTexture = new THREE.CanvasTexture(planetCanvas);
  planetTexture.colorSpace = THREE.SRGBColorSpace;

  const brickHoleCanvas = document.createElement('canvas');
  brickHoleCanvas.width = brickHoleCanvas.height = 128;
  const brickHoleContext = brickHoleCanvas.getContext('2d')!;
  brickHoleContext.fillStyle = '#db9270';
  brickHoleContext.fillRect(8, 20, 112, 88);
  const brickHoleGradient = brickHoleContext.createLinearGradient(14, 26, 114, 102);
  brickHoleGradient.addColorStop(0, '#2d1814');
  brickHoleGradient.addColorStop(1, '#61291e');
  brickHoleContext.fillStyle = brickHoleGradient;
  brickHoleContext.fillRect(14, 26, 100, 76);
  const brickHoleTexture = new THREE.CanvasTexture(brickHoleCanvas);
  brickHoleTexture.colorSpace = THREE.SRGBColorSpace;

  const cherryCanvas = document.createElement('canvas');
  cherryCanvas.width = cherryCanvas.height = 128;
  const cherryContext = cherryCanvas.getContext('2d')!;
  const cherryRadius = 42;
  cherryContext.strokeStyle = '#57743a';
  cherryContext.lineWidth = cherryRadius * .15;
  cherryContext.lineCap = 'round';
  cherryContext.beginPath();
  cherryContext.moveTo(64, 64 - cherryRadius * .5);
  cherryContext.quadraticCurveTo(64 + cherryRadius * .05, 64 - cherryRadius * 1.24,
    64 + cherryRadius * .48, 64 - cherryRadius * 1.36);
  cherryContext.stroke();
  const cherryGradient = cherryContext.createRadialGradient(
    64 - cherryRadius * .25, 64 - cherryRadius * .24, 0,
    64 - cherryRadius * .25, 64 - cherryRadius * .24, cherryRadius * 1.1,
  );
  cherryGradient.addColorStop(0, '#ff7781');
  cherryGradient.addColorStop(.5, '#db3047');
  cherryGradient.addColorStop(1, '#921b32');
  cherryContext.fillStyle = cherryGradient;
  cherryContext.beginPath();
  cherryContext.arc(64, 64, cherryRadius * .75, 0, Math.PI * 2);
  cherryContext.fill();
  cherryContext.fillStyle = '#ffdbda';
  cherryContext.beginPath();
  cherryContext.arc(64 - cherryRadius * .25, 64 - cherryRadius * .26, cherryRadius * .13, 0, Math.PI * 2);
  cherryContext.fill();
  const cherryTexture = new THREE.CanvasTexture(cherryCanvas);
  cherryTexture.colorSpace = THREE.SRGBColorSpace;

  const brassPipCanvas = document.createElement('canvas');
  brassPipCanvas.width = brassPipCanvas.height = 128;
  const brassPipContext = brassPipCanvas.getContext('2d')!;
  brassPipContext.fillStyle = '#e7c77f';
  brassPipContext.fillRect(0, 0, 128, 128);
  const brassPipGradient = brassPipContext.createRadialGradient(54, 53, 0, 54, 53, 54);
  brassPipGradient.addColorStop(0, '#31200f');
  brassPipGradient.addColorStop(.5, '#604019');
  brassPipGradient.addColorStop(1, '#93662d');
  brassPipContext.fillStyle = brassPipGradient;
  brassPipContext.beginPath();
  brassPipContext.arc(64, 64, 51, 0, Math.PI * 2);
  brassPipContext.fill();
  const brassPipTexture = new THREE.CanvasTexture(brassPipCanvas);
  brassPipTexture.colorSpace = THREE.SRGBColorSpace;

  const blockCanvas = document.createElement('canvas');
  blockCanvas.width = blockCanvas.height = 128;
  const blockContext = blockCanvas.getContext('2d')!;
  const blockGradient = blockContext.createLinearGradient(0, 0, 128, 128);
  blockGradient.addColorStop(0, '#ffe576');
  blockGradient.addColorStop(1, '#f2b912');
  blockContext.fillStyle = blockGradient;
  blockContext.fillRect(0, 0, 128, 128);
  blockContext.fillStyle = '#da9d09';
  blockContext.beginPath();
  blockContext.arc(67, 69, 37, 0, Math.PI * 2);
  blockContext.fill();
  blockContext.fillStyle = '#ffe05c';
  blockContext.beginPath();
  blockContext.arc(64, 64, 32, 0, Math.PI * 2);
  blockContext.fill();
  blockContext.fillStyle = '#fff0a5';
  blockContext.beginPath();
  blockContext.arc(54, 54, 11, 0, Math.PI * 2);
  blockContext.fill();
  const blockTexture = new THREE.CanvasTexture(blockCanvas);
  blockTexture.colorSpace = THREE.SRGBColorSpace;

  return {
    rotten: holeTexture,
    monster: eyeTexture,
    fluffy: fluffyEyeTexture,
    plush: buttonTexture,
    bone: skullTexture,
    flower: flowerTexture,
    mummy: mummyEyeTexture,
    spider: spiderTexture,
    space: planetTexture,
    brick: brickHoleTexture,
    cake: cherryTexture,
    brass: brassPipTexture,
    building_blocks: blockTexture,
  };
}
