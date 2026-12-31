export type MascotMood =
  | 'calm'
  | 'happy'
  | 'sad'
  | 'focused'
  | 'waving'
  | 'worried'
  | 'angry'
  | 'ouch'
  | 'okay'
  | 'wink';

export type MascotGesture =
  | 'idle'
  | 'wave'
  | 'arms-open'
  | 'point-up'
  | 'point-down'
  | 'point-left'
  | 'point-right'
  | 'step'
  | 'dangling'
  | 'cozy-sit'
  | 'cheer'
  | 'shrug'
  | 'peek'
  | 'ticket-pull'
  | 'ticket-look'
  | 'ticket-tuck'
  | 'ouch'
  | 'okay';

export type MascotEmote =
  | 'none'
  | 'wink'
  | 'cheer'
  | 'shrug'
  | 'cozy-sit'
  | 'peek'
  | 'spark'
  | 'sweat'
  | 'tear'
  | 'angry'
  | 'ouch'
  | 'okay';

export type MascotTheme = 'light' | 'dark';

export type WebsiteSectionId =
  | 'hero'
  | 'showcase'
  | 'how-it-works'
  | 'craft'
  | 'brand-cards'
  | 'about'
  | 'faq'
  | 'feedback'
  | 'hoarding';

export interface MascotGaze {
  x: number;
  y: number;
}

export interface MascotPosition {
  x: number;
  y: number;
}

