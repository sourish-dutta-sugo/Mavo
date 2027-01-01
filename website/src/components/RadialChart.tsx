import { useEffect, useRef, useState } from 'react';

export interface MightRingDatum {
  id: 'idea' | 'real-life' | 'audience' | 'traction';
  label: string;
  /** Indicative percentage (0–100) comparing idea upside against realistic traction. */
  value: number;
  meaning: string;
  color: string;
  readoutColor: string;
  trackColor: string;
  radius: number;
}

/**
 * Sample calculated Idea vs Real Audience metrics for Mavo on Card 2 (Might.).
 * Strictly derived from Mavo's 3-color brand palette: lime green, white, and black glass.
 */
export const MIGHT_RADIAL_DATA: MightRingDatum[] = [
  {
    id: 'idea',
    label: 'Idea Potential',
    value: 91,
    meaning: 'Brand upside vs rivals',
    color: '#A8F542',
    readoutColor: '#A8F542',
    trackColor: '#25282D',
    radius: 120,
  },
  {
    id: 'real-life',
    label: 'Real-Life Fit',
    value: 84,
    meaning: 'Daily offline shop use',
    color: '#5A9E0E',
    readoutColor: '#79C91B',
    trackColor: '#25282D',
    radius: 104,
  },
  {
    id: 'audience',
    label: 'Real Audience',
    value: 58,
    meaning: 'Achievable adoption odds',
    color: '#FFFFFF',
    readoutColor: '#FFFFFF',
    trackColor: '#25282D',
    radius: 88,
  },
  {
    id: 'traction',
    label: 'Early Traction',
    value: 42,
    meaning: 'Proven vs projected gap',
    color: '#8D95A0',
    readoutColor: '#CBD2DC',
    trackColor: '#212429',
    radius: 72,
  },
];

const CX = 150;
const CY = 152;
const STROKE_W = 10;
const DIGITS = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9] as const;

function describeTopSemicircle(cx: number, cy: number, r: number): string {
  // Left point (180deg) -> top arch -> Right point (0deg)
  return `M ${(cx - r).toFixed(2)} ${cy.toFixed(2)} A ${r.toFixed(2)} ${r.toFixed(2)} 0 0 1 ${(cx + r).toFixed(2)} ${cy.toFixed(2)}`;
}

interface RollingPercentageProps {
  value: number;
  color: string;
}

/**
 * Odometer-style rolling number ticker. Each digit column translates vertically
 * so transitions between percentages roll smoothly instead of jumping.
 */
function RollingPercentage({ value, color }: RollingPercentageProps) {
  const clamped = Math.max(0, Math.min(100, Math.round(value)));
  const chars = String(clamped).padStart(2, '0').split('');

  return (
    <span
      className="bklit-radial-value"
      style={{ color }}
      aria-label={`${clamped}%`}
    >
      <span className="bklit-roll-digits" aria-hidden="true">
        {chars.map((char, idx) => {
          const digit = Number(char);
          // Key by slot position from the right so 91 -> 58 -> 42 rolls in place
          const slotKey = chars.length - 1 - idx;
          return (
            <span key={slotKey} className="bklit-roll-col">
              <span
                className="bklit-roll-strip"
                style={{
                  transform: `translate3d(0, -${digit * 10}%, 0)`,
                  transitionDelay: `${idx * 45}ms`,
                }}
              >
                {DIGITS.map((d) => (
                  <span key={d} className="bklit-roll-cell">
                    {d}
                  </span>
                ))}
              </span>
            </span>
          );
        })}
      </span>
      <span className="bklit-roll-pct" aria-hidden="true">
        %
      </span>
    </span>
  );
}

/**
 * Bklit UI–style Semicircle Stacked Rings Radial Chart (transparent background).
 * Compares Mavo's brand/idea upside against realistic audience adoption odds.
 */
