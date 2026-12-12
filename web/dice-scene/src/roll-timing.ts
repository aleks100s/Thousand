export const FLIGHT_DURATION_MS = 210;
export const ROLL_DURATION_MS = 1560 - FLIGHT_DURATION_MS;
export const PREVIEW_DURATION_MS = 1200;
const SETTLE_SPREAD_MS = 400;

// Time zero is the first impact. Later releases still settle on the original roll clock.
export function throwProgress(elapsedMs: number, releaseDelay: number, settleMs: number) {
  const sinceImpact = elapsedMs - releaseDelay;
  return {
    flight: Math.max(0, Math.min(1, 1 + sinceImpact / FLIGHT_DURATION_MS)),
    roll: Math.max(0, Math.min(1, sinceImpact / (settleMs - releaseDelay))),
  };
}

export function createRollDurations(diceCount: number, random = Math.random): number[] {
  if (diceCount === 1) return [ROLL_DURATION_MS];

  const spacing = SETTLE_SPREAD_MS / (diceCount - 1);
  const durations = Array.from({ length: diceCount - 1 }, (_, index) => {
    const jitter = random() * spacing * .4;
    return ROLL_DURATION_MS - SETTLE_SPREAD_MS + index * spacing + jitter;
  });
  durations.push(ROLL_DURATION_MS);

  for (let index = durations.length - 1; index > 0; index--) {
    const other = Math.floor(random() * (index + 1));
    [durations[index], durations[other]] = [durations[other], durations[index]];
  }
  return durations;
}