export interface ViewportRect {
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export interface MascotLine {
  id: string;
  kicker?: string;
  text: string;
  mood: MascotMood;
  gesture: MascotGesture;
  emote?: MascotEmote;
}

export interface MascotBeat {
  id: string;
  delayBeforeMs: number;
  typingMs: number;
  displayMs: number;
  kicker: string;
  text: string;
  mood: MascotMood;
  gesture: MascotGesture;
  emote: MascotEmote;
}

export interface MascotDropReaction {
  id: string;
  kicker: string;
  text: string;
  mood: MascotMood;
  gesture: MascotGesture;
  emote: MascotEmote;
}

export interface PendulumChannel {
  angle: number;
  velocity: number;
}

export interface MascotLimbPhysicsState {
  bodyTilt: PendulumChannel;
  leftArm: PendulumChannel;
  rightArm: PendulumChannel;
  leftLeg: PendulumChannel;
  rightLeg: PendulumChannel;
}

export interface MascotSectionGuide {
  section: WebsiteSectionId;
  kicker: string;
  summary: string;
  extraTip: string;
  mood: MascotMood;
  gesture: MascotGesture;
}

export interface MascotPalette {
  shell: string;
  shellInner: string;
  shellStroke: string;
  face: string;
  faceStroke: string;
  ink: string;
  eye: string;
  pupilHighlight: string;
  lime: string;
  limeDeep: string;
  ticketBg: string;
  ticketStroke: string;
  shadow: string;
  bubbleBg: string;
  bubbleBorder: string;
  bubbleHighlight: string;
  bubbleText: string;
  bubbleMeta: string;
}

export const MAVO_MASCOT_DEFAULT_NAME = 'Sugo';

/**
 * Returns a warm Indian greeting aware of the visitor's actual local time of day.
 */
export function getTimeOfDayGreeting(hour = new Date().getHours()): {
  kicker: string;
  text: string;
} {
  const safeHour = ((Math.trunc(Number.isFinite(hour) ? hour : 12) % 24) + 24) % 24;
  if (safeHour >= 5 && safeHour < 12) {
    return {
      kicker: 'Good morning',
      text: "Namaste! Good morning, I'm Sugo.",
    };
  }
  if (safeHour >= 12 && safeHour < 17) {
    return {
      kicker: 'Good afternoon',
      text: "Namaste! Good afternoon, I'm Sugo.",
    };
  }
  if (safeHour >= 17 && safeHour < 21) {
    return {
      kicker: 'Good evening',
      text: "Namaste! Good evening, I'm Sugo.",
    };
  }
  return {
    kicker: 'Good night',
    text: "Namaste! Good night, I'm Sugo.",
  };
}

/**
 * Resolves Sugo's facial mood while held/dragged continuously:
 * - under 2.4s: happy
 * - 2.4s to 4.2s: worried
 * - 4.2s+: angry (and releasing drops Sugo to the bottom with an ouch!)
 */
export function resolveHoldMood(holdDurationMs: number): {
  mood: 'happy' | 'worried' | 'angry';
  emote: MascotEmote;
} {
  if (holdDurationMs >= 4200) {
    return { mood: 'angry', emote: 'angry' };
  }
  if (holdDurationMs >= 2400) {
    return { mood: 'worried', emote: 'sweat' };
  }
  return { mood: 'happy', emote: 'none' };
}

/**
 * Builds the timed one-shot first-visit intro beats with live Namaste time-of-day greeting.
 * Wave happens only briefly during the first greeting, then arms drop naturally to rest.
 */
export function buildMascotIntroSequence(hour = new Date().getHours()): MascotBeat[] {
  const greeting = getTimeOfDayGreeting(hour);
  return [
    {
      id: 'intro-namaste',
      delayBeforeMs: 2600,
      typingMs: 850,
      displayMs: 3600,
      kicker: greeting.kicker,
      text: greeting.text,
      mood: 'waving',
      gesture: 'wave',
      emote: 'spark',
    },
    {
      id: 'intro-phone',
      delayBeforeMs: 3000,
      typingMs: 820,
      displayMs: 3800,
      kicker: 'Try it',
      text: 'Tap inside the phone preview.',
      mood: 'okay',
      gesture: 'okay',
      emote: 'okay',
    },
    {
      id: 'intro-scroll',
      delayBeforeMs: 4000,
      typingMs: 880,
      displayMs: 3800,
      kicker: 'Still there?',
      text: 'Are you still there? Go on, scroll.',
      mood: 'wink',
      gesture: 'peek',
      emote: 'wink',
    },
  ];
}

export const MAVO_MASCOT_INTRO_SEQUENCE: readonly MascotBeat[] = buildMascotIntroSequence(10);

export const MAVO_MASCOT_DROP_REACTIONS: readonly MascotDropReaction[] = [
  {
    id: 'nice-spot',
    kicker: 'Settled',
    text: "Nice spot. I'll sit right here.",
    mood: 'okay',
    gesture: 'cozy-sit',
    emote: 'okay',
  },
  {
    id: 'fun-ride',
    kicker: 'Whoa',
    text: 'Whoa, smooth landing!',
    mood: 'happy',
    gesture: 'cheer',
    emote: 'cheer',
  },
  {
    id: 'legs-catching-up',
    kicker: 'Phew',
    text: 'Good catch, feeling comfy.',
    mood: 'wink',
    gesture: 'shrug',
    emote: 'wink',
  },
  {
    id: 'good-view',
    kicker: 'Perched',
    text: 'Good view from over here.',
    mood: 'happy',
    gesture: 'peek',
    emote: 'peek',
  },
];

export const MAVO_MASCOT_OUCH_REACTIONS: readonly MascotDropReaction[] = [
  {
    id: 'ouch-1',
    kicker: 'Ouch!',
    text: 'Ouch! That was not a smooth landing!',
    mood: 'ouch',
    gesture: 'ouch',
    emote: 'ouch',
  },
  {
    id: 'ouch-2',
    kicker: 'Oof!',
    text: 'Oof! Warn me before you drop me!',
    mood: 'ouch',
    gesture: 'ouch',
    emote: 'ouch',
  },
  {
    id: 'ouch-3',
    kicker: 'Dizzy',
    text: 'My head is spinning after that fall!',
    mood: 'ouch',
    gesture: 'ouch',
    emote: 'ouch',
  },
];

export const MAVO_MASCOT_LINES: readonly MascotLine[] = [
  {
    id: 'okay-good',
    kicker: 'Okay',
    text: 'Okay, good! Everything looks steady.',
    mood: 'okay',
    gesture: 'okay',
    emote: 'okay',
  },
  {
    id: 'pocket-ticket',
    kicker: 'Pocket',
    text: 'I keep my ₹ ticket tucked in my pocket.',
    mood: 'wink',
    gesture: 'arms-open',
    emote: 'wink',
  },
  {
    id: 'no-long-hold',
    kicker: 'Heads up',
    text: 'Short drags are fun, long holds make me dizzy!',
    mood: 'worried',
    gesture: 'shrug',
    emote: 'sweat',
  },
  {
    id: 'namaste-tip',
    kicker: 'Namaste',
    text: 'Namaste! Scroll anytime to look around.',
    mood: 'happy',
    gesture: 'point-down',
    emote: 'spark',
  },
  {
    id: 'closing',
    kicker: 'Cozy',
    text: 'Found a nice spot right here.',
    mood: 'calm',
    gesture: 'cozy-sit',
    emote: 'cozy-sit',
  },
  {
    id: 'chai-expense',
    kicker: 'Funny',
    text: 'Wait… does chai count as a shop expense?',
    mood: 'wink',
    gesture: 'shrug',
    emote: 'peek',
  },
  {
    id: 'gst-hide',
    kicker: 'Oops',
    text: 'Someone said GST? I almost hid in my pocket!',
    mood: 'worried',
    gesture: 'arms-open',
    emote: 'sweat',
  },
  {
    id: 'sad-quiet',
    kicker: 'Sniff',
    text: 'Aw, it got quiet… tap me again?',
    mood: 'sad',
    gesture: 'cozy-sit',
    emote: 'tear',
  },
  {
    id: 'sad-ticket',
    kicker: 'Oh no',
    text: 'My ₹ ticket got crinkled a little…',
    mood: 'sad',
    gesture: 'shrug',
    emote: 'tear',
  },
  {
    id: 'happy-rush',
    kicker: 'Yay!',
    text: 'Zero stress today. Smooth billing vibes!',
    mood: 'happy',
    gesture: 'cheer',
    emote: 'cheer',
  },
  {
    id: 'tickle-warn',
    kicker: 'Hehe',
    text: 'Careful, I tickle if you tap me twice!',
    mood: 'happy',
    gesture: 'arms-open',
    emote: 'spark',
  },
  {
    id: 'math-flex',
    kicker: 'Smart',
    text: 'I check every paisa faster than blinking… mostly.',
    mood: 'focused',
    gesture: 'point-up',
    emote: 'spark',
  },
  {
    id: 'boss-look',
    kicker: 'Hey!',
    text: 'Looking sharp today, boss!',
    mood: 'wink',
    gesture: 'okay',
    emote: 'wink',
  },
  {
    id: 'pocket-secret',
    kicker: 'Secret',
    text: 'Try holding and dragging me for 5 seconds!',
    mood: 'wink',
    gesture: 'peek',
    emote: 'peek',
  },
  {
    id: 'sad-scroll',
    kicker: 'Miss you',
    text: 'Even my feet miss scrolling around.',
    mood: 'sad',
    gesture: 'point-down',
    emote: 'tear',
  },
];

export const MAVO_MASCOT_INTERACTION_GESTURES: readonly MascotGesture[] = [
  'okay',
  'arms-open',
  'point-up',
  'point-down',
  'point-left',
  'point-right',
  'cheer',
  'shrug',
  'peek',
  'cozy-sit',
];

export const MAVO_MASCOT_TAP_MOODS: readonly MascotMood[] = [
  'happy',
  'sad',
  'wink',
  'okay',
  'calm',
  'focused',
  'worried',
];

export function pickRandomItemIndex(
  length: number,
  excludeIndex = -1,
  rng: () => number = Math.random
): number {
  if (length <= 1) return 0;
  const raw = Math.max(0, Math.min(0.999999, Number.isFinite(rng()) ? rng() : 0));
  const candidate = Math.floor(raw * length);
  if (candidate !== excludeIndex) return candidate;
  const step = 1 + Math.floor(raw * (length - 1));
  return (candidate + step) % length;
}

export function pickRandomFromList<T>(
  items: readonly T[],
  excludeIndex = -1,
  rng: () => number = Math.random
): { index: number; item: T } {
  const index = pickRandomItemIndex(items.length, excludeIndex, rng);
  return { index, item: items[index] };
}

/**
 * Randomizes card take-in (typing) and take-out (auto-hide) timing within comfortable
 * readable bounds so Sugo feels alive without cutting off messages too early.
 */
export function pickRandomCardTiming(rng: () => number = Math.random): {
  typingMs: number;
  displayMs: number;
} {
  const r1 = Math.max(0, Math.min(0.999999, Number.isFinite(rng()) ? rng() : 0.5));
  const r2 = Math.max(0, Math.min(0.999999, Number.isFinite(rng()) ? rng() : 0.5));
  return {
    typingMs: Math.round(360 + r1 * 680), // 360ms–1040ms take-in typing feel
    displayMs: Math.round(3200 + r2 * 2400), // 3.2s–5.6s take-out reading window
  };
}

const EMOTE_FOR_MOOD: Record<MascotMood, MascotEmote[]> = {
  happy: ['cheer', 'spark', 'none'],
  sad: ['tear', 'none'],
  wink: ['wink', 'spark'],
  okay: ['okay', 'none'],
  calm: ['cozy-sit', 'none'],
  focused: ['spark', 'peek', 'none'],
  worried: ['sweat', 'peek'],
  waving: ['spark', 'cheer'],
  angry: ['angry'],
  ouch: ['ouch'],
};

export function pickRandomMascotTapReaction(
  prev: { lineIndex?: number; gestureIndex?: number; mood?: MascotMood | null } = {},
  rng: () => number = Math.random
): {
  lineIndex: number;
  gestureIndex: number;
  kicker: string;
  line: MascotLine;
  mood: MascotMood;
  gesture: MascotGesture;
  emote: MascotEmote;
  typingMs: number;
  displayMs: number;
} {
  const lineIndex = pickRandomItemIndex(MAVO_MASCOT_LINES.length, prev.lineIndex ?? -1, rng);
  const line = MAVO_MASCOT_LINES[lineIndex];
  const gestureIndex = pickRandomItemIndex(
    MAVO_MASCOT_INTERACTION_GESTURES.length,
    prev.gestureIndex ?? -1,
    rng
  );
  const gesture = MAVO_MASCOT_INTERACTION_GESTURES[gestureIndex];

  // 65% honor line mood (if distinct from previous), 35% spice up with a random mood expression
  const roll = Math.max(0, Math.min(0.999999, Number.isFinite(rng()) ? rng() : 0.2));
  let mood: MascotMood = line.mood;
  if (roll > 0.65 || (prev.mood && mood === prev.mood)) {
    const moodChoices = MAVO_MASCOT_TAP_MOODS.filter((m) => m !== prev.mood);
    mood = moodChoices[Math.floor((roll / 1) * moodChoices.length)] ?? line.mood;
  }

  const emotes = EMOTE_FOR_MOOD[mood] ?? ['spark'];
  const emote =
    line.emote && mood === line.mood
      ? line.emote
      : emotes[Math.floor(Math.max(0, Math.min(0.999999, rng())) * emotes.length)] ?? 'none';

  const { typingMs, displayMs } = pickRandomCardTiming(rng);

  return {
    lineIndex,
    gestureIndex,
    kicker: line.kicker ?? 'Note',
    line,
    mood,
    gesture,
    emote,
    typingMs,
    displayMs,
  };
}

export function getNextMascotGesture(currentIndex: number): {
  index: number;
  gesture: MascotGesture;
} {
  const safe = Number.isFinite(currentIndex) ? Math.trunc(currentIndex) : 0;
  const nextIndex =
    ((safe + 1) % MAVO_MASCOT_INTERACTION_GESTURES.length +
      MAVO_MASCOT_INTERACTION_GESTURES.length) %
    MAVO_MASCOT_INTERACTION_GESTURES.length;
  return {
    index: nextIndex,
    gesture: MAVO_MASCOT_INTERACTION_GESTURES[nextIndex],
  };
}

export function createInitialLimbPhysics(): MascotLimbPhysicsState {
  return {
    bodyTilt: { angle: 0, velocity: 0 },
    leftArm: { angle: 0, velocity: 0 },
    rightArm: { angle: 0, velocity: 0 },
    leftLeg: { angle: 0, velocity: 0 },
    rightLeg: { angle: 0, velocity: 0 },
  };
}

function clampAngle(val: number, maxDeg: number): number {
  return Math.max(-maxDeg, Math.min(maxDeg, val));
}

function integratePendulum(
  ch: PendulumChannel,
  targetDeg: number,
  stiffness: number,
  damping: number,
  dt: number,
  maxDeg: number
): PendulumChannel {
  const accel = (targetDeg - ch.angle) * stiffness - ch.velocity * damping;
  const nextVel = ch.velocity + accel * dt;
  const nextAngle = clampAngle(ch.angle + nextVel * dt, maxDeg);
  return {
    angle: Number.isFinite(nextAngle) ? nextAngle : 0,
    velocity: Number.isFinite(nextVel) ? nextVel : 0,
  };
}

/**
 * Pure damped-pendulum physics step driving Sugo's body tilt, arms, and legs
 * proportionally to cursor velocity while picked up and dragged, then settling smoothly.
 */
export function stepMascotLimbPhysics(
  state: MascotLimbPhysicsState,
  vxPxPerSec: number,
  vyPxPerSec: number,
  dtSec: number,
  isHeld: boolean
): MascotLimbPhysicsState {
  const dt = Math.min(0.04, Math.max(0.004, Number.isFinite(dtSec) ? dtSec : 0.016));
  const vx = Math.max(-2200, Math.min(2200, Number.isFinite(vxPxPerSec) ? vxPxPerSec : 0));
  const vy = Math.max(-2200, Math.min(2200, Number.isFinite(vyPxPerSec) ? vyPxPerSec : 0));

  if (!isHeld) {
    return {
      bodyTilt: integratePendulum(state.bodyTilt, 0, 120, 14, dt, 26),
      leftArm: integratePendulum(state.leftArm, 0, 110, 12, dt, 78),
      rightArm: integratePendulum(state.rightArm, 0, 110, 12, dt, 78),
      leftLeg: integratePendulum(state.leftLeg, 0, 130, 13, dt, 58),
      rightLeg: integratePendulum(state.rightLeg, 0, 130, 13, dt, 58),
    };
  }

  // Horizontal inertia: dragging right tilts torso slightly right while legs/arms trail left
  const bodyTarget = clampAngle(vx * 0.024, 24);
  const verticalFlare = clampAngle(-vy * 0.018, 22);
  const armLag = clampAngle(vx * 0.045, 58);
  const legLag = clampAngle(vx * 0.052, 52);

  // Subtle asymmetry between left & right limbs makes motion feel genuinely physical
  return {
    bodyTilt: integratePendulum(state.bodyTilt, bodyTarget, 92, 9.5, dt, 28),
    leftArm: integratePendulum(state.leftArm, 28 + armLag + verticalFlare, 74, 6.2, dt, 86),
    rightArm: integratePendulum(state.rightArm, -24 + armLag - verticalFlare, 68, 6.0, dt, 86),
    leftLeg: integratePendulum(state.leftLeg, 8 + legLag + vy * 0.008, 62, 5.4, dt, 62),
    rightLeg: integratePendulum(state.rightLeg, -8 + legLag - vy * 0.008, 56, 5.2, dt, 62),
  };
}

/**
 * Clamps and normalizes pointer offset into a gentle eye-tracking offset
 * in SVG coordinate units so pupils never drift outside the eye whites.
 */
export function computeMascotGaze(
  dx: number,
  dy: number,
  maxOffset = 2.6
): MascotGaze {
  if (!Number.isFinite(dx) || !Number.isFinite(dy)) {
    return { x: 0, y: 0 };
  }
  const dist = Math.hypot(dx, dy);
  if (dist < 1) {
    return { x: 0, y: 0 };
  }
  const scale = Math.min(1, dist / 240);
  const clamped = maxOffset * scale;
  return {
    x: Number(((dx / dist) * clamped).toFixed(2)),
    y: Number(((dy / dist) * clamped).toFixed(2)),
  };
}

/**
 * Clamps mascot viewport coordinates so it can be dragged and left anywhere
 * on the screen without clipping past viewport edges or under the fixed navbar.
 */
export function clampMascotPosition(
  x: number,
  y: number,
  viewportWidth: number,
  viewportHeight: number,
  size: number,
  padding = 14,
  topSafeOffset = 78
): MascotPosition {
  const minX = padding;
  const maxX = Math.max(minX, viewportWidth - size - padding);
  const minY = Math.max(padding, topSafeOffset);
  const maxY = Math.max(minY, viewportHeight - size - padding);

  const safeX = Number.isFinite(x) ? x : minX;
  const safeY = Number.isFinite(y) ? y : maxY;

  return {
    x: Math.round(Math.min(maxX, Math.max(minX, safeX))),
    y: Math.round(Math.min(maxY, Math.max(minY, safeY))),
  };
}

/**
 * Chooses whether the speech note opens to the left or right of the mascot
 * based on its horizontal screen position so it never gets cut off near edges.
 */
export function resolveBubbleSide(
  x: number,
  size: number,
  viewportWidth: number,
  noteWidth = 0
): 'left' | 'right' {
  const center = x + size / 2;
  const preferLeft = center > viewportWidth * 0.5;
  if (noteWidth > 0 && viewportWidth > 0) {
    const gap = 12;
    const margin = 10;
    const fitsRight = x + size + gap + noteWidth <= viewportWidth - margin;
    const fitsLeft = x - gap - noteWidth >= margin;
    if (preferLeft && !fitsLeft && fitsRight) return 'right';
    if (!preferLeft && !fitsRight && fitsLeft) return 'left';
  }
  return preferLeft ? 'left' : 'right';
}

export type MascotBubblePlacement = 'left' | 'right' | 'above' | 'below';

export interface MascotSmartBubbleLayout {
  placement: MascotBubblePlacement;
  /** Offset in px relative to the mascot's own top-left corner. */
  offsetX: number;
  offsetY: number;
  /** Available wrapped card max-width in px fitted cleanly against nearby obstacles. */
  maxWidth: number;
  /** Computed viewport rect occupied by the reply card. */
  rect: ViewportRect;
}

/**
 * Resolves whether the glass card sits left, right, or above Sugo so it stays
 * strictly inside narrow mobile viewports even when dragged near center.
 */
export function resolveBubblePlacement(
  x: number,
  y: number,
  size: number,
  viewportWidth: number,
  noteWidth = 244,
  noteHeight = 88
): MascotBubblePlacement {
  const gap = 12;
  const margin = 10;
  const fitsRight = x + size + gap + noteWidth <= viewportWidth - margin;
  const fitsLeft = x - gap - noteWidth >= margin;

  if (fitsLeft || fitsRight) {
    return resolveBubbleSide(x, size, viewportWidth, noteWidth);
  }
  if (y - gap - noteHeight >= 74) {
    return 'above';
  }
  return resolveBubbleSide(x, size, viewportWidth, noteWidth);
}

/**
 * Evaluates all four sides around Sugo (right, left, above, below) — including
 * edge-safe clamped offsets and obstacle-wrapped card widths — and picks the clearest
 * spot that does not overlap nearby devices, text, buttons, cards, or viewport edges.
 */
export function resolveSmartBubbleLayout(params: {
  x: number;
  y: number;
  size: number;
  viewportWidth: number;
  viewportHeight: number;
  noteWidth: number;
  noteHeight: number;
  textLength?: number;
  obstacles: readonly ViewportRect[];
  gap?: number;
  margin?: number;
  topSafeOffset?: number;
}): MascotSmartBubbleLayout {
  const {
    x,
    y,
    size,
    viewportWidth,
    viewportHeight,
    obstacles,
    textLength = 68,
    gap = 12,
    margin = 10,
    topSafeOffset = 84,
  } = params;

  const minWrapWidth = Math.min(168, Math.max(132, viewportWidth - margin * 2));
  const targetWidth = Math.max(
    minWrapWidth,
    Math.min(params.noteWidth, Math.max(minWrapWidth, viewportWidth - margin * 2))
  );
  const safeMaxH = Math.max(84, viewportHeight - topSafeOffset - margin);
  const baseHeight = Math.max(84, Math.min(params.noteHeight, safeMaxH));

  // Estimate real wrapped card height: header (~26px) + text lines (~17.5px/line) + Hide Sugo footer (~42px) + padding (~18px)
  const estimateWrappedHeight = (w: number) => {
    const innerTextWidth = Math.max(76, w - 62);
    const charsPerLine = Math.max(12, Math.floor(innerTextWidth / 6.7));
    const lines = Math.max(1, Math.ceil(Math.max(24, textLength) / charsPerLine));
    const estimated = 86 + lines * 18;
    return Math.min(safeMaxH, Math.max(baseHeight, estimated));
  };

  const maxCardY = (h: number) => Math.max(topSafeOffset, viewportHeight - margin - h);
  const maxCardX = (w: number) => Math.max(margin, viewportWidth - margin - w);
  const clampY = (val: number, h: number) => Math.max(topSafeOffset, Math.min(maxCardY(h), val));
  const clampX = (val: number, w: number) => Math.max(margin, Math.min(maxCardX(w), val));

  const pad = 8;
  const sideClearWidth = (placement: 'left' | 'right', cardY: number, h: number): number => {
    const bandTop = cardY - 4;
    const bandBottom = cardY + h + 4;
    if (placement === 'right') {
      const startX = x + size + gap;
      let limitRight = viewportWidth - margin;
      for (const obs of obstacles) {
        if (obs.bottom > bandTop && obs.top < bandBottom && obs.left >= startX - 6 && obs.right > startX) {
          limitRight = Math.min(limitRight, obs.left - pad);
        }
      }
      return Math.floor(limitRight - startX);
    }
    const endX = x - gap;
    let limitLeft = margin;
    for (const obs of obstacles) {
      if (obs.bottom > bandTop && obs.top < bandBottom && obs.right <= endX + 6 && obs.left < endX) {
        limitLeft = Math.max(limitLeft, obs.right + pad);
      }
    }
    return Math.floor(endX - limitLeft);
  };

  const pushUnique = (
    list: Array<{
      placement: MascotBubblePlacement;
      cardX: number;
      cardY: number;
      width: number;
      height: number;
      shiftPenalty: number;
    }>,
    placement: MascotBubblePlacement,
    cardX: number,
    cardY: number,
    width: number,
    height: number,
    idealX: number,
    idealY: number
  ) => {
    const rx = Math.round(cardX);
    const ry = Math.round(cardY);
    const rw = Math.round(width);
    const rh = Math.round(height);
    if (
      list.some(
        (c) => c.placement === placement && c.cardX === rx && c.cardY === ry && c.width === rw
      )
    ) {
      return;
    }
    const narrowPenalty = Math.max(0, targetWidth - rw) * 0.45;
    const shiftPenalty = Math.hypot(rx - idealX, ry - idealY) * 0.35 + narrowPenalty;
    list.push({ placement, cardX: rx, cardY: ry, width: rw, height: rh, shiftPenalty });
  };

  const candidates: Array<{
    placement: MascotBubblePlacement;
    cardX: number;
    cardY: number;
    width: number;
    height: number;
    shiftPenalty: number;
  }> = [];

  const idealRightX = x + size + gap;
  const idealCenterY = y + size * 0.46 - baseHeight / 2;
  const idealCenterX = x + size / 2 - targetWidth / 2;

  // Right & Left candidates (both full width AND obstacle-wrapped narrow widths)
  for (const placement of ['right', 'left'] as const) {
    const widthsToTry = new Set<number>([targetWidth]);
    for (const rawY of [idealCenterY, clampY(idealCenterY, baseHeight), clampY(y, baseHeight)]) {
      const clearW = sideClearWidth(placement, rawY, baseHeight);
      if (clearW >= minWrapWidth && clearW < targetWidth) {
        widthsToTry.add(Math.max(minWrapWidth, Math.min(targetWidth, clearW)));
      }
    }
    for (const w of widthsToTry) {
      const h = estimateWrappedHeight(w);
      const cardX = placement === 'right' ? x + size + gap : x - gap - w;
      const idealX = placement === 'right' ? idealRightX : x - gap - targetWidth;
      for (const rawY of [
        y + size * 0.46 - h / 2,
        clampY(y + size * 0.46 - h / 2, h),
        clampY(y, h),
        clampY(y + size - h, h),
      ]) {
        pushUnique(candidates, placement, cardX, rawY, w, h, idealX, idealCenterY);
      }
    }
  }

  // Above & Below candidates (both full width AND compact wrapped width)
  const verticalWidths = targetWidth > minWrapWidth + 32
    ? [targetWidth, Math.round(Math.max(minWrapWidth, targetWidth * 0.78))]
    : [targetWidth];
  for (const w of verticalWidths) {
    const h = estimateWrappedHeight(w);
    const aboveY = y - gap - h;
    const belowY = y + size + gap;
    const centerX = x + size / 2 - w / 2;
    for (const rawX of [clampX(centerX, w), clampX(x, w), clampX(x + size - w, w)]) {
      pushUnique(candidates, 'above', rawX, aboveY, w, h, idealCenterX, aboveY);
      pushUnique(candidates, 'below', rawX, belowY, w, h, idealCenterX, belowY);
    }
  }

  const centerOnLeftHalf = x + size / 2 <= viewportWidth * 0.5;
  const sideBias: Record<MascotBubblePlacement, number> = centerOnLeftHalf
    ? { right: 0, left: 28, above: 48, below: 64 }
    : { left: 0, right: 28, above: 48, below: 64 };

  const inflate = (r: ViewportRect, p: number): ViewportRect => ({
    left: r.left - p,
    top: r.top - p,
    right: r.right + p,
    bottom: r.bottom + p,
  });

  let best: MascotSmartBubbleLayout | null = null;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const cand of candidates) {
    const rect: ViewportRect = {
      left: cand.cardX,
      top: cand.cardY,
      right: cand.cardX + cand.width,
      bottom: cand.cardY + cand.height,
    };

    const overflowLeft = Math.max(0, margin - rect.left);
    const overflowRight = Math.max(0, rect.right - (viewportWidth - margin));
    const overflowTop = Math.max(0, topSafeOffset - rect.top);
    const overflowBottom = Math.max(0, rect.bottom - (viewportHeight - margin));
    const overflowPenalty = (overflowLeft + overflowRight + overflowTop + overflowBottom) * 40000;

    let overlapArea = 0;
    let breathingArea = 0;
    const paddedRect = inflate(rect, 8);
    for (const obs of obstacles) {
      overlapArea += computeRectOverlapArea(rect, obs);
      breathingArea += computeRectOverlapArea(paddedRect, obs);
    }

    const score =
      overflowPenalty +
      overlapArea * 24 +
      breathingArea * 0.12 +
      cand.shiftPenalty +
      sideBias[cand.placement];

    if (score < bestScore) {
      bestScore = score;
      best = {
        placement: cand.placement,
        offsetX: Math.round(cand.cardX - x),
        offsetY: Math.round(cand.cardY - y),
        maxWidth: Math.round(cand.width),
        rect,
      };
    }
  }

