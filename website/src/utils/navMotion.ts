export interface NavDownloadTransferState {
  /** Normalized scroll-linked transfer progress in [0, 1]. */
  progress: number;
  /** Smoothly eased progress (smoothstep) in [0, 1]. */
  eased: number;
  /** Visual opacity for the docked navbar download control in [0, 1]. */
  opacity: number;
  /** Subtle horizontal transfer offset in px toward the hero button origin. */
  offsetX: number;
  /** Subtle vertical transfer offset in px toward the hero button origin. */
  offsetY: number;
  /** Scale of the navbar download control during transfer. */
  scale: number;
  /** Subtle opacity reduction applied to the hero button as it hands off. */
  heroOpacity: number;
  /** Whether the navbar control should be keyboard-focusable and clickable. */
  interactive: boolean;
}

export const NAV_DOWNLOAD_START_BOTTOM = 240;
export const NAV_DOWNLOAD_END_BOTTOM = 30;
export const NAV_DOWNLOAD_INTERACTIVE_THRESHOLD = 0.55;

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

function smoothstep(t: number): number {
  const x = clamp(t, 0, 1);
  return x * x * (3 - 2 * x);
}

export function computeNavDownloadTransfer(params: {
  heroBottom: number;
  heroCenterX?: number;
  targetCenterX?: number;
  heroCenterY?: number;
  targetCenterY?: number;
  startBottom?: number;
  endBottom?: number;
  reducedMotion?: boolean;
}): NavDownloadTransferState {
  const {
    heroBottom,
    heroCenterX,
    targetCenterX,
    heroCenterY,
    targetCenterY,
    startBottom = NAV_DOWNLOAD_START_BOTTOM,
    endBottom = NAV_DOWNLOAD_END_BOTTOM,
    reducedMotion = false,
  } = params;

  const span = Math.max(1, startBottom - endBottom);
  const progress = clamp((startBottom - heroBottom) / span, 0, 1);
  const eased = smoothstep(progress);

  if (reducedMotion) {
    const visible = progress >= 0.5;
    return {
      progress: visible ? 1 : 0,
      eased: visible ? 1 : 0,
      opacity: visible ? 1 : 0,
      offsetX: 0,
      offsetY: 0,
      scale: 1,
      heroOpacity: 1,
      interactive: visible,
    };
  }

  // Glide smoothly straight up into the docked right-hand slot without crossing
  // over the navbar icons or frosted pill bar.
  const startOffsetY = 28;
  const remain = 1 - eased;

  const opacity = smoothstep(clamp((progress - 0.08) / 0.84, 0, 1));
  const scale = 0.86 + 0.14 * eased;
  const heroOpacity = 1 - 0.28 * smoothstep(clamp((progress - 0.15) / 0.85, 0, 1));

  return {
    progress,
    eased,
    opacity,
    offsetX: 0,
    offsetY: Number((startOffsetY * remain).toFixed(2)),
    scale: Number(scale.toFixed(4)),
    heroOpacity: Number(heroOpacity.toFixed(4)),
    interactive: eased >= NAV_DOWNLOAD_INTERACTIVE_THRESHOLD,
  };
}