export function MightRadialChart() {
  const wrapRef = useRef<HTMLDivElement | null>(null);
  const [activeId, setActiveId] = useState<MightRingDatum['id']>('idea');
  const [entered, setEntered] = useState<boolean>(false);
  const hasAnimatedRef = useRef<boolean>(false);

  useEffect(() => {
    if (entered) return;
    const el = wrapRef.current;
    if (!el || typeof window === 'undefined') return;

    const prefersReduced =
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false;
    if (prefersReduced) {
      setEntered(true);
      return;
    }

    let raf1 = 0;
    let raf2 = 0;
    let triggered = false;
    let io: IntersectionObserver | null = null;

    const cleanupListeners = () => {
      io?.disconnect();
      io = null;
      window.removeEventListener('scroll', checkVisible);
      window.removeEventListener('resize', checkVisible);
    };

    const triggerEnter = () => {
      if (triggered || hasAnimatedRef.current) return;
      triggered = true;
      hasAnimatedRef.current = true;
      cleanupListeners();
      raf1 = window.requestAnimationFrame(() => {
        raf2 = window.requestAnimationFrame(() => setEntered(true));
      });
    };

    const checkVisible = () => {
      const rect = el.getBoundingClientRect();
      if (rect.top < window.innerHeight * 0.96 && rect.bottom > 0) {
        triggerEnter();
      }
    };

    // Immediate check on mount (handles reloads already scrolled to the section)
    checkVisible();

    if (!triggered) {
      io = new IntersectionObserver(
        (entries) => {
          if (entries.some((entry) => entry.isIntersecting)) {
            triggerEnter();
          }
        },
        { threshold: 0.01 },
      );
      io.observe(el);
      window.addEventListener('scroll', checkVisible, { passive: true });
      window.addEventListener('resize', checkVisible, { passive: true });
    }

    return () => {
      cleanupListeners();
      if (raf1) window.cancelAnimationFrame(raf1);
      if (raf2) window.cancelAnimationFrame(raf2);
      // Allow React Strict Mode's simulated remount to re-run entry cleanly
      if (!entered) {
        hasAnimatedRef.current = false;
      }
    };
  }, [entered]);

  const activeItem =
    MIGHT_RADIAL_DATA.find((d) => d.id === activeId) ?? MIGHT_RADIAL_DATA[0];
  const displayedValue = entered ? activeItem.value : 0;

  return (
    <div
      ref={wrapRef}
      className="bklit-radial-wrap"
      aria-label="Semicircle stacked rings radial chart comparing Mavo idea potential and real audience"
    >
      <div className="bklit-radial-stage">
        <div className="bklit-radial-arch">
          <svg
            viewBox="24 26 252 132"
            className="bklit-radial-svg"
            role="img"
            aria-label={`Active ring: ${activeItem.label} at ${activeItem.value} percent, ${activeItem.meaning}`}
          >
            {MIGHT_RADIAL_DATA.map((ring) => {
              const isActive = ring.id === activeId;
              const arcLength = Math.PI * ring.radius;
              const fillRatio = entered ? ring.value / 100 : 0;
              const dashOffset = arcLength * (1 - fillRatio);
              const pathD = describeTopSemicircle(CX, CY, ring.radius);

              return (
                <g
                  key={ring.id}
                  className={`bklit-radial-ring${isActive ? ' is-active' : ' is-dim'}`}
                  onMouseEnter={() => setActiveId(ring.id)}
                  onClick={() => setActiveId(ring.id)}
                  onFocus={() => setActiveId(ring.id)}
                  tabIndex={0}
                  role="button"
                  aria-label={`${ring.label}: ${ring.value}%, ${ring.meaning}`}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      setActiveId(ring.id);
                    }
                  }}
                >
                  {/* Invisible wider hit zone so hovering thin rings feels effortless */}
                  <path
                    d={pathD}
                    fill="none"
                    stroke="transparent"
                    strokeWidth={STROKE_W + 6}
                    strokeLinecap="round"
                  />
                  {/* Muted semicircular track */}
                  <path
                    d={pathD}
                    fill="none"
                    stroke={ring.trackColor}
                    strokeWidth={STROKE_W}
                    strokeLinecap="round"
                  />
                  {/* Value arc */}
                  <path
                    d={pathD}
                    fill="none"
                    stroke={ring.color}
                    strokeWidth={STROKE_W}
                    strokeLinecap="round"
                    strokeDasharray={arcLength}
                    strokeDashoffset={dashOffset}
                    className="bklit-radial-arc"
                  />
                </g>
              );
            })}
          </svg>

          <div className="bklit-radial-center" aria-live="polite">
            <RollingPercentage value={displayedValue} color={activeItem.readoutColor} />
            <span className="bklit-radial-label">{activeItem.label}</span>
          </div>
        </div>

        <p className="bklit-radial-meaning">{activeItem.meaning}</p>
      </div>

      <div className="bklit-radial-legend" role="group" aria-label="Ring breakdown">
        {MIGHT_RADIAL_DATA.map((ring) => {
          const isActive = ring.id === activeId;
          return (
            <button
              key={ring.id}
              type="button"
              className={`bklit-radial-legend-btn${isActive ? ' is-active' : ''}`}
              onMouseEnter={() => setActiveId(ring.id)}
              onFocus={() => setActiveId(ring.id)}
              onClick={() => setActiveId(ring.id)}
              aria-pressed={isActive}
            >
              <span
                className={`bklit-radial-dot${ring.id === 'traction' ? ' is-frosted' : ''}`}
                style={{ backgroundColor: ring.color }}
                aria-hidden="true"
              />
              <span className="bklit-radial-legend-name">{ring.label}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