  return (
    best ?? {
      placement: centerOnLeftHalf ? 'right' : 'left',
      offsetX: Math.round((centerOnLeftHalf ? idealRightX : x - gap - targetWidth) - x),
      offsetY: Math.round(clampY(idealCenterY, baseHeight) - y),
      maxWidth: Math.round(targetWidth),
      rect: {
        left: centerOnLeftHalf ? idealRightX : x - gap - targetWidth,
        top: clampY(idealCenterY, baseHeight),
        right: (centerOnLeftHalf ? idealRightX : x - gap - targetWidth) + targetWidth,
        bottom: clampY(idealCenterY, baseHeight) + baseHeight,
      },
    }
  );
}

/**
 * Computes intersection area between two viewport rectangles.
 */
export function computeRectOverlapArea(a: ViewportRect, b: ViewportRect): number {
  const overlapW = Math.min(a.right, b.right) - Math.max(a.left, b.left);
  if (overlapW <= 0) return 0;
  const overlapH = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
  if (overlapH <= 0) return 0;
  return overlapW * overlapH;
}

/**
 * Builds the combined bounding box for the mascot (and its glass note when open)
 * at candidate coordinate (x, y) so obstacle avoidance protects both mascot and card.
 */
function buildAssemblyRect(
  x: number,
  y: number,
  size: number,
  viewportWidth: number,
  includeNote: boolean,
  noteWidth: number,
  noteHeight: number
): ViewportRect {
  const avatarPad = 4;
  if (!includeNote) {
    return {
      left: x - avatarPad,
      top: y - avatarPad,
      right: x + size + avatarPad,
      bottom: y + size + avatarPad,
    };
  }

  const placement = resolveBubblePlacement(
    x,
    y,
    size,
    viewportWidth,
    noteWidth,
    noteHeight
  );
  const gap = 12;

  if (placement === 'above') {
    const center = x + size / 2;
    const noteLeft = Math.max(
      10,
      Math.min(viewportWidth - noteWidth - 10, center - noteWidth / 2)
    );
    const noteTop = y - gap - noteHeight;
    return {
      left: Math.min(x, noteLeft) - avatarPad,
      top: noteTop - avatarPad,
      right: Math.max(x + size, noteLeft + noteWidth) + avatarPad,
      bottom: y + size + avatarPad,
    };
  }

  const noteTop = y + size / 2 - noteHeight / 2;
  const noteBottom = noteTop + noteHeight;

  const left = placement === 'left' ? x - gap - noteWidth : x;
  const right = placement === 'left' ? x + size : x + size + gap + noteWidth;

  return {
    left: left - avatarPad,
    top: Math.min(y, noteTop) - avatarPad,
    right: right + avatarPad,
    bottom: Math.max(y + size, noteBottom) + avatarPad,
  };
}

