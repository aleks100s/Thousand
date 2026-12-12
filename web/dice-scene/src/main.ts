import './design-tokens.css';
import './font.css';
import woodGrain from '../../../composeApp/src/commonMain/composeResources/drawable/wood_dice_grain.jpg?inline';
import * as THREE from 'three';
import { orientationFor } from './orientation';
import { createDiceModels, dieHalfHeight, type DiceSkin } from './dice-models';
import { playRollSounds, stopRollSounds } from './roll-sounds';
import { createWoodMaterial } from './table';
import { createGameHeader, type HeaderState } from './header';
import { createNotifications, type SceneMessage } from './notifications';
import { createScoreTransfer } from './score-transfer';
import { createScoreConfetti } from './score-confetti';
import { createRollDurations, FLIGHT_DURATION_MS, PREVIEW_DURATION_MS, ROLL_DURATION_MS, throwProgress } from './roll-timing';

type Request = { presentationId: string; values: number[]; animate: boolean; scoringIndices?: number[]; scoreText?: string };
type Bounds = { left: number; top: number; right: number; bottom: number };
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
  const diceModels = createDiceModels(renderer, texture => {
    if (!failed && config.skin && diceModels.faceTextures[config.skin] === texture) {
      diceModels.applySkin(config.skin);
      render();
    }
  });

  let dice: THREE.Group[] = [];
  let halos: THREE.Group[] = [];
  let rollDurations: number[] = [];
  let targets: THREE.Vector3[] = [];
  let launches: { origin: THREE.Vector3; axis: THREE.Vector3; delay: number }[] = [];
  let handOffset = 0;
  let impactPending = false;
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
      for (const vertex of diceModels.silhouetteVertices) {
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
    const slots = dice.map((_, i) => {
      const row = Math.floor(i / columns);
      const inRow = Math.min(columns, dice.length - row * columns);
      return { row, column: i % columns - (inRow - 1) / 2 };
    });
    targets = slots.map(({ row, column }) => {
      const x = cx + column * width / columns * .82;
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
    // Start beyond the visible edge, accounting for the tumbling cube's corners.
    const launchZ = worldPoint(.5, 1).z + 1.3 * scale;
    launches = targets.map((target, i) => {
      const { row, column } = slots[i];
      const origin = new THREE.Vector3((column * 1.3 + handOffset) * scale, 0, launchZ);
      const axis = new THREE.Vector3(1, i % 2 ? -.32 : .32, (target.x - origin.x) / (launchZ - target.z)).normalize();
      // The far row leaves the hand first so the two rows separate in flight.
      return { origin, axis, delay: row * 70 + i * 6 };
    });
    dice.forEach(die => die.scale.setScalar(scale));
  }
  function rebuild(request: Request | null) {
    dice.forEach(die => scene.remove(die));
    const scoringIndices = config.isPreview ? undefined : request?.scoringIndices;
    const models = diceModels.buildDice(request?.values ?? [], config.skin, scoringIndices);
    dice = models.dice;
    halos = models.halos;
    dice.forEach(die => scene.add(die));
    layout();
  }
  function pose(elapsedMs: number) {
    const request = config.request;
    if (!request) return;
    dice.forEach((die, i) => {
      const target = targets[i];
      const direction = i % 2 ? -1 : 1;
      die.quaternion.copy(orientationFor(request.values[i]));
      if (previewLaunch) {
        const progress = Math.min(elapsedMs / PREVIEW_DURATION_MS, 1);
        const remaining = 1 - progress, motion = remaining * remaining;
        die.position.copy(target);
        die.position.x += Math.sin(progress * Math.PI * 2 + i) * motion * scale * .35;
        die.position.y += Math.abs(Math.sin(progress * Math.PI * 3)) * remaining * scale * .65;
        die.position.z += direction * motion * scale * .4;
        die.position.x += (previewLaunch.x - target.x) * motion;
        die.position.z += (previewLaunch.z - target.z) * motion;
        die.position.y += Math.sin(progress * Math.PI) * remaining * scale * .65;
        die.quaternion.multiply(new THREE.Quaternion().setFromEuler(new THREE.Euler(
          direction * motion * Math.PI * 4, motion * Math.PI * (3 + i), motion * Math.PI * 2,
        )));
        return;
      }

      const { origin, axis, delay } = launches[i];
      const { flight, roll } = throwProgress(elapsedMs, delay, rollDurations[i]);
      // Land earlier and keep enough momentum for the last few tumbles to stay visible.
      const remaining = (1 - roll) ** 1.65;
      const travel = .54 * flight + .46 * (1 - remaining);
      die.position.lerpVectors(origin, target, travel);
      const angle = Math.PI * (2 * (1 - flight) + (5 + i * .24) * remaining);
      die.quaternion.premultiply(new THREE.Quaternion().setFromAxisAngle(axis, angle));
      const arc = 4 * flight * (1 - flight) * (1.1 + direction * .15);
      const bounce = .4 * remaining * Math.abs(Math.sin(5 * Math.PI * roll * (.75 + .25 * roll)));
      die.position.y = Math.max(target.y + arc * scale, dieHalfHeight(die.quaternion) * scale) + bounce * scale;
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
    const elapsed = now - startedAt - (config.isPreview ? 0 : FLIGHT_DURATION_MS);
    if (elapsed >= (config.isPreview ? PREVIEW_DURATION_MS : ROLL_DURATION_MS)) {
      finish();
      return;
    }
    // Allow a few frames for the native haptics and audio output to start.
    if (impactPending && elapsed >= -60) {
      impactPending = false;
      send('rollStarted', currentId);
      if (config.soundEnabled !== false) {
        try { void playRollSounds(dice.length); }
        catch (error) { console.warn('Dice sound playback failed', error); }
      }
    }
    pose(elapsed);
    render();
    frame = requestAnimationFrame(tick);
  }
  async function startPreviewRoll(id: string, count: number) {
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
      diceModels.applySkin(next.skin);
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
        handOffset = Math.random() - .5;
        impactPending = !config.isPreview;
        rebuild(next.request);
        if (next.request?.animate && config.active && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
          if (config.isPreview) {
            void startPreviewRoll(next.request.presentationId, next.request.values.length);
          } else {
            pose(-FLIGHT_DURATION_MS);
            render();
            frame = requestAnimationFrame(tick);
          }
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
