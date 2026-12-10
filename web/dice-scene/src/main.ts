import './design-tokens.css';
import './font.css';
import { designColors } from './design-tokens';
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
import dieSound1 from './sounds/die_sound_1.wav?inline';
import dieSound2 from './sounds/die_sound_2.mp3?inline';
import dieSound3 from './sounds/die_sound_3.mp3?inline';
import diceSound from './sounds/dice_sound.wav?inline';
import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
import { faceNormals, orientationFor, pipOrientationFor } from './orientation';
import { createWoodMaterial } from './table';
import { createGameHeader, type HeaderState } from './header';
import { createNotifications, type SceneMessage } from './notifications';
import { createScoreTransfer } from './score-transfer';
import { createScoreConfetti } from './score-confetti';
import { createRollDurations, ROLL_DURATION_MS } from './roll-timing';

const prepareSound = (source: string) => {
  const sound = new Audio(source);
  sound.preload = 'auto';
  sound.load();
  return sound;
};
const dieSounds = [dieSound1, dieSound2, dieSound3].map(prepareSound);
const diceSounds = prepareSound(diceSound);
let playingSounds: HTMLAudioElement[] = [];

function stopRollSounds() {
  playingSounds.forEach(sound => sound.pause());
  playingSounds = [];
}

function playRollSounds(count: number): Promise<void> {
  stopRollSounds();
  const shuffled = [...dieSounds];
  for (let i = shuffled.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
  }
  playingSounds = count >= 4 ? [diceSounds] : shuffled.slice(0, count);
  const starts = playingSounds.map(sound => {
    sound.currentTime = 0;
    return sound.play().catch(() => {});
  });
  return Promise.all(starts).then(() => {});
}

type Request = { presentationId: string; values: number[]; animate: boolean; scoringIndices?: number[]; scoreText?: string };
type Bounds = { left: number; top: number; right: number; bottom: number };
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
type DiceSkin = keyof typeof diceColors;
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
type Configuration = { request: Request | null; bounds: Bounds; background: string; active: boolean; soundEnabled?: boolean; promptText?: string; isOpponentTurn?: boolean; header?: HeaderState | null; idleText?: string; messages?: SceneMessage[]; advice?: string | null; turnScore?: number; skin?: DiceSkin; isPreview?: boolean; safeTopInset?: number; notificationsRightInset?: number };
type NativeWindow = Window & {
  DiceNative?: { postMessage(message: string): void };
  webkit?: { messageHandlers?: { diceScene?: { postMessage(message: string): void } } };
  DiceScene?: { receive(message: string): void };
};
document.body.style.backgroundImage = `url(${woodGrain})`;
const native = window as NativeWindow;
const send = (type: string, presentationId?: string, extra: object = {}) => {
  const message = JSON.stringify({ type, presentationId, ...extra });
  if (native.DiceNative) native.DiceNative.postMessage(message);
  else if (native.webkit?.messageHandlers?.diceScene) native.webkit.messageHandlers.diceScene.postMessage(message);
  else window.dispatchEvent(new CustomEvent('diceSceneEvent', { detail: JSON.parse(message) }));
};
let config: Configuration = {
  request: null, bounds: { left: .06, top: .2, right: .94, bottom: .7 },
  background: '#212622', active: true,
};
let currentId: string | undefined;
let frame = 0;
let startedAt: number | null = null;
let complete = true;
let failed = false;
const canvas = document.querySelector('canvas')!;
const tableScene = document.querySelector<HTMLElement>('#table-scene')!;
const result = document.querySelector<HTMLElement>('#roll-result')!;
const score = document.querySelector<HTMLElement>('#roll-score')!;
const prompt = document.querySelector<HTMLElement>('#roll-prompt')!;
const emptyTable = document.querySelector<HTMLElement>('#table-empty')!;
const scoreTransfer = createScoreTransfer(score, result);
const header = createGameHeader(document.querySelector<HTMLElement>('#game-header')!, event => send(event.type, undefined, event), scoreTransfer.start);
const notifications = createNotifications(event => send(event.type, undefined, event));
let notificationConfig = config;
function updateNotifications() {
  notifications.update(
    notificationConfig.messages ?? [], notificationConfig.advice ?? null,
    notificationConfig.active && !document.hidden, notificationConfig.bounds.bottom,
    notificationConfig.notificationsRightInset ?? 16,
  );
}

