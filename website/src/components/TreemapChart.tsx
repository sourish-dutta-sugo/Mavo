import { useMemo, useState } from 'react';
import { motion } from 'motion/react';
import type { ThemeMode } from '../data/config';

export interface ExpansionCellDatum {
  id: string;
  name: string;
  shortName: string;
  /** Indicative share (%) totaling 100% across Mavo + competitors. */
  value: number;
  segment: string;
  note: string;
  /** Monochrome resting fill (strictly shades of black, gray, and white). */
  shade: string;
  /** High-contrast foreground text color for the resting monochrome shade. */
  ink: 'light' | 'dark';
}

/**
 * Indicative 100% Domain Expansion distribution including Mavo + 7 competitors.
 * Resting fills strictly use pure achromatic black-to-white brand steps (zero green/blue tint).
 * Sum = 24 + 20 + 14 + 12 + 10 + 9 + 6 + 5 = 100%.
 */
export const EXPANSION_TREEMAP_DATA: ExpansionCellDatum[] = [
  {
    id: 'mavo',
    name: 'Mavo',
    shortName: 'Mavo',
    value: 24,
    segment: 'Calm Mobile Core',
    note: 'Mavo: Free core & offline speed',
    shade: '#121212',
    ink: 'light',
  },
  {
    id: 'tally',
    name: 'Tally',
    shortName: 'Tally',
    value: 20,
    segment: 'Desktop ERP',
    note: 'Tally: Desktop to offline mobile',
    shade: '#FFFFFF',
    ink: 'dark',
  },
  {
    id: 'vyapar',
    name: 'Vyapar',
    shortName: 'Vyapar',
    value: 14,
    segment: 'Retail Billing',
    note: 'Vyapar: Paid tiers vs free core',
    shade: '#BFC4CB',
    ink: 'dark',
  },
  {
    id: 'mybillbook',
    name: 'MyBillBook',
    shortName: 'MyBillBook',
    value: 12,
    segment: 'SMB Mobile',
    note: 'MyBillBook: Gated tiers vs calm UX',
    shade: '#60656C',
    ink: 'light',
  },
  {
    id: 'busy',
    name: 'Busy',
    shortName: 'Busy',
    value: 10,
    segment: 'Wholesale',
    note: 'Busy: Complex UI vs plain books',
    shade: '#282B30',
    ink: 'light',
  },
  {
    id: 'marg',
    name: 'Marg ERP',
    shortName: 'Marg',
    value: 9,
    segment: 'Distribution',
    note: 'Marg: Legacy vs fast counter',
    shade: '#42464D',
    ink: 'light',
  },
  {
    id: 'zoho',
    name: 'Zoho Books',
    shortName: 'Zoho',
    value: 6,
    segment: 'Cloud SaaS',
    note: 'Zoho: Cloud-only vs offline-first',
    shade: '#F5F6F7',
    ink: 'dark',
  },
  {
    id: 'khatabook',
    name: 'Khatabook',
    shortName: 'Khata',
    value: 5,
    segment: 'Udhar Ledger',
    note: 'Khata: Basic entries vs full vouchers',
    shade: '#1B1D20',
    ink: 'light',
  },
];

interface Point {
  x: number;
  y: number;
}

export interface ConvexCell {
  datum: ExpansionCellDatum;
  polygon: Point[];
  path: string;
  cx: number;
  cy: number;
  boxW: number;
  boxH: number;
  area: number;
}

/**
 * Clips a convex polygon against the half-plane: a*x + b*y <= c
 * using Sutherland–Hodgman clipping.
 */
function clipHalfPlane(poly: Point[], a: number, b: number, c: number): Point[] {
  if (poly.length === 0) return [];
  const out: Point[] = [];
  const eps = 1e-6;

  for (let i = 0; i < poly.length; i += 1) {
    const curr = poly[i];
    const prev = poly[(i + poly.length - 1) % poly.length];
    const dCurr = a * curr.x + b * curr.y - c;
    const dPrev = a * prev.x + b * prev.y - c;
    const currIn = dCurr <= eps;
    const prevIn = dPrev <= eps;

    if (currIn !== prevIn) {
      const denom = dPrev - dCurr;
      const t = Math.abs(denom) > 1e-9 ? dPrev / denom : 0;
      out.push({
        x: prev.x + (curr.x - prev.x) * t,
        y: prev.y + (curr.y - prev.y) * t,
      });
    }
    if (currIn) {
      out.push(curr);
    }
  }

  return out;
}

