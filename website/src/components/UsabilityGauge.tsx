import { useEffect, useMemo, useRef, useState } from 'react';

export interface UsabilityGaugeProps {
  /** Indicative usability percentage (0–100). */
  value?: number;
  /** Label shown in the middle above the percentage. */
  brandLabel?: string;
}

const NOTCH_COUNT = 30;
const START_DEG = -205;
const END_DEG = 25;
const CX = 132;
const CY = 126;
const RADIUS = 94;
const NOTCH_W = 6.2;
const NOTCH_H = 17;
const NOTCH_RX = 2.2;

/**
 * Bklit UI–style Gauge with short notches and bold rounded corners.
 * Displays Mavo's Usability Rate Ratio (URR) with a clean percentage readout
 * in the middle and bold black notches against the brand Electric Lime card.
 */
export function UsabilityGaugeChart({
  value = 94,
  brandLabel = 'Mavo',
}: UsabilityGaugeProps) {
  const safeTarget = Math.max(0, Math.min(100, Math.round(value)));
  const wrapRef = useRef<HTMLDivElement | null>(null);
  const [displayPct, setDisplayPct] = useState<number>(safeTarget);
  const hasAnimatedRef = useRef<boolean>(false);

  const notches = useMemo(() => {
    const step = (END_DEG - START_DEG) / (NOTCH_COUNT - 1);
    return Array.from({ length: NOTCH_COUNT }, (_, idx) => {
      const deg = START_DEG + idx * step;
      const rad = (deg * Math.PI) / 180;
      const x = CX + Math.cos(rad) * RADIUS;
      const y = CY + Math.sin(rad) * RADIUS;
      const thresholdPct = ((idx + 1) / NOTCH_COUNT) * 100;
      return {
        idx,
        x,
        y,
        rotateDeg: deg + 90,
        thresholdPct,
      };
    });
  }, []);

  useEffect(() => {
    const el = wrapRef.current;
    if (!el || typeof window === 'undefined') return;

    const prefersReduced =
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false;
    if (prefersReduced) {
      setDisplayPct(safeTarget);
      return;
    }

    let rafId = 0;

    const runSweep = () => {
      if (hasAnimatedRef.current) return;
      hasAnimatedRef.current = true;
      const duration = 860;
      const start = performance.now();

      const tick = (now: number) => {
        const progress = Math.min(1, (now - start) / duration);
        // Smooth cubic ease-out so the final notches settle with weight
        const eased = 1 - Math.pow(1 - progress, 3);
        setDisplayPct(Math.round(eased * safeTarget));
        if (progress < 1) {
          rafId = window.requestAnimationFrame(tick);
        }
      };

      setDisplayPct(0);
      rafId = window.requestAnimationFrame(tick);
    };

    const io = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting) {
          runSweep();
          io.disconnect();
        }
      },
      { threshold: 0.25 },
    );
    io.observe(el);

    return () => {
      io.disconnect();
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [safeTarget]);

  const filledCount = Math.round((displayPct / 100) * NOTCH_COUNT);

  return (
    <div
      ref={wrapRef}
      className="bklit-gauge-wrap"
      role="img"
      aria-label={`${brandLabel} Usability Rate Ratio against all other competitors (calculated): ${safeTarget}%`}
    >
      <div className="bklit-gauge-stage">
        <svg
          viewBox="0 0 264 190"
          className="bklit-gauge-svg"
          aria-hidden="true"
        >
          {notches.map((notch) => {
            const isActive = notch.idx < filledCount;
            return (
              <rect
                key={notch.idx}
                x={notch.x - NOTCH_W / 2}
                y={notch.y - NOTCH_H / 2}
                width={NOTCH_W}
                height={NOTCH_H}
                rx={NOTCH_RX}
                ry={NOTCH_RX}
                transform={`rotate(${notch.rotateDeg.toFixed(2)} ${notch.x.toFixed(2)} ${notch.y.toFixed(2)})`}
                className={`bklit-gauge-notch${isActive ? ' is-active' : ''}`}
              />
            );
          })}
        </svg>

        <div className="bklit-gauge-center">
          <span className="bklit-gauge-brand">{brandLabel}</span>
          <span className="bklit-gauge-pct">{displayPct}%</span>
        </div>
      </div>

      <p className="bklit-gauge-caption">
        Usability Rate Ratio against all other competitors (calculated)
      </p>
    </div>
  );
}
