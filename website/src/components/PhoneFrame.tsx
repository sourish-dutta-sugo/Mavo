import { useEffect, useRef, useState, type CSSProperties } from 'react';
import {
  APP_ROUTES,
  buildAppEmbedUrl,
  isKnownScreenId,
  type DeviceMode,
  type ScreenId,
  type ThemeMode,
} from '../data/mavoConfig';

interface PhoneFrameProps {
  theme: ThemeMode;
  device?: DeviceMode;
  screen?: ScreenId;
  interactive?: boolean;
  syncScreen?: boolean;
  onScreenChange?: (next: ScreenId) => void;
  onThemeChange?: (next: ThemeMode) => void;
  className?: string;
  style?: CSSProperties;
}

const NATIVE_VIEWPORT: Record<DeviceMode, { width: number; height: number }> = {
  phone: { width: 412, height: 893 },
  tablet: { width: 960, height: 600 },
};

/**
 * Architectural bar-shaped Android phone (Galaxy S24 / Pixel proportions, exact 1080:2340)
 * and sleek landscape Galaxy Tab S-series tablet bezel hosting the real live Mavo UI app.
 */
export function PhoneFrame({
  theme,
  device = 'phone',
  screen = 'dashboard',
  interactive = false,
  syncScreen = false,
  onScreenChange,
  onThemeChange,
  className = '',
  style,
}: PhoneFrameProps) {
  const screenRef = useRef<HTMLDivElement | null>(null);
  const iframeRef = useRef<HTMLIFrameElement | null>(null);
  const readyRef = useRef<boolean>(false);
  const onScreenChangeRef = useRef(onScreenChange);
  const onThemeChangeRef = useRef(onThemeChange);

  onScreenChangeRef.current = onScreenChange;
  onThemeChangeRef.current = onThemeChange;

  // Build initial URL once so theme/device/screen changes sync via postMessage without reloading
  const [initialSrc] = useState(() =>
    buildAppEmbedUrl(theme, device, screen, interactive)
  );
  const [scale, setScale] = useState<{ x: number; y: number }>({ x: 1, y: 1 });

  const native = NATIVE_VIEWPORT[device];

  useEffect(() => {
    const el = screenRef.current;
    if (!el) return;

    const updateScale = () => {
      const rect = el.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return;
      setScale({
        x: rect.width / native.width,
        y: rect.height / native.height,
      });
    };

    updateScale();
    const ro = new ResizeObserver(updateScale);
    ro.observe(el);
    return () => ro.disconnect();
  }, [native.width, native.height]);

  useEffect(() => {
    const sendSync = () => {
      const win = iframeRef.current?.contentWindow;
      if (!win || !readyRef.current) return;
      win.postMessage(
        {
          type: 'mavo:sync',
          theme,
          device,
          screen,
          forceScreen: syncScreen,
        },
        '*'
      );
    };
    sendSync();
  }, [theme, device, screen, syncScreen]);

  useEffect(() => {
    const handleMessage = (event: MessageEvent) => {
      if (event.source !== iframeRef.current?.contentWindow) return;
      const data = event.data as
        | { type?: string; screen?: string; theme?: string }
        | undefined;
      if (!data || typeof data !== 'object') return;

      if (data.type === 'mavo:ready') {
        readyRef.current = true;
        iframeRef.current?.contentWindow?.postMessage(
          {
            type: 'mavo:sync',
            theme,
            device,
            screen,
            forceScreen: syncScreen,
          },
          '*'
        );
        return;
      }

      if (data.type === 'mavo:state') {
        if (
          interactive &&
          typeof data.screen === 'string' &&
          isKnownScreenId(data.screen) &&
          onScreenChangeRef.current
        ) {
          onScreenChangeRef.current(data.screen);
        }
        if (
          interactive &&
          (data.theme === 'light' || data.theme === 'dark') &&
          onThemeChangeRef.current
        ) {
          onThemeChangeRef.current(data.theme);
        }
      }
    };

    window.addEventListener('message', handleMessage);
    return () => window.removeEventListener('message', handleMessage);
  }, [theme, device, screen, syncScreen, interactive]);

  const routeMeta = APP_ROUTES[screen];

  return (
    <div
      className={`device-frame device-frame--${device} device-frame--${theme} ${className}`.trim()}
      data-device={device}
      data-theme-mode={theme}
      data-screen={screen}
      style={style}
    >
      {/* Hardware side/top buttons */}
      <span className="device-btn device-btn--vol-up" aria-hidden="true" />
      <span className="device-btn device-btn--vol-down" aria-hidden="true" />
      <span className="device-btn device-btn--power" aria-hidden="true" />

      {/* Hardware earpiece slit on phone top bezel */}
      {device === 'phone' && (
        <span className="device-speaker-slit" aria-hidden="true" />
      )}

      <div className="device-frame-screen" ref={screenRef}>
        {/* Phone punch-hole front camera cutout */}
        {device === 'phone' && (
          <span className="device-punch-hole" aria-hidden="true" />
        )}

        {/* Tablet subtle pinhole front camera cutout */}
        {device === 'tablet' && (
          <span className="device-tablet-camera" aria-hidden="true" />
        )}

        <iframe
          ref={iframeRef}
          src={initialSrc}
          title={`${routeMeta.title} (${device}, ${theme} mode)`}
          className={`device-live-iframe${interactive ? ' is-interactive' : ''}`}
          tabIndex={interactive ? 0 : -1}
          aria-hidden={interactive ? undefined : true}
          style={{
            width: `${native.width}px`,
            height: `${native.height}px`,
            transform: `scale(${scale.x}, ${scale.y})`,
          }}
        />
      </div>
    </div>
  );
}