function polygonAreaAndCentroid(poly: Point[]): { area: number; cx: number; cy: number } {
  if (poly.length < 3) return { area: 0, cx: 0, cy: 0 };
  let twiceArea = 0;
  let cx = 0;
  let cy = 0;

  for (let i = 0; i < poly.length; i += 1) {
    const p1 = poly[i];
    const p2 = poly[(i + 1) % poly.length];
    const cross = p1.x * p2.y - p2.x * p1.y;
    twiceArea += cross;
    cx += (p1.x + p2.x) * cross;
    cy += (p1.y + p2.y) * cross;
  }

  const area = Math.abs(twiceArea) * 0.5;
  if (area < 1e-6) {
    const avgX = poly.reduce((s, p) => s + p.x, 0) / poly.length;
    const avgY = poly.reduce((s, p) => s + p.y, 0) / poly.length;
    return { area: 0, cx: avgX, cy: avgY };
  }

  return {
    area,
    cx: cx / (3 * twiceArea),
    cy: cy / (3 * twiceArea),
  };
}

function ensureCCW(poly: Point[]): Point[] {
  let signed = 0;
  for (let i = 0; i < poly.length; i += 1) {
    const p1 = poly[i];
    const p2 = poly[(i + 1) % poly.length];
    signed += p1.x * p2.y - p2.x * p1.y;
  }
  return signed >= 0 ? poly : [...poly].reverse();
}

/**
 * Insets a convex polygon uniformly along every edge normal by `dist`
 * via half-plane clipping, guaranteeing parallel gaps between adjacent cells.
 */
function insetConvexPolygon(poly: Point[], dist: number): Point[] {
  if (poly.length < 3) return [];
  const ccw = ensureCCW(poly);
  let result = ccw;

  for (let i = 0; i < ccw.length; i += 1) {
    const p1 = ccw[i];
    const p2 = ccw[(i + 1) % ccw.length];
    const ex = p2.x - p1.x;
    const ey = p2.y - p1.y;
    const len = Math.hypot(ex, ey);
    if (len < 1e-5) continue;

    let nx = ey / len;
    let ny = -ex / len;
    const { cx, cy } = polygonAreaAndCentroid(ccw);
    const toCenter = (cx - p1.x) * nx + (cy - p1.y) * ny;
    if (toCenter > 0) {
      nx = -nx;
      ny = -ny;
    }
    const c = nx * p1.x + ny * p1.y - dist;
    result = clipHalfPlane(result, nx, ny, c);
    if (result.length < 3) return [];
  }

  return result;
}

function roundedPolygonPath(poly: Point[], radius: number): string {
  if (poly.length < 3) return '';
  const n = poly.length;
  const cmds: string[] = [];

  for (let i = 0; i < n; i += 1) {
    const prev = poly[(i - 1 + n) % n];
    const curr = poly[i];
    const next = poly[(i + 1) % n];

    const v1x = prev.x - curr.x;
    const v1y = prev.y - curr.y;
    const v2x = next.x - curr.x;
    const v2y = next.y - curr.y;

    const len1 = Math.hypot(v1x, v1y);
    const len2 = Math.hypot(v2x, v2y);
    const r = Math.min(radius, len1 * 0.42, len2 * 0.42);

    const startX = curr.x + (v1x / (len1 || 1)) * r;
    const startY = curr.y + (v1y / (len1 || 1)) * r;
    const endX = curr.x + (v2x / (len2 || 1)) * r;
    const endY = curr.y + (v2y / (len2 || 1)) * r;

    cmds.push(
      i === 0
        ? `M ${startX.toFixed(2)} ${startY.toFixed(2)}`
        : `L ${startX.toFixed(2)} ${startY.toFixed(2)}`,
    );
    cmds.push(
      `Q ${curr.x.toFixed(2)} ${curr.y.toFixed(2)} ${endX.toFixed(2)} ${endY.toFixed(2)}`,
    );
  }

  cmds.push('Z');
  return cmds.join(' ');
}

