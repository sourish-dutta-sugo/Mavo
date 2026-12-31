import { BRAND_LOGOS } from '../data/config';

interface MavoLogoProps {
  variant?: 'icon' | 'horizontal';
  className?: string;
}

/**
 * Mavo brand lockup. Stays flat and still at all times (no rotation, pulse, or glow)
 * per BRAND.md rules. Uses dedicated light/dark SVG logo marks from workspace/Logos.
 */
export function MavoLogo({ variant = 'horizontal', className = '' }: MavoLogoProps) {
  if (variant === 'icon') {
    return (
      <>
        <img
          src={BRAND_LOGOS.iconLight}
          alt="Mavo"
          className={`mavo-mark-img mavo-mark-img--light ${className}`.trim()}
          width={32}
          height={32}
        />
        <img
          src={BRAND_LOGOS.iconDark}
          alt="Mavo"
          className={`mavo-mark-img mavo-mark-img--dark ${className}`.trim()}
          width={32}
          height={32}
        />
      </>
    );
  }

  return (
    <span className={`mavo-lockup ${className}`.trim()}>
      <img
        src={BRAND_LOGOS.iconLight}
        alt=""
        aria-hidden="true"
        className="mavo-mark-img mavo-mark-img--light"
        width={30}
        height={30}
      />
      <img
        src={BRAND_LOGOS.iconDark}
        alt=""
        aria-hidden="true"
        className="mavo-mark-img mavo-mark-img--dark"
        width={30}
        height={30}
      />
      <span className="brand-wordmark">Mavo</span>
    </span>
  );
}
