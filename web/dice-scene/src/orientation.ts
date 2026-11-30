import { Matrix4, Quaternion, Vector3 } from 'three';

// Opposite faces sum to seven. These normals also position the pip meshes.
export const faceNormals = [
  new Vector3(0, 1, 0), new Vector3(1, 0, 0), new Vector3(0, 0, 1),
  new Vector3(0, 0, -1), new Vector3(-1, 0, 0), new Vector3(0, -1, 0),
];
export function orientationFor(value: number): Quaternion {
  if (!Number.isInteger(value) || value < 1 || value > 6) throw new Error('Invalid die value');
  return new Quaternion().setFromUnitVectors(faceNormals[value - 1], new Vector3(0, 1, 0));
}

export function pipOrientationFor(normal: Vector3, settledRotation: Quaternion): Quaternion {
  const outward = normal.clone().applyQuaternion(settledRotation);
  // The camera looks from +Z. On a horizontal face, away from the camera is up on screen.
  const up = Math.abs(outward.y) > .5 ? new Vector3(0, 0, -1) : new Vector3(0, 1, 0);
  const right = up.clone().cross(outward);
  const basis = new Matrix4().makeBasis(right, up, outward);
  return new Quaternion().setFromRotationMatrix(basis).premultiply(settledRotation.clone().invert());
}
