import { useLayoutEffect, useRef, type RefObject } from 'react';

export interface SlidingTabPillProps {
  /** Ref to the parent tablist / radiogroup container */
  containerRef: RefObject<HTMLElement | null>;
  /** Changes whenever the active tab changes */
  activeKey: string | number;
  /** Selector matching the currently active tab element inside containerRef */
  activeSelector?: string;
  /** Visual class for styling the pill track surface */
  className?: string;
}

export interface PillMetrics {
  left: number;
  top: number;
  width: number;
  height: number;
}

/**
 * Pure geometry calculation for the sliding tab pill (relative to container padding box).
 */
export function computePillMetrics(
  containerRect: { left: number; top: number },
  tabRect: { left: number; top: number; width: number; height: number }
): PillMetrics {
  return {
    left: Math.round((tabRect.left - containerRect.left) * 10) / 10,
    top: Math.round((tabRect.top - containerRect.top) * 10) / 10,
    width: Math.round(tabRect.width * 10) / 10,
    height: Math.round(tabRect.height * 10) / 10,
  };
}

/**
 * Transitions.dev "Tabs sliding" indicator pill.
 * Writes transform/width directly without transition on first paint and resize
 * (suspends transition -> forced reflow -> restores) so the pill never flies in
 * from translateX(0) / width: 0 on load.
 */
export function SlidingTabPill({
  containerRef,
  activeKey,
  activeSelector = '.is-active, [aria-selected="true"], [aria-checked="true"]',
  className = '',
}: SlidingTabPillProps) {
  const pillRef = useRef<HTMLSpanElement | null>(null);
  const initializedRef = useRef<boolean>(false);

  useLayoutEffect(() => {
    const pill = pillRef.current;
    const container = pill?.parentElement ?? containerRef.current;
    if (!container || !pill) return;

    let cancelled = false;
    let rafId = 0;

    const place = (instant: boolean) => {
      if (cancelled) return;
      const activeEl = container.querySelector<HTMLElement>(activeSelector);
      if (!activeEl) {
        pill.style.opacity = '0';
        return;
      }

      let metrics: PillMetrics;
      if (
        activeEl.offsetParent === container &&
        activeEl.offsetWidth > 0 &&
        activeEl.offsetHeight > 0
      ) {
        metrics = {
          left: activeEl.offsetLeft,
          top: activeEl.offsetTop,
          width: activeEl.offsetWidth,
          height: activeEl.offsetHeight,
        };
      } else {
        const cRect = container.getBoundingClientRect();
        const tRect = activeEl.getBoundingClientRect();
        if (tRect.width <= 0 || tRect.height <= 0) {
          if (!rafId) {
            rafId = window.requestAnimationFrame(() => {
              rafId = 0;
              place(true);
            });
          }
          return;
        }
        metrics = computePillMetrics(cRect, tRect);
      }

      const { left, top, width, height } = metrics;

      if (instant) {
        const prevTransition = pill.style.transition;
        pill.style.transition = 'none';
        pill.style.width = `${width}px`;
        pill.style.height = `${height}px`;
        pill.style.transform = `translate3d(${left}px, ${top}px, 0)`;
        pill.style.opacity = '1';
        void pill.offsetWidth;
        pill.style.transition = prevTransition;
      } else {
        pill.style.width = `${width}px`;
        pill.style.height = `${height}px`;
        pill.style.transform = `translate3d(${left}px, ${top}px, 0)`;
        pill.style.opacity = '1';
      }
    };

    place(!initializedRef.current);
    initializedRef.current = true;

    const onResize = () => place(true);
    window.addEventListener('resize', onResize);

    const ro =
      typeof ResizeObserver !== 'undefined'
        ? new ResizeObserver(() => place(true))
        : null;
    ro?.observe(container);

    if (typeof document !== 'undefined' && document.fonts?.ready) {
      document.fonts.ready.then(() => place(true)).catch(() => {});
    }

    return () => {
      cancelled = true;
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', onResize);
      ro?.disconnect();
    };
  }, [activeKey, activeSelector, containerRef]);

  return (
    <span
      ref={pillRef}
      className={`t-tabs-pill${className ? ` ${className}` : ''}`}
      aria-hidden="true"
    />
  );
}
