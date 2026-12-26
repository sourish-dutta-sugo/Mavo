import { BRAND_LOGOS } from '../data/mavoConfig';

interface MavoLogoProps {
  variant?: 'icon' | 'horizontal';
  className?: string;
}

/**
 * Mavo brand lockup (SVG mark + wordmark). Stays flat and still at all times
 * (no rotation, pulse, or glow). The dark SVG tile sits as-is on Paper; CSS
 * invert flips it on Obsidian grounds.
 */
export function MavoLogo({ variant = 'horizontal', className = '' }: MavoLogoProps) {
  if (variant === 'icon') {
    return (
      <img
        src={BRAND_LOGOS.icon}
        alt="Mavo"
        className={`mavo-mark-img ${className}`.trim()}
        width={32}
        height={32}
      />
    );
  }

  return (
    <span className={`mavo-lockup ${className}`.trim()}>
      <img
        src={BRAND_LOGOS.icon}
        alt=""
        aria-hidden="true"
        className="mavo-mark-img"
        width={30}
        height={30}
      />
      <span className="brand-wordmark">Mavo</span>
    </span>
  );
}