export function isPhoneViewport(viewportWidth: number): boolean {
  return viewportWidth < 640;
}

export function getMascotResponsiveSize(baseSize: number, viewportWidth: number): number {
  if (isPhoneViewport(viewportWidth)) {
    return Math.min(baseSize, 72);
  }
  if (viewportWidth <= 1024) {
    return Math.min(baseSize, 96);
  }
  return baseSize;
}

/**
 * Curated designated resting & answering spots for compact phone viewports.
 * Prioritizes calm left-spaced safe margins so Sugo never sits across the
 * centered phone preview or cards when answering.
 */
export function getPhoneDockSpots(
  viewportWidth: number,
  viewportHeight: number,
  size: number,
  margin = 12,
  topSafeOffset = 76
): MascotPosition[] {
  const bottomY = Math.max(topSafeOffset, viewportHeight - size - margin);
  const midLeftY = Math.round(viewportHeight * 0.64 - size / 2);
  const upperLeftY = Math.round(viewportHeight * 0.44 - size / 2);
  const rawSpots: MascotPosition[] = [
    { x: margin, y: bottomY }, // primary: bottom-left
    { x: margin, y: midLeftY }, // left gutter beside phone/content
    { x: margin, y: upperLeftY }, // upper-left calm margin
    { x: viewportWidth - size - margin, y: bottomY }, // fallback: bottom-right
  ];

  const seen = new Set<string>();
  const spots: MascotPosition[] = [];
  for (const raw of rawSpots) {
    const clamped = clampMascotPosition(
      raw.x,
      raw.y,
      viewportWidth,
      viewportHeight,
      size,
      margin,
      topSafeOffset
    );
    const key = `${clamped.x},${clamped.y}`;
    if (!seen.has(key)) {
      seen.add(key);
      spots.push(clamped);
    }
  }
  return spots;
}