try {
  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = .9;
  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(37, 1, .1, 100);
  camera.position.set(0, 10, 6);
  camera.lookAt(0, 0, 0);
  scene.add(new THREE.HemisphereLight(0xffffff, 0x667069, 1.8));
  const light = new THREE.DirectionalLight(0xffffff, 2.0);
  light.position.set(-5, 9, 3);
  light.castShadow = true;
  light.shadow.mapSize.set(1024, 1024);
  Object.assign(light.shadow.camera, { left: -9, right: 9, top: 9, bottom: -9, near: .1, far: 25 });
  light.shadow.normalBias = .025;
  light.shadow.bias = -.0002;
  light.shadow.radius = 4;
  scene.add(light);
  const tableMaterial = createWoodMaterial(renderer, () => {
    if (failed) return;
    render();
    send('ready');
  }, () => {
    failed = true;
    send('error', currentId);
  });
  const table = new THREE.Mesh(new THREE.PlaneGeometry(200, 200), tableMaterial);
  table.rotation.x = -Math.PI / 2;
  table.receiveShadow = true;
  scene.add(table);
  const geometry = new RoundedBoxGeometry(1, 1, 1, 4, .09);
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
  const textureLoader = new THREE.TextureLoader();
  const loveCanvas = document.createElement('canvas');
  const loveSize = 128;
  loveCanvas.width = loveCanvas.height = loveSize;
  const loveContext = loveCanvas.getContext('2d')!;
  const loveGradient = loveContext.createLinearGradient(0, 0, loveSize, loveSize);
  loveGradient.addColorStop(0, '#ffdae8');
  loveGradient.addColorStop(1, diceColors.love.body);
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
  const faceTextures: Partial<Record<DiceSkin, THREE.Texture>> = {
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

  function loadFaceTexture(source: string) {
    const texture = textureLoader.load(source, loaded => {
      if (!failed && config.skin && faceTextures[config.skin] === loaded) {
        applySkin(config.skin);
        render();
      }
    });
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.anisotropy = Math.min(renderer.capabilities.getMaxAnisotropy(), 4);
    return texture;
  }

  const roundPipGeometry = new THREE.CircleGeometry(.075, 20);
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

  const pipTextures: Partial<Record<DiceSkin, THREE.Texture>> = {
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
  let dice: THREE.Group[] = [];
  let halos: THREE.Group[] = [];
  let rollDurations: number[] = [];
  let targets: THREE.Vector3[] = [];
  let scale = 1;
  let previewLaunch: THREE.Vector3 | null = null;
  let previewConfettiFrame = 0;
  let previewConfetti: ((progress: number) => void) | undefined;
  const plane = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
  const ray = new THREE.Raycaster();
  let canvasWidth = 0, canvasHeight = 1, tableTop = 0, tableHeight = 1;

  function updateViewport() {
    const width = Math.max(canvas.clientWidth, 1), height = Math.max(canvas.clientHeight, 1);
    const top = tableScene.offsetTop, playingHeight = Math.max(tableScene.clientHeight, 1);
    if (width === canvasWidth && height === canvasHeight && top === tableTop && playingHeight === tableHeight) return;
    if (width !== canvasWidth || height !== canvasHeight) renderer.setSize(width, height, false);
    canvasWidth = width; canvasHeight = height; tableTop = top; tableHeight = playingHeight;
    // Extend the camera above the playing area without changing the dice projection within it.
    camera.setViewOffset(canvasWidth, tableHeight, 0, -tableTop, canvasWidth, canvasHeight);
  }

  function worldPoint(x: number, y: number): THREE.Vector3 {
    const viewportY = (tableTop + y * tableHeight) / canvasHeight;
    ray.setFromCamera(new THREE.Vector2(x * 2 - 1, 1 - viewportY * 2), camera);
    return ray.ray.intersectPlane(plane, new THREE.Vector3()) ?? new THREE.Vector3();
  }

  function projectedTableY(y: number) {
    return ((1 - y) * canvasHeight / 2 - tableTop) / tableHeight;
  }

  function settledRange() {
    let min = Infinity, max = -Infinity;
    const point = new THREE.Vector3();
    targets.forEach((target, index) => {
      // Like a CSS box-shadow, the decorative glow does not shift the content box.
      const size = scale;
      const rotation = orientationFor(config.request!.values[index]);
      for (const vertex of silhouetteVertices) {
        point.copy(vertex).applyQuaternion(rotation).multiplyScalar(size).add(target).project(camera);
        const screenY = projectedTableY(point.y);
        min = Math.min(min, screenY);
        max = Math.max(max, screenY);
      }
    });
    return { min, max };
  }
  function layout() {
    previewLaunch = null;
    if (config.isPreview) {
      scale = Math.min(2.35, worldPoint(.82, .55).distanceTo(worldPoint(.18, .55)) / 2);
      previewLaunch = worldPoint(.02, .92);
      targets = dice.map(die => {
        die.scale.setScalar(scale);
        const target = worldPoint(.5, .57);
        target.y = scale * .51;
        return target;
      });
      return;
    }
    const wideLayout = window.matchMedia('(min-width: 600px)').matches;
    const left = wideLayout ? Math.max(.16, config.bounds.left) : config.bounds.left;
    const right = wideLayout ? Math.min(.84, config.bounds.right) : config.bounds.right;
    // Native overlays may leave almost no top inset. Keep the dice below the
    // curved head of the table, where its full width is available.
    // History stays in the upper-left corner of the wide layout.
    // Its growing height must not shrink dice on every subsequent reroll.
    const top = wideLayout ? Math.max(.08, 28 / tableHeight) : Math.max(config.bounds.top, Math.min(.23, config.bounds.bottom - .20));
    const resultSpace = wideLayout
      ? (config.promptText === '' ? 42 : 60) / tableHeight
      : Math.min(88 / tableHeight, (config.bounds.bottom - top) * .3);
    const bottom = config.bounds.bottom - resultSpace;
    const width = Math.max(.01, right - left), height = Math.max(.01, bottom - top);
    // Size and spacing always use a full five-dice layout. A reroll only
    // removes slots; fewer dice must never cause the remaining dice to zoom in.
    const columns = wideLayout ? 5 : 3;
    const sizingRows = wideLayout ? 1 : 2;
    const rows = Math.ceil(dice.length / Math.max(columns, 1));
    const cx = (left + right) / 2, cy = (top + bottom) / 2;
    const worldWidth = worldPoint(right, cy).distanceTo(worldPoint(left, cy));
    const worldHeight = worldPoint(cx, bottom).distanceTo(worldPoint(cx, top));
    scale = Math.min(wideLayout ? 1.8 : 1.15, worldWidth / columns / 1.7, worldHeight / sizingRows / (wideLayout ? 1.35 : 2.1));
    targets = dice.map((_, i) => {
      const row = Math.floor(i / columns);
      const inRow = Math.min(columns, dice.length - row * columns);
      const x = cx + ((i % columns) - (inRow - 1) / 2) * width / columns * .82;
      const y = cy + (wideLayout ? height * .22 : 0) + (row - (rows - 1) / 2) * height / Math.max(rows, 1) * .9;
      const point = worldPoint(x, y);
      point.y = scale * .51;
      return point;
    });
    if (wideLayout && targets.length) {
      // Fit the projected cube volume, including its halo, rather than just the
      // table footprint. A single die must leave the same room for the score.
      const projectedRange = () => {
        let min = Infinity, max = -Infinity;
        targets.forEach(target => {
          for (const x of [-.6, .6]) for (const y of [-.6, .6]) for (const z of [-.6, .6]) {
            const point = new THREE.Vector3(target.x + x * scale, target.y + y * scale, target.z + z * scale).project(camera);
            const screenY = projectedTableY(point.y);
            min = Math.min(min, screenY);
            max = Math.max(max, screenY);
          }
        });
        return { min, max };
      };
      const extent = projectedRange();
      scale *= Math.min(1, height * 1.04 / (extent.max - extent.min));
      scale *= config.isOpponentTurn ? .9 : 1.06;
      targets.forEach(target => { target.y = scale * .51; });
      const fitted = projectedRange();
      const desiredCenter = Math.min(.5, cy + .08, bottom - (fitted.max - fitted.min) / 2);
      const offset = worldPoint(cx, cy + desiredCenter - (fitted.min + fitted.max) / 2).sub(worldPoint(cx, cy));
      targets.forEach(target => target.add(offset));
    } else if (targets.length) {
      const offset = worldPoint(cx, cy + .04).sub(worldPoint(cx, cy));
      targets.forEach(target => target.add(offset));
    }
    if (targets.length) {
      const scoreStyle = getComputedStyle(score), promptStyle = getComputedStyle(prompt);
      const textHeight = parseFloat(scoreStyle.lineHeight) + (config.isOpponentTurn
        ? parseFloat(promptStyle.lineHeight) + parseFloat(promptStyle.marginTop) : 0);
      // Center the whole stack (dice + gap + text) below the header, rather
      // than centering only the dice inside the area reserved above buttons.
      const desiredCenter = .5 - (12 + textHeight) / (2 * tableHeight);
      for (let pass = 0; pass < 3; pass++) {
        const range = settledRange();
        const offset = worldPoint(cx, cy + desiredCenter - (range.min + range.max) / 2).sub(worldPoint(cx, cy));
        targets.forEach(target => target.add(offset));
      }
    }
    dice.forEach(die => die.scale.setScalar(scale));
  }
  function rebuild(request: Request | null) {
    dice.forEach(die => scene.remove(die));
    halos = [];
    pips = [];
    numerals = [];
    dice = (request?.values ?? []).map((value, index) => {
      const die = new THREE.Group();
      const settledRotation = orientationFor(value);
      const body = new THREE.Mesh(geometry, bodyMaterial);
      body.castShadow = true;
      body.receiveShadow = true;
      die.add(body);
      const halo = new THREE.Group();
      halo.visible = false;
      if (!config.isPreview && request?.scoringIndices?.includes(index)) {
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
          pip.visible = config.skin !== 'roman' && config.skin !== 'digital';
          die.add(pip);
          pips.push(pip);
        });
        const numeral = new THREE.Mesh(numeralGeometry, (config.skin === 'digital' ? digitalMaterials : numeralMaterials)[index]);
        numeral.position.copy(normal).multiplyScalar(.502);
        numeral.quaternion.copy(pipRotation);
        numeral.visible = config.skin === 'roman' || config.skin === 'digital';
        die.add(numeral);
        numerals.push(numeral);
      });
      scene.add(die);
      return die;
    });
    layout();
  }
  function pose(elapsedMs: number) {
    const request = config.request;
    if (!request) return;
    dice.forEach((die, i) => {
      const progress = Math.min(elapsedMs / rollDurations[i], 1);
      const remaining = 1 - progress;
      const motion = remaining * remaining;
      const target = targets[i];
      const direction = i % 2 ? -1 : 1;
      die.position.copy(target);
      die.position.x += Math.sin(progress * Math.PI * 2 + i) * motion * scale * .35;
      die.position.y += Math.abs(Math.sin(progress * Math.PI * 3)) * remaining * scale * .65;
      die.position.z += direction * motion * scale * .4;
      if (previewLaunch) {
        die.position.x += (previewLaunch.x - target.x) * motion;
        die.position.z += (previewLaunch.z - target.z) * motion;
        die.position.y += Math.sin(progress * Math.PI) * remaining * scale * .65;
      }
      const spin = new THREE.Quaternion().setFromEuler(new THREE.Euler(
        direction * motion * Math.PI * 4,
        motion * Math.PI * (3 + i),
        motion * Math.PI * 2,
      ));
      die.quaternion.copy(orientationFor(request.values[i])).multiply(spin);
    });
  }
  function render() { renderer.render(scene, camera); }
  function diceCenter() {
    camera.updateMatrixWorld();
    const canvasRect = canvas.getBoundingClientRect();
    const center = dice.reduce((sum, die) => sum.add(die.position), new THREE.Vector3()).divideScalar(dice.length).project(camera);
    return { x: canvasRect.left + (center.x + 1) * canvasRect.width / 2,
      y: canvasRect.top + (1 - center.y) * canvasRect.height / 2 };
  }
  function stopPreviewConfetti() {
    cancelAnimationFrame(previewConfettiFrame);
    previewConfettiFrame = 0;
    previewConfetti?.(1);
    previewConfetti = undefined;
  }
  function startPreviewConfetti() {
    stopPreviewConfetti();
    previewConfetti = createScoreConfetti(config.skin, diceCenter());
    if (!previewConfetti) return;
    const started = performance.now();
    const step = (now: number) => {
      const progress = Math.min(1, (now - started) / 850);
      previewConfetti?.(progress);
      if (progress < 1) previewConfettiFrame = requestAnimationFrame(step);
      else { previewConfetti = undefined; previewConfettiFrame = 0; }
    };
    previewConfettiFrame = requestAnimationFrame(step);
  }
  function positionResult() {
    if (config.isPreview || !config.request || !dice.length) { result.hidden = true; return; }
    score.textContent = config.request.scoreText ?? '0 очков';
    prompt.textContent = config.isOpponentTurn ? 'ход противника' : '';
    prompt.hidden = !prompt.textContent;
    const lowest = settledRange().max * tableHeight;
    result.style.top = `${lowest + 12}px`;
    result.style.left = `${(config.bounds.left + config.bounds.right) / 2 * 100}%`;
    result.hidden = false;
    scoreTransfer.capture(config.header?.gameId, config.header?.activePlayerId, config.turnScore, config.skin, diceCenter());
  }
  function stopFrame() { cancelAnimationFrame(frame); frame = 0; }
  function finish() {
    stopFrame();
    pose(ROLL_DURATION_MS);
    halos.forEach(halo => { halo.visible = true; });
    render();
    positionResult();
    if (!complete && currentId) {
      if (config.isPreview && config.active && !document.hidden && startedAt !== null) startPreviewConfetti();
      complete = true;
      send('rollFinished', currentId);
    }
  }
  function tick(now: number) {
    if (!config.active || failed) return;
    if (startedAt === null) startedAt = now;
    const elapsed = now - startedAt;
    if (elapsed >= ROLL_DURATION_MS) {
      finish();
      return;
    }
    pose(elapsed);
    render();
    frame = requestAnimationFrame(tick);
  }
  async function startRoll(id: string, count: number) {
    if (config.soundEnabled !== false) {
      // Give preloaded audio time to start, but never block the game if playback fails.
      try {
        await Promise.race([
          playRollSounds(count).then(() => new Promise<void>(resolve => setTimeout(resolve, 80))),
          new Promise<void>(resolve => setTimeout(resolve, 250)),
        ]);
      } catch (error) { console.warn('Dice sound playback failed', error); }
    }
    if (failed || complete || currentId !== id || !config.active || !config.request?.animate) return;
    send('rollStarted', id);
    frame = requestAnimationFrame(tick);
  }
  function resize() {
    updateNotifications();
    updateViewport();
    layout();
    if (complete) { pose(ROLL_DURATION_MS); positionResult(); }
    render();
  }
  function applyConfiguration(next: Configuration) {
    if (failed) return;
    try {
      const isNew = next.request?.presentationId !== currentId;
      if (isNew || !next.active || !next.request) stopPreviewConfetti();
      updateViewport();
      config = { ...next, bounds: {
        ...next.bounds,
        top: Math.max(0, (next.bounds.top * canvasHeight - tableTop) / tableHeight),
        bottom: Math.min(1, (next.bounds.bottom * canvasHeight - tableTop) / tableHeight),
      } };
      applySkin(next.skin);
      emptyTable.hidden = !!next.request;
      emptyTable.textContent = next.idleText ?? 'Вы в игре!';
      if (!next.request) {
        stopFrame();
        stopRollSounds();
        currentId = undefined;
        startedAt = null;
        complete = true;
        result.hidden = true;
        rebuild(null);
        render();
        return;
      }
      if (isNew) {
        stopFrame();
        stopRollSounds();
        result.hidden = true;
        currentId = next.request?.presentationId;
        complete = false;
        startedAt = null;
        rollDurations = createRollDurations(next.request.values.length);
        rebuild(next.request);
        if (next.request?.animate && config.active && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
          void startRoll(next.request.presentationId, next.request.values.length);
        } else finish();
      } else {
        layout();
        if (!config.active || !next.request?.animate) { stopRollSounds(); finish(); }
        else if (complete) { pose(ROLL_DURATION_MS); render(); positionResult(); }
      }
    } catch (error) { console.error('Dice scene update failed', error); failed = true; stopFrame(); send('error', currentId); }
  }
  native.DiceScene = { receive(message) {
    if (failed) return;
    try {
      const next = JSON.parse(message) as Configuration;
      if (next.soundEnabled === false) stopRollSounds();
      if (next.request && (!next.request.values.length || next.request.values.length > 5 || next.request.values.some(v => !Number.isInteger(v) || v < 1 || v > 6))) throw new Error('Invalid dice');
      document.body.style.setProperty('--game-safe-top', `${next.safeTopInset ?? 0}px`);
      document.body.classList.toggle('has-header', !!next.header);
      notificationConfig = next;
      updateNotifications();
      header.update(next.header ?? null, next.active, () => applyConfiguration(next));
    } catch (error) { console.error('Dice scene update failed', error); failed = true; stopFrame(); send('error', currentId); }
  } };
  canvas.addEventListener('webglcontextlost', event => {
    event.preventDefault(); failed = true; stopFrame(); stopPreviewConfetti(); send('error', currentId);
  });
  window.addEventListener('error', () => { failed = true; stopFrame(); send('error', currentId); });
  document.addEventListener('visibilitychange', () => { updateNotifications(); if (document.hidden) { stopRollSounds(); stopPreviewConfetti(); header.stop(); finish(); } });
  const observer = new ResizeObserver(resize);
  observer.observe(canvas);
  observer.observe(tableScene);
  resize();
  // The browser-only harness exercises the same bridge as the native app.
  if (!native.DiceNative && !native.webkit?.messageHandlers?.diceScene) {
    native.DiceScene.receive(JSON.stringify({ ...config, request: { presentationId: 'preview', values: [1, 2, 3, 4, 5], scoringIndices: [0, 4], scoreText: '15 очков', animate: false } }));
  }
} catch (error) {
  console.error('Dice scene initialization failed', error);
  failed = true;
  send('error', currentId);
}
