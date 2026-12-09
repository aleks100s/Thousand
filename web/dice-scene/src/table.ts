import * as THREE from 'three';
import woodGrain from '../../../composeApp/src/commonMain/composeResources/drawable/wood_dice_grain.jpg?inline';

/** Use the bundled light wood texture for the full-screen table. */
export function createWoodMaterial(renderer: THREE.WebGLRenderer, onLoad: () => void, onError: () => void) {
  const map = new THREE.TextureLoader().load(woodGrain, onLoad, undefined, onError);
  map.colorSpace = THREE.SRGBColorSpace;
  map.wrapS = map.wrapT = THREE.RepeatWrapping;
  map.repeat.set(28, 28);
  map.anisotropy = Math.min(renderer.capabilities.getMaxAnisotropy(), 4);
  return new THREE.MeshStandardMaterial({ map, roughness: .48, metalness: 0 });
}