export function isAtPhoneDockSpot(
  pos: MascotPosition,
  spots: readonly MascotPosition[],
  tolerance = 14
): boolean {
  return spots.some((s) => Math.hypot(pos.x - s.x, pos.y - s.y) <= tolerance);
}

/**
 * Chooses the best designated phone dock spot (preferring clear left-spaced spots,
 * breaking ties by proximity to preferred/current coordinates).
 */
export function resolveNearestPhoneDockSpot(params: {
  current: MascotPosition;
  preferred?: MascotPosition;
  viewportWidth: number;
  viewportHeight: number;
  size: number;
  obstacles: readonly ViewportRect[];
  margin?: number;
  topSafeOffset?: number;
}): MascotPosition {
  const {
    current,
    preferred,
    viewportWidth,
    viewportHeight,
    size,
    obstacles,
    margin = 12,
    topSafeOffset = 76,
  } = params;

  const spots = getPhoneDockSpots(viewportWidth, viewportHeight, size, margin, topSafeOffset);
  const anchor = preferred ?? current;
  let best = spots[0];
  let bestScore = Number.POSITIVE_INFINITY;

  spots.forEach((spot, idx) => {
    const box: ViewportRect = {
      left: spot.x - 4,
      top: spot.y - 4,
      right: spot.x + size + 4,
      bottom: spot.y + size + 4,
    };
    let overlap = 0;
    for (const obs of obstacles) {
      overlap += computeRectOverlapArea(box, obs);
    }
    const isLeftSpot = spot.x + size / 2 <= viewportWidth * 0.5;
    const leftPreference = isLeftSpot ? 0 : 90;
    const spotOrderBias = idx * 14;
    const dist = Math.hypot(spot.x - anchor.x, spot.y - anchor.y) * 0.18;
    const score = overlap * 24 + leftPreference + spotOrderBias + dist;
    if (score < bestScore) {
      bestScore = score;
      best = spot;
    }
  });

  return best;
}

/**
 * Dedicated phone answering-card layout: cleanly docks Sugo's frosted glass card
 * right beside (or directly above/below) the designated phone spot, guaranteeing
 * full readability with zero viewport edge clipping.
 */