/**
 * Builds a deterministic weighted Voronoi (Laguerre power-diagram) convex treemap
 * partitioning the canvas into strictly convex cells totaling 100%.
 */
function layoutConvexTreemap(
  items: ExpansionCellDatum[],
  width: number,
  height: number,
  halfGap: number,
  cornerRadius: number,
): ConvexCell[] {
  const totalVal = items.reduce((s, d) => s + d.value, 0) || 1;
  const totalArea = width * height;

  const bounds: Point[] = [
    { x: 0, y: 0 },
    { x: width, y: 0 },
    { x: width, y: height },
    { x: 0, y: height },
  ];

  // Well-separated deterministic seeds for all 8 cells (Mavo + 7 competitors = 100%)
  const initialSeeds: Array<[number, number]> = [
    [0.24, 0.27], // Mavo (24%) — Top-Left
    [0.73, 0.24], // Tally (20%) — Top-Right
    [0.21, 0.75], // Vyapar (14%) — Bottom-Left
    [0.54, 0.56], // MyBillBook (12%) — Center
    [0.53, 0.87], // Busy (10%) — Bottom-Center
    [0.85, 0.55], // Marg ERP (9%) — Mid-Right
    [0.84, 0.77], // Zoho Books (6%) — Lower-Right
    [0.87, 0.91], // Khatabook (5%) — Bottom-Right
  ];

  const sites = items.map((d, i) => {
    const [sx, sy] = initialSeeds[i] ?? [0.5, 0.5];
    const targetArea = (d.value / totalVal) * totalArea;
    return {
      datum: d,
      x: sx * width,
      y: sy * height,
      w: targetArea * 0.22,
      targetArea,
    };
  });

  const computeCells = () =>
    sites.map((site, i) => {
      let poly = bounds;
      for (let j = 0; j < sites.length; j += 1) {
        if (i === j) continue;
        const other = sites[j];
        const a = 2 * (other.x - site.x);
        const b = 2 * (other.y - site.y);
        const c =
          other.x * other.x +
          other.y * other.y -
          (site.x * site.x + site.y * site.y) +
          site.w -
          other.w;
        poly = clipHalfPlane(poly, a, b, c);
        if (poly.length === 0) break;
      }
      return poly;
    });

  for (let iter = 0; iter < 100; iter += 1) {
    const polys = computeCells();
    const step = iter < 55 ? 0.42 : 0.2;

    for (let i = 0; i < sites.length; i += 1) {
      const { area, cx, cy } = polygonAreaAndCentroid(polys[i]);
      if (area > 0) {
        sites[i].x += (cx - sites[i].x) * 0.26;
        sites[i].y += (cy - sites[i].y) * 0.26;
        sites[i].x = Math.max(8, Math.min(width - 8, sites[i].x));
        sites[i].y = Math.max(8, Math.min(height - 8, sites[i].y));
      }
      const areaDiff = sites[i].targetArea - area;
      sites[i].w += areaDiff * step;
    }

    const meanW = sites.reduce((s, st) => s + st.w, 0) / sites.length;
    for (let i = 0; i < sites.length; i += 1) {
      sites[i].w -= meanW;
    }
  }

  const finalPolys = computeCells();

  return finalPolys.map((rawPoly, idx) => {
    const inset = insetConvexPolygon(rawPoly, halfGap);
    const poly = inset.length >= 3 ? inset : rawPoly;
    const { area, cx, cy } = polygonAreaAndCentroid(poly);
    const xs = poly.map((p) => p.x);
    const ys = poly.map((p) => p.y);
    const minX = Math.min(...xs);
    const maxX = Math.max(...xs);
    const minY = Math.min(...ys);
    const maxY = Math.max(...ys);

    return {
      datum: sites[idx].datum,
      polygon: poly,
      path: roundedPolygonPath(poly, cornerRadius),
      cx,
      cy,
      boxW: maxX - minX,
      boxH: maxY - minY,
      area,
    };
  });
}

