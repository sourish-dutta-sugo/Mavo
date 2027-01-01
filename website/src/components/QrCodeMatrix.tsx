import { useMemo } from 'react';
import { buildQrMatrix } from '../data/mavoConfig';

interface QrCodeMatrixProps {
  value: string;
  sizePx?: number;
  label?: string;
}

export function QrCodeMatrix({
  value,
  sizePx = 128,
  label = 'QR code to download Mavo for Android',
}: QrCodeMatrixProps) {
  const { size, cells } = useMemo(() => buildQrMatrix(value), [value]);
  const margin = 2;
  const viewSize = size + margin * 2;

  return (
    <svg
      width={sizePx}
      height={sizePx}
      viewBox={`0 0 ${viewSize} ${viewSize}`}
      role="img"
      aria-label={label}
      className="qr-matrix-svg"
      shapeRendering="crispEdges"
    >
      <rect width={viewSize} height={viewSize} fill="#f9f9f6" />
      {cells.map((dark, idx) => {
        if (!dark) return null;
        const x = (idx % size) + margin;
        const y = Math.floor(idx / size) + margin;
        return (
          <rect
            key={idx}
            x={x}
            y={y}
            width={1}
            height={1}
            fill="#121212"
          />
        );
      })}
    </svg>
  );
}