export function resolvePhoneCardLayout(params: {
  x: number;
  y: number;
  size: number;
  viewportWidth: number;
  viewportHeight: number;
  noteHeight: number;
  textLength?: number;
  obstacles: readonly ViewportRect[];
  gap?: number;
  margin?: number;
  topSafeOffset?: number;
}): MascotSmartBubbleLayout {
  const {
    x,
    y,
    size,
    viewportWidth,
    viewportHeight,
    obstacles,
    textLength = 68,
    gap = 10,
    margin = 12,
    topSafeOffset = 74,
  } = params;

  const safeMaxH = Math.max(88, viewportHeight - topSafeOffset - margin);
  const estimateHeight = (w: number) => {
    const innerTextWidth = Math.max(86, w - 58);
    const charsPerLine = Math.max(14, Math.floor(innerTextWidth / 6.7));
    const lines = Math.max(1, Math.ceil(Math.max(24, textLength) / charsPerLine));
    return Math.min(safeMaxH, Math.max(params.noteHeight, 84 + lines * 17.5));
  };

  const clampY = (val: number, h: number) =>
    Math.max(topSafeOffset, Math.min(Math.max(topSafeOffset, viewportHeight - margin - h), val));
  const clampX = (val: number, w: number) =>
    Math.max(margin, Math.min(Math.max(margin, viewportWidth - margin - w), val));

  const onLeft = x + size / 2 <= viewportWidth * 0.5;
  const maxFullW = Math.max(180, Math.min(284, viewportWidth - margin * 2));
  const sideAvailW = onLeft
    ? Math.floor(viewportWidth - margin - (x + size + gap))
    : Math.floor(x - gap - margin);

  const candidates: Array<{
    placement: MascotBubblePlacement;
    cardX: number;
    cardY: number;
    width: number;
    height: number;
    bias: number;
  }> = [];

  if (sideAvailW >= 188) {
    const w = Math.min(maxFullW, sideAvailW);
    const h = estimateHeight(w);
    const cardX = onLeft ? x + size + gap : x - gap - w;
    // Align cleanly with Sugo's bottom edge when docked low, or centered beside Sugo
    const bottomAlignedY = clampY(y + size - h, h);
    const centerAlignedY = clampY(y + size * 0.5 - h / 2, h);
    candidates.push({ placement: onLeft ? 'right' : 'left', cardX, cardY: bottomAlignedY, width: w, height: h, bias: 0 });
    if (Math.abs(centerAlignedY - bottomAlignedY) > 10) {
      candidates.push({ placement: onLeft ? 'right' : 'left', cardX, cardY: centerAlignedY, width: w, height: h, bias: 8 });
    }
  }

  // Above / below spanning cleanly inside phone safe width
  const vW = Math.min(maxFullW, Math.max(200, viewportWidth - margin * 2));
  const vH = estimateHeight(vW);
  const vX = clampX(onLeft ? x : x + size - vW, vW);
  const aboveY = y - gap - vH;
  if (aboveY >= topSafeOffset) {
    candidates.push({ placement: 'above', cardX: vX, cardY: aboveY, width: vW, height: vH, bias: 26 });
  }
  const belowY = y + size + gap;
  if (belowY + vH <= viewportHeight - margin) {
    candidates.push({ placement: 'below', cardX: vX, cardY: belowY, width: vW, height: vH, bias: 34 });
  }

  let best: MascotSmartBubbleLayout | null = null;
  let bestScore = Number.POSITIVE_INFINITY;

  for (const c of candidates) {
    const rect: ViewportRect = {
      left: c.cardX,
      top: c.cardY,
      right: c.cardX + c.width,
      bottom: c.cardY + c.height,
    };
    let overlap = 0;
    for (const obs of obstacles) {
      overlap += computeRectOverlapArea(rect, obs);
    }
    const overflowPenalty =
      (Math.max(0, margin - rect.left) +
        Math.max(0, rect.right - (viewportWidth - margin)) +
        Math.max(0, topSafeOffset - rect.top) +
        Math.max(0, rect.bottom - (viewportHeight - margin))) *
      5000;
    const score = overflowPenalty + overlap * 16 + c.bias;
    if (score < bestScore) {
      bestScore = score;
      best = {
        placement: c.placement,
        offsetX: Math.round(c.cardX - x),
        offsetY: Math.round(c.cardY - y),
        maxWidth: Math.round(c.width),
        rect,
      };
    }
  }

  if (best) return best;

  const fallbackW = Math.min(maxFullW, Math.max(168, sideAvailW > 140 ? sideAvailW : viewportWidth - margin * 2));
  const fallbackH = estimateHeight(fallbackW);
  const fallbackX = clampX(onLeft ? x + size + gap : margin, fallbackW);
  const fallbackY = clampY(y + size - fallbackH, fallbackH);
  return {
    placement: onLeft ? 'right' : 'above',
    offsetX: Math.round(fallbackX - x),
    offsetY: Math.round(fallbackY - y),
    maxWidth: Math.round(fallbackW),
    rect: {
      left: fallbackX,
      top: fallbackY,
      right: fallbackX + fallbackW,
      bottom: fallbackY + fallbackH,
    },
  };
}

/**
 * Evaluates perimeter, vertical clearance bands around moving obstacles, and
 * edge columns whenever scrolling brings foreground content into Sugo's path,
 * returning the clearest position closest to the preferred spot.
 * On compact phone viewports, restricts Sugo cleanly to its curated dock spots.
 */
