import { useEffect, useMemo, useRef, useState } from 'react';

export interface RadarAxis {
  id: 'growth' | 'compete' | 'real-deal' | 'speed' | 'value';
  label: string;
  detail: string;
}

export interface RadarSeries {
  id: 'mavo' | 'smb' | 'legacy';
  label: string;
  /** Indicative real-world calculated scores (0–100) aligned to RADAR_AXES. */
  values: [number, number, number, number, number];
  /** Distinct, high-contrast outline color for each comparison polygon. */
  stroke: string;
  strokeWidth: number;
}

/**
 * 5 real-world evaluation corners for Card 1 (Actual Datas.).
 * Sample calculated benchmarks — swap with live production telemetry when ready.
 */
export const RADAR_AXES: RadarAxis[] = [
  { id: 'growth', label: 'Growth', detail: 'Word-of-mouth & merchant adoption upside' },
  { id: 'compete', label: 'Compete', detail: 'Feature edge over rival billing apps' },
  { id: 'real-deal', label: 'Real Deal', detail: 'True offline counter reliability' },
  { id: 'speed', label: 'Speed', detail: 'Daily bill & voucher entry speed' },
  { id: 'value', label: 'Value', detail: 'Free core vs paid subscription lock-in' },
];

export const RADAR_SERIES: RadarSeries[] = [
  {
    id: 'mavo',
    label: 'Mavo',
    values: [86, 91, 95, 90, 96],
    stroke: '#121212',
    strokeWidth: 2.6,
  },
  {
    id: 'smb',
    label: 'SMB Apps',
    values: [72, 66, 54, 70, 50],
    stroke: '#1E40AF',
    strokeWidth: 2.1,
  },
  {
    id: 'legacy',
    label: 'Legacy',
    values: [48, 60, 82, 56, 38],
    stroke: '#B91C1C',
    strokeWidth: 1.9,
  },
];

const CX = 150;
const CY = 138;
const MAX_R = 104;
const RINGS = [0.25, 0.5, 0.75, 1.0] as const;

function polarPoint(angleDeg: number, radius: number): { x: number; y: number } {
  const rad = (angleDeg * Math.PI) / 180;
  return {
    x: CX + Math.cos(rad) * radius,
    y: CY + Math.sin(rad) * radius,
  };
}

function pointsAttr(pts: Array<{ x: number; y: number }>): string {
  return pts.map((p) => `${p.x.toFixed(2)},${p.y.toFixed(2)}`).join(' ');
}

function axisAngle(idx: number): number {
  // Start straight up (-90 deg) and move clockwise around all 5 corners
  return -90 + idx * (360 / RADAR_AXES.length);
}

type RadarSelection =
  | { type: 'series'; id: RadarSeries['id'] }
  | { type: 'axis'; idx: number }
  | null;

function isSameSelection(a: RadarSelection, b: RadarSelection): boolean {
  if (!a || !b || a.type !== b.type) return false;
  if (a.type === 'series' && b.type === 'series') return a.id === b.id;
  if (a.type === 'axis' && b.type === 'axis') return a.idx === b.idx;
  return false;
}

/**
 * Bklit UI–style Radar Chart — Minimal.
 * Fills maximum area directly on Card 1 (no nested inner card, no interior fills).
 * Every comparison series and hover highlight uses crisp, distinct outline colors.
 */
