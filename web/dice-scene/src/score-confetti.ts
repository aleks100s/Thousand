const shapes = {
  star: '<path d="M12 1l2.5 7.5L22 11l-7.5 2.5L12 21l-2.5-7.5L2 11l7.5-2.5z"/>',
  spark: '<path d="M12 2v20M2 12h20M5 5l14 14M19 5L5 19" fill="none" stroke="currentColor" stroke-width="2"/>',
  snowflake: '<path d="M12 1v22M2 6l20 12M2 18L22 6M8 3l4 4 4-4M8 21l4-4 4 4M3 9l5 1-1-5M21 9l-5 1 1-5M3 15l5-1-1 5M21 15l-5-1 1 5" fill="none" stroke="currentColor" stroke-width="1.5"/>',
  crystal: '<path d="M12 1L20 9 12 23 4 9z"/><path d="M12 1v22M4 9h16" fill="none" stroke="#fff" stroke-opacity=".6"/>',
  spider: '<path d="M8 9L3 5M7 11H2M8 14l-5 5M16 9l5-4M17 11h5M16 14l5 5" fill="none" stroke="currentColor" stroke-width="2"/><circle cx="12" cy="13" r="5"/><circle cx="12" cy="7" r="3"/>',
  web: '<path d="M12 2v20M2 12h20M5 5l14 14M19 5L5 19M12 5l5 2 2 5-2 5-5 2-5-2-2-5 2-5z" fill="none" stroke="currentColor" stroke-width="1.3"/>',
  planet: '<circle cx="12" cy="12" r="6"/><ellipse cx="12" cy="12" rx="11" ry="3" transform="rotate(-25 12 12)" fill="none" stroke="currentColor" stroke-width="2"/>',
  cherry: '<circle cx="9" cy="16" r="5"/><circle cx="17" cy="15" r="4"/><path d="M9 12Q10 3 17 2M17 11Q16 5 17 2" fill="none" stroke="#638c4a" stroke-width="2"/>',
  sprinkle: '<rect x="4" y="9" width="16" height="6" rx="3"/>',
  gear: '<path d="M10 1h4l1 3 3 1 3-1 2 4-2 2v4l2 2-2 4-3-1-3 1-1 3h-4l-1-3-3-1-3 1-2-4 2-2v-4L1 8l2-4 3 1 3-1z"/><circle cx="12" cy="12" r="4" fill="#503a23"/>',
  block: '<rect x="3" y="4" width="18" height="18" rx="2"/><circle cx="12" cy="12" r="5" fill="#fff" fill-opacity=".4"/><circle cx="12" cy="11" r="4" fill="currentColor"/>',
  flame: '<path d="M12 1c1 5-4 6-2 10 2-1 4-4 5-6 7 6 8 11 4 15-3 4-11 4-14 0C1 15 5 9 8 7c-1 4 1 5 2 5C8 8 13 5 12 1z"/>',
  fly: '<ellipse cx="8" cy="8" rx="5" ry="3" fill-opacity=".55"/><ellipse cx="16" cy="8" rx="5" ry="3" fill-opacity=".55"/><ellipse cx="12" cy="15" rx="4" ry="6"/><circle cx="12" cy="10" r="3"/>',
  cloud: '<path d="M5 17a4 4 0 010-8 5 5 0 019-2 4 4 0 016 4 3 3 0 01-1 6z" fill-opacity=".75"/>',
  eye: '<path d="M1 12Q12-2 23 12 12 26 1 12" fill="#fff"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="2" fill="#151515"/>',
  claw: '<path d="M3 22Q2 8 9 3L8 16zM9 22Q9 7 16 2l-1 15zM16 22Q17 10 22 6l-1 16z"/>',
  heart: '<path d="M12 21S2 15 2 8a5 5 0 0110-2 5 5 0 0110 2c0 7-10 13-10 13z"/>',
  flower: '<circle cx="12" cy="7" r="5"/><circle cx="17" cy="12" r="5"/><circle cx="12" cy="17" r="5"/><circle cx="7" cy="12" r="5"/><circle cx="12" cy="12" r="3" fill="#f4c656"/>',
  petal: '<path d="M12 22C1 16 3 4 12 2c9 2 11 14 0 20z"/>',
  bandage: '<path d="M3 7l16-4 2 14-16 4z"/><path d="M5 11l15-4M5 15l15-4" fill="none" stroke="#927953" stroke-opacity=".5"/>',
  grain: '<circle cx="12" cy="12" r="5"/>',
  clover: '<path d="M12 12C2 12 3 2 9 3c2 0 3 2 3 4 0-2 1-4 3-4 6-1 7 9-3 9 10 0 9 9 3 9-2 0-3-2-3-4 0 2-1 4-3 4-6 0-7-9 3-9z"/>',
  coin: '<circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="7" fill="none" stroke="#fff" stroke-opacity=".6" stroke-width="1.5"/>',
} as const;