export function resolveClearMascotPosition(params: {
  preferred: MascotPosition;
  current: MascotPosition;
  viewportWidth: number;
  viewportHeight: number;
  size: number;
  obstacles: readonly ViewportRect[];
  includeNote?: boolean;
  noteWidth?: number;
  noteHeight?: number;
}): MascotPosition {
  const {
    preferred,
    current,
    viewportWidth,
    viewportHeight,
    size,
    obstacles,
    includeNote = true,
    noteWidth = viewportWidth < 640 ? 216 : 264,
    noteHeight = 88,
  } = params;

  if (isPhoneViewport(viewportWidth)) {
    return resolveNearestPhoneDockSpot({
      current,
      preferred,
      viewportWidth,
      viewportHeight,
      size,
      obstacles,
    });
  }

  const isTablet = viewportWidth <= 1024;
  const margin = isTablet ? 18 : 24;
  const topSafeOffset = isTablet ? 86 : 90;
  const clampedPref = clampMascotPosition(
    preferred.x,
    preferred.y,
    viewportWidth,
    viewportHeight,
    size,
    margin,
    topSafeOffset
  );

  if (!obstacles.length) {
    return clampedPref;
  }

  const noteEdgePad = includeNote ? Math.max(0, (noteHeight - size) / 2) + 6 : 0;

  const scoreCandidate = (pos: MascotPosition) => {
    const avatarOnly = buildAssemblyRect(
      pos.x,
      pos.y,
      size,
      viewportWidth,
      false,
      0,
      0
    );
    const bubbleRect = includeNote
      ? resolveSmartBubbleLayout({
          x: pos.x,
          y: pos.y,
          size,
          viewportWidth,
          viewportHeight,
          noteWidth,
          noteHeight,
          obstacles,
          topSafeOffset: 84,
        }).rect
      : avatarOnly;
    const assembly: ViewportRect = includeNote
      ? {
          left: Math.min(avatarOnly.left, bubbleRect.left),
          top: Math.min(avatarOnly.top, bubbleRect.top),
          right: Math.max(avatarOnly.right, bubbleRect.right),
          bottom: Math.max(avatarOnly.bottom, bubbleRect.bottom),
        }
      : avatarOnly;

    let overlapScore = 0;
    for (const obs of obstacles) {
      overlapScore += computeRectOverlapArea(avatarOnly, obs) * 4;
      if (includeNote) {
        overlapScore += computeRectOverlapArea(bubbleRect, obs);
      }
    }

    // Penalize any candidate whose open glass note overflows outside screen edges
    if (assembly.left < 8) {
      overlapScore += (8 - assembly.left) * 80;
    }
    if (assembly.right > viewportWidth - 8) {
      overlapScore += (assembly.right - (viewportWidth - 8)) * 80;
    }
    if (assembly.top < 84) {
      overlapScore += (84 - assembly.top) * 80;
    }
    if (assembly.bottom > viewportHeight - 8) {
      overlapScore += (assembly.bottom - (viewportHeight - 8)) * 80;
    }

    const distToPreferred = Math.hypot(
      pos.x - clampedPref.x,
      pos.y - clampedPref.y
    );
    const distToCurrent = Math.hypot(pos.x - current.x, pos.y - current.y);

    return overlapScore * 120 + distToPreferred * 0.9 + distToCurrent * 0.25;
  };

  // Fast exit if the preferred spot already has zero overlap and fits cleanly in viewport
  const zeroOverlapScore = Math.hypot(clampedPref.x - current.x, clampedPref.y - current.y) * 0.25;
  if (Math.abs(scoreCandidate(clampedPref) - zeroOverlapScore) < 0.05) {
    return clampedPref;
  }

  const seen = new Set<string>();
  const candidates: MascotPosition[] = [];
  const pushCandidate = (rx: number, ry: number) => {
    const c = clampMascotPosition(
      rx,
      ry,
      viewportWidth,
      viewportHeight,
      size,
      margin,
      topSafeOffset
    );
    const key = `${c.x},${c.y}`;
    if (!seen.has(key)) {
      seen.add(key);
      candidates.push(c);
    }
  };

  pushCandidate(clampedPref.x, clampedPref.y);

  const edgeXs = [
    margin,
    clampedPref.x,
    viewportWidth - size - margin,
  ];
  const sweepYs = [
    topSafeOffset,
    144,
    210,
    Math.round(viewportHeight * 0.36 - size / 2),
    Math.round(viewportHeight * 0.5 - size / 2),
    Math.round(viewportHeight * 0.64 - size / 2),
    viewportHeight - size - margin - noteEdgePad,
    viewportHeight - size - margin,
  ];

  // Dynamic clearance positions directly above, below, and centered in vertical gaps between obstacles
  const sortedObs = [...obstacles].sort((a, b) => a.top - b.top);
  for (let i = 0; i < sortedObs.length; i += 1) {
    const obs = sortedObs[i];
    const aboveY = obs.top - size - noteEdgePad - 10;
    const belowY = obs.bottom + noteEdgePad + 10;
    for (const ex of edgeXs) {
      pushCandidate(ex, aboveY);
      pushCandidate(ex, belowY);
    }
    if (i < sortedObs.length - 1) {
      const next = sortedObs[i + 1];
      const gap = next.top - obs.bottom;
      if (gap >= size + 8) {
        const midY = obs.bottom + (gap - size) / 2;
        for (const ex of edgeXs) {
          pushCandidate(ex, midY);
        }
      }
    }
    if (viewportWidth >= 768) {
      pushCandidate(obs.left - size - 14, clampedPref.y);
      pushCandidate(obs.right + 14, clampedPref.y);
      pushCandidate(obs.left - size - 14, obs.top);
      pushCandidate(obs.right + 14, obs.top);
    }
  }

  // Local radial sidesteps around preferred coordinate
  const radialOffsets = [
    [0, -96],
    [0, 96],
    [-112, 0],
    [112, 0],
    [-92, -92],
    [92, -92],
  ];
  for (const [ox, oy] of radialOffsets) {
    pushCandidate(clampedPref.x + ox, clampedPref.y + oy);
  }

  // Clean perimeter & band grid
  const xs =
    viewportWidth < 640
      ? [margin, viewportWidth - size - margin]
      : [
          margin,
          viewportWidth * 0.25 - size / 2,
          viewportWidth * 0.5 - size / 2,
          viewportWidth * 0.75 - size / 2,
          viewportWidth - size - margin,
        ];

  for (const cx of xs) {
    for (const cy of sweepYs) {
      pushCandidate(cx, cy);
    }
  }

  let best = candidates[0];
  let bestScore = scoreCandidate(best);

  for (let i = 1; i < candidates.length; i += 1) {
    const c = candidates[i];
    const score = scoreCandidate(c);
    if (score < bestScore) {
      bestScore = score;
      best = c;
    }
  }

  return best;
}

/**
 * Computes calm, non-overlapping default docking coordinates per section
 * before the user manually drags the mascot somewhere custom.
 */
export function resolveSectionDockPosition(
  section: WebsiteSectionId,
  viewportWidth: number,
  viewportHeight: number,
  size: number
): MascotPosition {
  if (isPhoneViewport(viewportWidth)) {
    const spots = getPhoneDockSpots(viewportWidth, viewportHeight, size);
    return spots[0];
  }

  const isTablet = viewportWidth <= 1024;
  const margin = isTablet ? 18 : 24;
  const topY = isTablet ? 86 : 90;
  const bottomY = Math.max(topY, viewportHeight - size - margin);
  const leftX = margin;
  const rightX = viewportWidth - size - margin;
  const centerX = Math.round((viewportWidth - size) / 2);

  let targetX: number;
  let targetY: number;

  switch (section) {
    case 'hero':
    case 'faq':
    case 'feedback':
      targetX = leftX;
      targetY = bottomY;
      break;
    case 'craft':
      targetX = leftX;
      targetY = topY;
      break;
    case 'showcase':
    case 'how-it-works':
    case 'brand-cards':
    case 'about':
    case 'hoarding':
      targetX = rightX;
      targetY = topY;
      break;
    default:
      targetX = leftX;
      targetY = bottomY;
      break;
  }

  return clampMascotPosition(
    targetX,
    targetY,
    viewportWidth,
    viewportHeight,
    size,
    margin,
    topY
  );
}

/**
 * Returns section-aware 1–2 word label and live guidance text as visitors
 * scroll through every section of the Mavo showcase.
 */