interface TreemapProps {
  theme?: ThemeMode;
}

/**
 * Bklit UI–style Convex Treemap Chart sitting directly on the solid white Card 4 surface.
 * Uses distinct monochrome black/gray/white shades at rest (zero green until hovered)
 * and transitions the hovered/tapped segment to a darker lime green.
 */
export function TreemapContoursChart(_props: TreemapProps) {
  const [hoveredId, setHoveredId] = useState<string | null>(null);
  const [pinnedId, setPinnedId] = useState<string | null>(null);

  const vbW = 264;
  const vbH = 264;

  const cells = useMemo(
    () => layoutConvexTreemap(EXPANSION_TREEMAP_DATA, vbW, vbH, 2.2, 7.5),
    [],
  );

  const activeId = hoveredId ?? pinnedId;
  const activeItem = activeId
    ? EXPANSION_TREEMAP_DATA.find((item) => item.id === activeId) ?? null
    : null;

  return (
    <div
      className="bklit-treemap-wrap"
      aria-label="Convex treemap chart of Mavo domain expansion totaling 100 percent"
      onMouseLeave={() => setHoveredId(null)}
    >
      <p className="bklit-treemap-note-top" aria-live="polite">
        {activeItem ? activeItem.note : 'Mavo vs 7 competitors · 100% view'}
      </p>

      <div className="bklit-treemap-stage">
        <svg
          viewBox={`0 0 ${vbW} ${vbH}`}
          className="bklit-treemap-svg"
          role="img"
          aria-label={
            activeItem
              ? `Convex treemap chart totaling 100 percent. Hovered: ${activeItem.name} ${activeItem.value} percent.`
              : 'Convex treemap chart totaling 100 percent across Mavo and 7 competitors.'
          }
        >
          {cells.map((cell, idx) => {
            const { datum, path, cx, cy, boxW, boxH } = cell;
            const isHovered = datum.id === activeId;
            const labelText = boxW >= 82 ? datum.name : datum.shortName;
            const showValue = boxH >= 40 && boxW >= 40;

            return (
              <motion.g
                key={datum.id}
                className={`bklit-tm-cell is-ink-${datum.ink}${isHovered ? ' is-hovered' : ''}`}
                initial={{ opacity: 1, scale: 0.96 }}
                animate={{ opacity: 1, scale: 1 }}
                transition={{
                  duration: 0.34,
                  delay: idx * 0.025,
                  ease: [0.22, 1, 0.36, 1],
                }}
                style={{ transformOrigin: `${cx}px ${cy}px` }}
                onMouseEnter={() => setHoveredId(datum.id)}
                onClick={() =>
                  setPinnedId((prev) => (prev === datum.id ? null : datum.id))
                }
                tabIndex={0}
                role="button"
                aria-label={`${datum.name}: ${datum.value}%, ${datum.note}`}
                onFocus={() => setHoveredId(datum.id)}
                onBlur={() =>
                  setHoveredId((prev) => (prev === datum.id ? null : prev))
                }
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    setPinnedId((prev) => (prev === datum.id ? null : datum.id));
                  }
                }}
              >
                <path
                  d={path}
                  className="bklit-tm-bg"
                  style={isHovered ? undefined : { fill: datum.shade }}
                />

                <text
                  x={cx}
                  y={cy + (showValue ? -2.5 : 3.5)}
                  textAnchor="middle"
                  className="bklit-tm-label"
                  pointerEvents="none"
                >
                  {labelText}
                </text>

                {showValue && (
                  <text
                    x={cx}
                    y={cy + 11.5}
                    textAnchor="middle"
                    className="bklit-tm-value"
                    pointerEvents="none"
                  >
                    {datum.value}%
                  </text>
                )}
              </motion.g>
            );
          })}
        </svg>
      </div>
    </div>
  );
}
