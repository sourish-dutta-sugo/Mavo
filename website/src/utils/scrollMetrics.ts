export interface ScrollWheelInput {
  scrollY: number;
  scrollHeight: number;
  viewportHeight: number;
  trackHeight: number;
  minThumbHeight?: number;
}

export interface ScrollWheelMetrics {
  maxScroll: number;
  canScroll: boolean;
  progress: number;
  thumbHeight: number;
  usableTrack: number;
  thumbTop: number;
}

export interface ScrollPointerInput {
  pointerY: number;
  trackTop: number;
  trackHeight: number;
  thumbHeight: number;
  grabOffsetY: number;
  maxScroll: number;
}

function clamp(value: number, min: number, max: number): number {
  if (!Number.isFinite(value)) return min;
  return Math.min(max, Math.max(min, value));
}

/**
 * Pure proportional geometry calculation for the permanent right-side scroll wheel/bar.
 */
export function computeScrollWheelMetrics({
  scrollY,
  scrollHeight,
  viewportHeight,
  trackHeight,
  minThumbHeight = 44,
}: ScrollWheelInput): ScrollWheelMetrics {
  const safeViewport = Math.max(1, Number.isFinite(viewportHeight) ? viewportHeight : 1);
  const safeScrollHeight = Math.max(safeViewport, Number.isFinite(scrollHeight) ? scrollHeight : safeViewport);
  const safeTrackHeight = Math.max(0, Number.isFinite(trackHeight) ? trackHeight : 0);
  const maxScroll = Math.max(0, safeScrollHeight - safeViewport);
  const canScroll = maxScroll > 1 && safeTrackHeight > 0;

  if (!canScroll) {
    return {
      maxScroll: 0,
      canScroll: false,
      progress: 0,
      thumbHeight: safeTrackHeight,
      usableTrack: 0,
      thumbTop: 0,
    };
  }

  const progress = clamp(scrollY / maxScroll, 0, 1);
  const rawThumb = (safeViewport / safeScrollHeight) * safeTrackHeight;
  const effectiveMinThumb = Math.min(minThumbHeight, safeTrackHeight);
  const thumbHeight = Math.round(clamp(rawThumb, effectiveMinThumb, safeTrackHeight) * 10) / 10;
  const usableTrack = Math.max(0, safeTrackHeight - thumbHeight);
  const thumbTop = Math.round(progress * usableTrack * 10) / 10;

  return {
    maxScroll,
    canScroll: true,
    progress,
    thumbHeight,
    usableTrack,
    thumbTop,
  };
}

/**
 * Maps a vertical pointer position inside the scroll track to a clamped document scrollY target.
 */
export function computeScrollTargetFromPointer({
  pointerY,
  trackTop,
  trackHeight,
  thumbHeight,
  grabOffsetY,
  maxScroll,
}: ScrollPointerInput): number {
  const usableTrack = Math.max(0, trackHeight - thumbHeight);
  if (usableTrack <= 0 || maxScroll <= 0) return 0;

  const desiredThumbTop = pointerY - trackTop - grabOffsetY;
  const progress = clamp(desiredThumbTop / usableTrack, 0, 1);
  return Math.round(progress * maxScroll);
}

/**
 * Continuous rolling phase offset for the knurled tactile lines inside the scroll wheel thumb.
 */
export function computeKnurlOffsetPx(scrollY: number, pitchPx = 6): number {
  if (!Number.isFinite(scrollY) || pitchPx <= 0) return 0;
  const raw = -(scrollY * 0.25) % pitchPx;
  return Math.round(((raw + pitchPx) % pitchPx) * 10) / 10;
}