export function resolveMascotSectionGuide(
  section: WebsiteSectionId,
  context: {
    galleryStageIndex?: number;
    ledgerTabLabel?: string;
    drawerOpen?: boolean;
  } = {}
): MascotSectionGuide {
  if (context.drawerOpen) {
    return {
      section,
      kicker: 'Download',
      summary:
        'Scan the QR code on your Android phone, or tap Download Mavo APK right there.',
      extraTip: 'Copy link grabs the direct GitHub release URL in one tap.',
      mood: 'happy',
      gesture: 'point-right',
    };
  }

  const stageIdx = Math.max(0, Math.min(3, context.galleryStageIndex ?? 0));
  const remainingScrolls = 3 - stageIdx;
  const ledgerLabel = context.ledgerTabLabel ?? 'Sale';

  switch (section) {
    case 'hero':
      return {
        section,
        kicker: 'Overview',
        summary: 'Tap inside the phone preview or switch Phone and Tablet anytime.',
        extraTip: 'Drag me anywhere on the screen, or tap Download Mavo for the APK.',
        mood: 'calm',
        gesture: 'idle',
      };

    case 'showcase':
      return {
        section,
        kicker: `Gallery · ${stageIdx + 1}/4`,
        summary:
          remainingScrolls > 0
            ? `Gallery has 4 scrolls. Scroll ${remainingScrolls} more ${remainingScrolls === 1 ? 'time' : 'times'} to reach How it works.`
            : 'Screen 4 of 4. One more scroll moves down to How it works.',
        extraTip: 'You can also swipe left or right, or tap 01–04.',
        mood: 'focused',
        gesture: remainingScrolls > 0 ? 'point-right' : 'point-down',
      };

    case 'how-it-works':
      return {
        section,
        kicker: 'How It Works',
        summary: 'Four steps: install, bill simply, track offline, and export anytime.',
        extraTip: 'Scroll down to explore real-shop benchmarks.',
        mood: 'happy',
        gesture: 'point-down',
      };

    case 'craft':
      return {
        section,
        kicker: 'System Ledger',
        summary: `Viewing ${ledgerLabel}. Switch Sale, Purchase, Expense, and GST tabs.`,
        extraTip: 'Every rupee column stays aligned with exact GST totals.',
        mood: 'focused',
        gesture: 'point-up',
      };

    case 'brand-cards':
      return {
        section,
        kicker: 'Brand',
        summary:
          'Plain shop words, exact books, zero subscription walls. Built for Indian retail, wholesale, workshops, and services.',
        extraTip: 'Hover or press any poster card to tilt and inspect.',
        mood: 'calm',
        gesture: 'arms-open',
      };

    case 'about':
      return {
        section,
        kicker: 'About',
        summary:
          "Tap Owner's Declaration, Terms and Conditions, Privacy Policy, or Change Log in the list to open each document.",
        extraTip: 'Change Log shows only shipped releases with a quick close button.',
        mood: 'calm',
        gesture: 'point-down',
      };

    case 'faq':
      return {
        section,
        kicker: 'FAQs',
        summary: 'Tap any question for quick answers on pricing, offline data, and devices.',
        extraTip: 'Scroll down right below to send us a bug report or idea.',
        mood: 'focused',
        gesture: 'point-down',
      };

    case 'feedback':
      return {
        section,
        kicker: 'Feedback',
        summary: 'Found a bug, glitch, or have an idea? Share it here and hit Submit Report.',
        extraTip: 'Adding your email or mobile is optional for follow-ups.',
        mood: 'happy',
        gesture: 'point-up',
      };

    case 'hoarding':
      return {
        section,
        kicker: 'Mavo Books',
        summary:
          'That covers the whole tour: Change Log, Terms, Privacy, and billing built free at the core.',
        extraTip: 'Scroll back up or drag me anywhere while you explore.',
        mood: 'okay',
        gesture: 'idle',
      };
  }
}

/**
 * Cycles calmly through Mavo's counter-ready greetings.
 */
export function getNextMascotLine(currentIndex: number): {
  index: number;
  line: MascotLine;
} {
  const safeCurrent = Number.isFinite(currentIndex)
    ? Math.trunc(currentIndex)
    : 0;
  const nextIndex =
    ((safeCurrent + 1) % MAVO_MASCOT_LINES.length + MAVO_MASCOT_LINES.length) %
    MAVO_MASCOT_LINES.length;
  return {
    index: nextIndex,
    line: MAVO_MASCOT_LINES[nextIndex],
  };
}

/**
 * Strict Mavo colour tokens for Sugo across Light (Paper) and Dark (Obsidian) modes,
 * including translucent frosted glassmorphism variables for the floating card.
 */
export function resolveMascotPalette(theme: MascotTheme): MascotPalette {
  if (theme === 'dark') {
    return {
      shell: '#14171C',
      shellInner: '#1E2229',
      shellStroke: '#5E6673',
      face: '#F9F9F6',
      faceStroke: '#121212',
      ink: '#121212',
      eye: '#121212',
      pupilHighlight: '#FFFFFF',
      lime: '#A8F542',
      limeDeep: '#8CE025',
      ticketBg: '#FFFFFF',
      ticketStroke: '#121212',
      shadow: 'rgba(0, 0, 0, 0.44)',
      bubbleBg: 'rgba(18, 22, 26, 0.62)',
      bubbleBorder: 'rgba(255, 255, 255, 0.24)',
      bubbleHighlight: 'rgba(255, 255, 255, 0.2)',
      bubbleText: '#F5F7FA',
      bubbleMeta: '#A8F542',
    };
  }

  return {
    shell: '#121212',
    shellInner: '#1E2226',
    shellStroke: '#121212',
    face: '#F9F9F6',
    faceStroke: '#121212',
    ink: '#121212',
    eye: '#121212',
    pupilHighlight: '#FFFFFF',
    lime: '#A8F542',
    limeDeep: '#8CE025',
    ticketBg: '#FFFFFF',
    ticketStroke: '#121212',
    shadow: 'rgba(18, 18, 18, 0.18)',
    bubbleBg: 'rgba(255, 255, 255, 0.34)',
    bubbleBorder: 'rgba(255, 255, 255, 0.62)',
    bubbleHighlight: 'rgba(255, 255, 255, 0.72)',
    bubbleText: '#121212',
    bubbleMeta: '#325B06',
  };
}

export interface ScrollSpeedState {
  topVisitedAt: number | null;
  triggeredForRun: boolean;
  cooldownUntil: number;
}

export interface ScrollSpeedEvent {
  triggered: boolean;
  elapsedSeconds: number;
  kicker: string;
  text: string;
  mood: MascotMood;
  gesture: MascotGesture;
  emote: MascotEmote;
}

export function createScrollSpeedState(): ScrollSpeedState {
  return {
    topVisitedAt: null,
    triggeredForRun: false,
    cooldownUntil: 0,
  };
}

/**
 * Detects when a visitor blasts from near the top of the page to near the
 * bottom within a few seconds so Sugo can get playfully dizzy & mad on arrival.
 */
export function stepScrollSpeedState(
  state: ScrollSpeedState,
  params: {
    scrollY: number;
    maxScroll: number;
    viewportHeight: number;
    nowMs: number;
    maxSprintMs?: number;
    cooldownMs?: number;
    minDistancePx?: number;
  }
): { nextState: ScrollSpeedState; event: ScrollSpeedEvent | null } {
  const {
    scrollY,
    maxScroll,
    viewportHeight,
    nowMs,
    maxSprintMs = 6500,
    cooldownMs = 8000,
    minDistancePx = 1200,
  } = params;

  const topThreshold = Math.max(220, viewportHeight * 0.35);
  const bottomThreshold = Math.max(0, maxScroll - Math.max(220, viewportHeight * 0.3));

  if (maxScroll < minDistancePx) {
    return { nextState: state, event: null };
  }

  // Visiting the top starts (or resets) a fresh sprint timer.
  if (scrollY <= topThreshold) {
    return {
      nextState: {
        topVisitedAt: nowMs,
        triggeredForRun: false,
        cooldownUntil: state.cooldownUntil,
      },
      event: null,
    };
  }

  if (state.topVisitedAt === null) {
    return { nextState: state, event: null };
  }

  const elapsedMs = nowMs - state.topVisitedAt;
  if (elapsedMs > maxSprintMs) {
    return {
      nextState: {
        ...state,
        topVisitedAt: null,
      },
      event: null,
    };
  }

  if (
    !state.triggeredForRun &&
    nowMs >= state.cooldownUntil &&
    scrollY >= bottomThreshold &&
    elapsedMs >= 150
  ) {
    const elapsedSeconds = Math.max(1, Math.round(elapsedMs / 100) / 10);
    return {
      nextState: {
        topVisitedAt: null,
        triggeredForRun: true,
        cooldownUntil: nowMs + cooldownMs,
      },
      event: {
        triggered: true,
        elapsedSeconds,
        kicker: 'Whoa!',
        text: `Hey! You scrolled the whole website in ${elapsedSeconds}s?! Slow down, I just got dizzy!`,
        mood: 'angry',
        gesture: 'shrug',
        emote: 'angry',
      },
    };
  }

  return { nextState: state, event: null };
}

