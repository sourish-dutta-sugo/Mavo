import { useEffect, useRef, useState } from 'react';
import {
  computeKnurlOffsetPx,
  computeScrollTargetFromPointer,
  computeScrollWheelMetrics,
} from '../utils/scrollMetrics';

export interface RightScrollWheelProps {
  /** Scroll controller synced with Lenis when active */
  onScrollTo: (targetY: number, immediate: boolean) => void;
  /** Disables drag interaction when backdrop overlays lock page scroll */
  locked?: boolean;
  /** Optional section IDs to render faint proportional notch markers along the track */
  sectionIds?: readonly string[];
}

/**
 * Permanent, always-visible Mavo right-side scroll wheel / scrollbar rail.
 * Renders consistently across phone, tablet, and desktop with zero auto-hide,
 * continuous rolling knurl wheel phase, direct pointer dragging, and track jumping.
 */
export function RightScrollWheel({
  onScrollTo,
  locked = false,
  sectionIds = [],
}: RightScrollWheelProps) {
  const trackRef = useRef<HTMLDivElement | null>(null);
  const thumbRef = useRef<HTMLDivElement | null>(null);
  const fillRef = useRef<HTMLDivElement | null>(null);
  const knurlRef = useRef<HTMLSpanElement | null>(null);
  const dragStateRef = useRef<{
    pointerId: number;
    grabOffsetY: number;
    trackTop: number;
    trackHeight: number;
    thumbHeight: number;
    maxScroll: number;
  } | null>(null);

  const [dragging, setDragging] = useState<boolean>(false);
  const [sectionTicks, setSectionTicks] = useState<number[]>([]);

  useEffect(() => {
    const syncThumb = () => {
      const track = trackRef.current;
      const thumb = thumbRef.current;
      const fill = fillRef.current;
      const knurl = knurlRef.current;
      if (!track || !thumb) return;

      const trackHeight = track.clientHeight;
      const viewportHeight = window.innerHeight;
      const scrollHeight = Math.max(
        document.documentElement.scrollHeight,
        document.body.scrollHeight,
        viewportHeight
      );
      const minThumbHeight = window.innerWidth < 600 ? 42 : 48;

      const metrics = computeScrollWheelMetrics({
        scrollY: window.scrollY,
        scrollHeight,
        viewportHeight,
        trackHeight,
        minThumbHeight,
      });

      thumb.style.height = `${metrics.thumbHeight}px`;
      thumb.style.transform = `translate3d(0, ${metrics.thumbTop}px, 0)`;

      if (fill) {
        fill.style.height = `${metrics.thumbTop + metrics.thumbHeight * 0.5}px`;
      }

      if (knurl) {
        const phase = computeKnurlOffsetPx(window.scrollY, 6);
        knurl.style.backgroundPositionY = `${phase}px`;
      }

      track.setAttribute(
        'aria-valuenow',
        `${Math.round(metrics.progress * 100)}`
      );
    };

    const syncTicks = () => {
      if (!sectionIds.length) {
        setSectionTicks([]);
        return;
      }
      const viewportHeight = window.innerHeight;
      const scrollHeight = Math.max(
        document.documentElement.scrollHeight,
        document.body.scrollHeight,
        viewportHeight
      );
      const maxScroll = Math.max(1, scrollHeight - viewportHeight);
      const ratios: number[] = [];

      for (const id of sectionIds) {
        const el = document.getElementById(id);
        if (!el) continue;
        const absTop = el.getBoundingClientRect().top + window.scrollY;
        const ratio = Math.min(0.98, Math.max(0.02, absTop / maxScroll));
        if (ratios.every((prev) => Math.abs(prev - ratio) > 0.035)) {
          ratios.push(ratio);
        }
      }
      setSectionTicks(ratios);
    };

    syncThumb();
    syncTicks();

    let rafId = 0;
    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        rafId = 0;
        syncThumb();
      });
    };

    const onResize = () => {
      syncThumb();
      syncTicks();
    };

    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onResize, { passive: true });

    const ro =
      typeof ResizeObserver !== 'undefined'
        ? new ResizeObserver(() => {
            syncThumb();
            syncTicks();
          })
        : null;
    ro?.observe(document.documentElement);
    ro?.observe(document.body);

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onResize);
      ro?.disconnect();
    };
  }, [sectionIds]);

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (locked || e.button > 0) return;
    const track = trackRef.current;
    const thumb = thumbRef.current;
    if (!track || !thumb) return;

    const trackRect = track.getBoundingClientRect();
    const thumbRect = thumb.getBoundingClientRect();
    const viewportHeight = window.innerHeight;
    const scrollHeight = Math.max(
      document.documentElement.scrollHeight,
      document.body.scrollHeight,
      viewportHeight
    );
    const minThumbHeight = window.innerWidth < 600 ? 42 : 48;
    const metrics = computeScrollWheelMetrics({
      scrollY: window.scrollY,
      scrollHeight,
      viewportHeight,
      trackHeight: trackRect.height,
      minThumbHeight,
    });
    if (!metrics.canScroll) return;

    const hitThumb =
      e.clientY >= thumbRect.top - 4 && e.clientY <= thumbRect.bottom + 4;
    const grabOffsetY = hitThumb
      ? e.clientY - thumbRect.top
      : metrics.thumbHeight / 2;

    dragStateRef.current = {
      pointerId: e.pointerId,
      grabOffsetY,
      trackTop: trackRect.top,
      trackHeight: trackRect.height,
      thumbHeight: metrics.thumbHeight,
      maxScroll: metrics.maxScroll,
    };

    setDragging(true);
    track.setPointerCapture(e.pointerId);

    if (!hitThumb) {
      const targetY = computeScrollTargetFromPointer({
        pointerY: e.clientY,
        trackTop: trackRect.top,
        trackHeight: trackRect.height,
        thumbHeight: metrics.thumbHeight,
        grabOffsetY,
        maxScroll: metrics.maxScroll,
      });
      const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
      onScrollTo(targetY, reduced);
    }

    e.preventDefault();
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const drag = dragStateRef.current;
    if (!drag || drag.pointerId !== e.pointerId) return;

    const targetY = computeScrollTargetFromPointer({
      pointerY: e.clientY,
      trackTop: drag.trackTop,
      trackHeight: drag.trackHeight,
      thumbHeight: drag.thumbHeight,
      grabOffsetY: drag.grabOffsetY,
      maxScroll: drag.maxScroll,
    });
    onScrollTo(targetY, true);
  };

  const finishDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    const drag = dragStateRef.current;
    if (!drag || drag.pointerId !== e.pointerId) return;
    dragStateRef.current = null;
    setDragging(false);
    try {
      trackRef.current?.releasePointerCapture(e.pointerId);
    } catch {
      // Ignore if capture already released
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLDivElement>) => {
    if (locked) return;
    const viewport = window.innerHeight;
    const maxScroll = Math.max(
      0,
      Math.max(document.documentElement.scrollHeight, document.body.scrollHeight) -
        viewport
    );
    let nextY: number | null = null;
    if (e.key === 'ArrowDown') nextY = Math.min(maxScroll, window.scrollY + 80);
    else if (e.key === 'ArrowUp') nextY = Math.max(0, window.scrollY - 80);
    else if (e.key === 'PageDown') nextY = Math.min(maxScroll, window.scrollY + viewport * 0.85);
    else if (e.key === 'PageUp') nextY = Math.max(0, window.scrollY - viewport * 0.85);
    else if (e.key === 'Home') nextY = 0;
    else if (e.key === 'End') nextY = maxScroll;

    if (nextY !== null) {
      e.preventDefault();
      onScrollTo(nextY, false);
    }
  };

  return (
    <aside
      className={`right-scroll-rail${dragging ? ' is-dragging' : ''}${locked ? ' is-locked' : ''}`}
      aria-label="Page scroll wheel"
    >
      <div
        ref={trackRef}
        className="right-scroll-track"
        role="scrollbar"
        aria-controls="main-content"
        aria-orientation="vertical"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={0}
        tabIndex={0}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={finishDrag}
        onPointerCancel={finishDrag}
        onKeyDown={handleKeyDown}
      >
        <div className="right-scroll-groove" aria-hidden="true">
          {sectionTicks.map((ratio, idx) => (
            <span
              key={`scroll-tick-${idx}`}
              className="right-scroll-tick"
              style={{ top: `${Math.round(ratio * 1000) / 10}%` }}
            />
          ))}
        </div>
        <div ref={fillRef} className="right-scroll-fill" aria-hidden="true" />
        <div ref={thumbRef} className="right-scroll-thumb" aria-hidden="true">
          <span ref={knurlRef} className="right-scroll-knurl" />
        </div>
      </div>
    </aside>
  );
}