type Shape = keyof typeof shapes;
const themes: Record<string, { shapes: Shape[]; colors: string[] }> = {
  starry: { shapes: ['star', 'spark'], colors: ['#ffc656', '#fff0a6'] },
  winter: { shapes: ['snowflake', 'crystal'], colors: ['#ffffff', '#8ed6e8'] },
  spider: { shapes: ['spider', 'web'], colors: ['#242424', '#c9d0d0'] },
  space: { shapes: ['star', 'planet', 'grain'], colors: ['#62e6df', '#89a9ff', '#bd8bed'] },
  cake: { shapes: ['cherry', 'sprinkle'], colors: ['#df3454', '#f47a9b', '#f5d2ad'] },
  brass: { shapes: ['gear', 'spark'], colors: ['#e2bc6c', '#bb8c46'] },
  building_blocks: { shapes: ['block'], colors: ['#ffd359', '#0873bc', '#ef5861'] },
  fire: { shapes: ['flame', 'spark'], colors: ['#ff9b42', '#ef5034', '#ffd359'] },
  rotten: { shapes: ['fly', 'cloud'], colors: ['#56633e', '#a4bd6b', '#999d86'] },
  shine: { shapes: ['crystal', 'spark'], colors: ['#ffe08a', '#ffffff', '#bceaff'] },
  monster: { shapes: ['eye', 'claw'], colors: ['#d58bcb', '#ef6673', '#ffffff'] },
  love: { shapes: ['heart'], colors: ['#f5a6c7', '#e84c70'] },
  flower: { shapes: ['petal', 'flower'], colors: ['#ffffff', '#f5a6c7', '#8dce88'] },
  mummy: { shapes: ['bandage', 'grain'], colors: ['#e2c79c', '#f3e7d0', '#c6a775'] },
  luck: { shapes: ['clover', 'coin'], colors: ['#58c792', '#ffd359'] },
};

/** Animates with the score transfer and removes all particles when it finishes. */
export function createScoreConfetti(skin: string | undefined, origin: { x: number; y: number }) {
  const theme = skin ? themes[skin] : undefined;
  if (!theme) return;
  const layer = document.createElement('div');
  layer.setAttribute('aria-hidden', 'true');
  Object.assign(layer.style, { position: 'fixed', inset: '0', overflow: 'hidden', pointerEvents: 'none', zIndex: '19' });
  document.body.append(layer);
  const particles = Array.from({ length: 22 }, (_, index) => {
    const particle = document.createElement('div');
    const shape = theme.shapes[index % theme.shapes.length];
    particle.innerHTML = `<svg viewBox="0 0 24 24" width="100%" height="100%" fill="currentColor">${shapes[shape]}</svg>`;
    const size = 10 + Math.random() * 12;
    Object.assign(particle.style, { position: 'absolute', left: `${origin.x}px`, top: `${origin.y}px`,
      width: `${size}px`, height: `${size}px`, color: theme.colors[index % theme.colors.length], willChange: 'transform, opacity' });
    layer.append(particle);
    const angle = Math.random() * Math.PI * 2;
    const distance = 55 + Math.random() * 115;
    return { particle, x: Math.cos(angle) * distance, y: Math.sin(angle) * distance - 55, rotation: (Math.random() - .5) * 540 };
  });
  return (progress: number) => {
    if (progress >= 1) { layer.remove(); return; }
    const travel = 1 - (1 - progress) ** 2;
    for (const { particle, x, y, rotation } of particles) {
      particle.style.transform = `translate(${x * travel}px, ${y * travel + 80 * progress * progress}px) translate(-50%, -50%) rotate(${rotation * progress}deg)`;
      particle.style.opacity = String(Math.min(1, (1 - progress) * 3));
    }
  };
}
