import dieSound1 from './sounds/die_sound_1.wav?inline';
import dieSound2 from './sounds/die_sound_2.mp3?inline';
import dieSound3 from './sounds/die_sound_3.mp3?inline';
import diceSound from './sounds/dice_sound.wav?inline';

const prepareSound = (source: string) => {
  const sound = new Audio(source);
  sound.preload = 'auto';
  sound.load();
  return sound;
};
const dieSounds = [dieSound1, dieSound2, dieSound3].map(prepareSound);
const diceSounds = prepareSound(diceSound);
let playingSounds: HTMLAudioElement[] = [];

export function stopRollSounds() {
  playingSounds.forEach(sound => sound.pause());
  playingSounds = [];
}

export function playRollSounds(count: number): Promise<void> {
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