export function ActualDataRadarChart() {
  const wrapRef = useRef<HTMLDivElement | null>(null);
  const [entered, setEntered] = useState<boolean>(false);
  const [hoveredSelection, setHoveredSelection] = useState<RadarSelection>(null);
  const [pinnedSelection, setPinnedSelection] = useState<RadarSelection>(null);
  const hasAnimatedRef = useRef<boolean>(false);

  const effectiveSelection = hoveredSelection ?? pinnedSelection;
  const activeSeriesId = effectiveSelection?.type === 'series' ? effectiveSelection.id : null;
  const activeAxisIdx = effectiveSelection?.type === 'axis' ? effectiveSelection.idx : null;

  const togglePin = (target: Exclude<RadarSelection, null>) => {
    setHoveredSelection(null);
    setPinnedSelection((prev) => (isSameSelection(prev, target) ? null : target));
  };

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

    const cleanup = () => {
      io?.disconnect();
      io = null;
      window.removeEventListener('scroll', checkVisible);
      window.removeEventListener('resize', checkVisible);
    };

    const trigger = () => {
      if (triggered || hasAnimatedRef.current) return;
      triggered = true;
      hasAnimatedRef.current = true;
      cleanup();
      raf1 = window.requestAnimationFrame(() => {
        raf2 = window.requestAnimationFrame(() => setEntered(true));
      });
    };

    const checkVisible = () => {
      const rect = el.getBoundingClientRect();
      if (rect.top < window.innerHeight * 0.96 && rect.bottom > 0) {
        trigger();
      }
    };

    checkVisible();
    if (!triggered) {
      io = new IntersectionObserver(
        (entries) => {
          if (entries.some((e) => e.isIntersecting)) trigger();
        },
        { threshold: 0.05 },
      );
      io.observe(el);
      window.addEventListener('scroll', checkVisible, { passive: true });
      window.addEventListener('resize', checkVisible, { passive: true });
    }

    return () => {
      cleanup();
      if (raf1) window.cancelAnimationFrame(raf1);
      if (raf2) window.cancelAnimationFrame(raf2);
      if (!entered) hasAnimatedRef.current = false;
    };
  }, [entered]);

  const geometry = useMemo(() => {
    const rings = RINGS.map((ratio) =>
      pointsAttr(RADAR_AXES.map((_, idx) => polarPoint(axisAngle(idx), MAX_R * ratio))),
    );

    const spokes = RADAR_AXES.map((axis, idx) => {
      const angle = axisAngle(idx);
      const outer = polarPoint(angle, MAX_R);
      // Place labels snugly outside each vertex so the pentagon fills maximum card width
      const labelCoords: Record<number, { x: number; y: number }> = {
        0: { x: CX, y: outer.y - 11 }, // Growth (top center)
        1: { x: outer.x + 12, y: outer.y - 10 }, // Compete (upper-right shoulder)
        2: { x: outer.x + 10, y: outer.y + 16 }, // Real Deal (lower-right)
        3: { x: outer.x - 10, y: outer.y + 16 }, // Speed (lower-left)
        4: { x: outer.x - 12, y: outer.y - 10 }, // Value (upper-left shoulder)
      };
      const { x: labelX, y: labelY } = labelCoords[idx] ?? { x: CX, y: outer.y };

      return { axis, idx, outer, labelX, labelY };
    });

    const seriesPolys = RADAR_SERIES.map((series) => {
      const pts = series.values.map((val, idx) =>
        polarPoint(axisAngle(idx), MAX_R * (Math.max(0, Math.min(100, val)) / 100)),
      );
      return { series, pts, pointsStr: pointsAttr(pts) };
    });

    return { rings, spokes, seriesPolys };
  }, []);

  const readoutText = useMemo(() => {
    if (activeAxisIdx !== null) {
      const axis = RADAR_AXES[activeAxisIdx];
      const [mavoVal, smbVal, legacyVal] = RADAR_SERIES.map((s) => s.values[activeAxisIdx]);
      return `${axis.label}: Mavo ${mavoVal} · SMB ${smbVal} · Legacy ${legacyVal}`;
    }
    if (activeSeriesId !== null) {
      const s = RADAR_SERIES.find((item) => item.id === activeSeriesId);
      if (s) {
        const avg = Math.round(s.values.reduce((sum, v) => sum + v, 0) / s.values.length);
        return `${s.label}: Avg ${avg}/100 real-world score`;
      }
    }
    return 'Real-world comparison · sample dataset';
  }, [activeAxisIdx, activeSeriesId]);

  return (
    <div
      ref={wrapRef}
      className="bklit-radar-wrap"
      aria-label="Minimal five-axis radar chart comparing Mavo real-world metrics against SMB apps and legacy software"
      onMouseLeave={() => setHoveredSelection(null)}
      onClick={() => {
        if (pinnedSelection !== null) setPinnedSelection(null);
        if (hoveredSelection !== null) setHoveredSelection(null);
      }}
    >
      <p className="bklit-radar-note" aria-live="polite">
        {readoutText}
      </p>

      <div className="bklit-radar-stage">
        <svg
          viewBox="6 8 288 238"
          className="bklit-radar-svg"
          role="img"
          aria-label="Radar chart outlines comparing Mavo, SMB Apps, and Legacy across Growth, Compete, Real Deal, Speed, and Value"
        >
          {/* Minimal concentric pentagon web */}
          {geometry.rings.map((pts, i) => (
            <polygon
              key={i}
              points={pts}
              fill="none"
              className={`bklit-radar-grid${i === geometry.rings.length - 1 ? ' is-outer' : ''}`}
            />
          ))}

          {/* Radial axis spokes */}
          {geometry.spokes.map(({ axis, idx, outer }) => {
            const isHighlighted = activeAxisIdx === idx;
            return (
              <line
                key={axis.id}
                x1={CX}
                y1={CY}
                x2={outer.x}
                y2={outer.y}
                className={`bklit-radar-spoke${isHighlighted ? ' is-active' : ''}`}
              />
            );
          })}

          {/* Outline-only series polygons (strictly fill="none", distinct colors) */}
          {geometry.seriesPolys.map(({ series, pts, pointsStr }, sIdx) => {
            const isDim = activeSeriesId !== null && activeSeriesId !== series.id;
            const isActive = activeSeriesId === series.id;
            const scaleVal = entered ? 1 : 0.78;
            const target: Exclude<RadarSelection, null> = { type: 'series', id: series.id };

            return (
              <g
                key={series.id}
                className={`bklit-radar-series${isDim ? ' is-dim' : ''}${isActive ? ' is-active' : ''}`}
                style={{
                  transform: `scale(${scaleVal})`,
                  transformOrigin: `${CX}px ${CY}px`,
                  opacity: !entered ? 0 : isDim ? 0.22 : 1,
                  transitionDelay: `${sIdx * 45}ms`,
                }}
                onMouseEnter={() => setHoveredSelection(target)}
                onMouseLeave={() =>
                  setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
                }
                onClick={(e) => {
                  e.stopPropagation();
                  togglePin(target);
                }}
                onFocus={() => setHoveredSelection(target)}
                onBlur={() =>
                  setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
                }
                tabIndex={0}
                role="button"
                aria-pressed={pinnedSelection?.type === 'series' && pinnedSelection.id === series.id}
                aria-label={`${series.label} outline: Growth ${series.values[0]}, Compete ${series.values[1]}, Real Deal ${series.values[2]}, Speed ${series.values[3]}, Value ${series.values[4]}`}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    togglePin(target);
                  }
                }}
              >
                {/* Crisp outer outline halo when a series is highlighted (outline, never an inside fill) */}
                {isActive && (
                  <polygon
                    points={pointsStr}
                    fill="none"
                    stroke={series.stroke}
                    strokeOpacity={0.28}
                    strokeWidth={series.strokeWidth + 4.5}
                    strokeLinejoin="round"
                    strokeLinecap="round"
                  />
                )}

                <polygon
                  points={pointsStr}
                  fill="none"
                  stroke={series.stroke}
                  strokeWidth={isActive ? series.strokeWidth + 0.9 : series.strokeWidth}
                  strokeLinejoin="round"
                  strokeLinecap="round"
                  className="bklit-radar-outline"
                />

                {/* Hollow ringed vertex nodes (no solid white blobs inside; outline emphasis) */}
                {pts.map((pt, pIdx) => {
                  const isAxisFocus = activeAxisIdx === pIdx;
                  const nodeR = isActive || isAxisFocus ? 4.2 : series.id === 'mavo' ? 3.2 : 2.7;
                  return (
                    <g key={pIdx}>
                      {isAxisFocus && (
                        <circle
                          cx={pt.x}
                          cy={pt.y}
                          r={nodeR + 3.2}
                          fill="none"
                          stroke={series.stroke}
                          strokeOpacity={0.38}
                          strokeWidth={1.6}
                        />
                      )}
                      <circle
                        cx={pt.x}
                        cy={pt.y}
                        r={nodeR}
                        fill="#ffffff"
                        fillOpacity={0.85}
                        stroke={series.stroke}
                        strokeWidth={isActive || isAxisFocus ? 2.4 : 1.9}
                        className="bklit-radar-node"
                      />
                    </g>
                  );
                })}
              </g>
            );
          })}

          {/* Interactive 5 corner labels */}
          {geometry.spokes.map(({ axis, idx, labelX, labelY }) => {
            const isActive = activeAxisIdx === idx;
            const target: Exclude<RadarSelection, null> = { type: 'axis', idx };
            return (
              <g
                key={`${axis.id}-label`}
                className={`bklit-radar-axis-btn${isActive ? ' is-active' : ''}`}
                onMouseEnter={() => setHoveredSelection(target)}
                onMouseLeave={() =>
                  setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
                }
                onClick={(e) => {
                  e.stopPropagation();
                  togglePin(target);
                }}
                onFocus={() => setHoveredSelection(target)}
                onBlur={() =>
                  setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
                }
                tabIndex={0}
                role="button"
                aria-pressed={pinnedSelection?.type === 'axis' && pinnedSelection.idx === idx}
                aria-label={`${axis.label}: ${axis.detail}`}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    togglePin(target);
                  }
                }}
              >
                <rect
                  x={labelX - 28}
                  y={labelY - 12}
                  width={56}
                  height={20}
                  fill="transparent"
                />
                <text
                  x={labelX}
                  y={labelY}
                  textAnchor="middle"
                  className="bklit-radar-label"
                >
                  {axis.label}
                </text>
              </g>
            );
          })}
        </svg>
      </div>

      {/* Minimal borderless series legend */}
      <div className="bklit-radar-legend" role="group" aria-label="Radar series">
        {RADAR_SERIES.map((series) => {
          const isActive = activeSeriesId === series.id;
          const target: Exclude<RadarSelection, null> = { type: 'series', id: series.id };
          return (
            <button
              key={series.id}
              type="button"
              className={`bklit-radar-legend-btn${isActive ? ' is-active' : ''}`}
              onMouseEnter={() => setHoveredSelection(target)}
              onMouseLeave={() =>
                setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
              }
              onFocus={() => setHoveredSelection(target)}
              onBlur={() =>
                setHoveredSelection((prev) => (isSameSelection(prev, target) ? null : prev))
              }
              onClick={(e) => {
                e.stopPropagation();
                togglePin(target);
              }}
              aria-pressed={isActive}
            >
              <span
                className="bklit-radar-swatch"
                style={{ borderColor: series.stroke }}
                aria-hidden="true"
              />
              <span>{series.label}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
