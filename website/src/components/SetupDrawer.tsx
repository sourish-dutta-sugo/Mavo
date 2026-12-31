import { useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Check, Copy, Download } from 'lucide-react';
import { ANDROID_RELEASE, parseLatestAndroidRelease } from '../data/config';
import type { LatestAndroidRelease } from '../data/config';
import { QrCodeMatrix } from './QrCode';

const FALLBACK_ANDROID_RELEASE: LatestAndroidRelease = {
  version: 'Latest',
  displayName: 'Mavo · Latest release',
  downloadUrl: ANDROID_RELEASE.latestDownloadUrl,
};

interface SetupDrawerProps {
  open: boolean;
  onClose: () => void;
}

const SMOOTH_OUT_EASE = [0.22, 1, 0.36, 1] as const;

/**
 * Right-edge download drawer aligned with transitions.dev tokens:
 * - Drawer / sheet recipe: 400ms open / 250ms close on cubic-bezier(0.22, 1, 0.36, 1)
 * - Copy to clipboard recipe: icon cross-blur/scale swap (300ms, scale 0.25, blur 4px)
 *   paired with text states swap (150ms, 4px Y-slide, blur 2px)
 */
export function SetupDrawer({ open, onClose }: SetupDrawerProps) {
  const [copiedLink, setCopiedLink] = useState<boolean>(false);
  const [copyLabel, setCopyLabel] = useState<'Copy link' | 'Copied link'>(
    'Copy link'
  );
  const [release, setRelease] = useState(FALLBACK_ANDROID_RELEASE);
  const copyLabelRef = useRef<HTMLSpanElement | null>(null);
  const copyRevertTimerRef = useRef<number | null>(null);
  const textSwapTimerRef = useRef<number | null>(null);
  const textSwapRafRef = useRef<number>(0);
  const downloadUrl = release.downloadUrl;

  useEffect(() => {
    if (!open) return;

    const controller = new AbortController();
    setRelease(FALLBACK_ANDROID_RELEASE);
    fetch(ANDROID_RELEASE.latestReleaseApiUrl, {
      headers: { Accept: 'application/vnd.github+json' },
      signal: controller.signal,
    })
      .then((response) => (response.ok ? response.json() : null))
      .then((payload: unknown) => {
        const latest = parseLatestAndroidRelease(payload);
        if (latest && !controller.signal.aborted) setRelease(latest);
      })
      .catch(() => {
        if (!controller.signal.aborted) setRelease(FALLBACK_ANDROID_RELEASE);
      });

    return () => controller.abort();
  }, [open]);

  const swapCopyLabel = (next: 'Copy link' | 'Copied link') => {
    const el = copyLabelRef.current;
    if (textSwapTimerRef.current !== null) {
      window.clearTimeout(textSwapTimerRef.current);
      textSwapTimerRef.current = null;
    }
    if (textSwapRafRef.current) {
      window.cancelAnimationFrame(textSwapRafRef.current);
      textSwapRafRef.current = 0;
    }
    const reduced =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (!el || reduced) {
      setCopyLabel(next);
      return;
    }
    el.classList.add('is-exit');
    textSwapTimerRef.current = window.setTimeout(() => {
      textSwapTimerRef.current = null;
      setCopyLabel(next);
      el.classList.remove('is-exit');
      el.classList.add('is-enter-start');
      void el.offsetWidth;
      textSwapRafRef.current = window.requestAnimationFrame(() => {
        el.classList.remove('is-enter-start');
        textSwapRafRef.current = 0;
      });
    }, 150);
  };

  useEffect(() => {
    return () => {
      if (copyRevertTimerRef.current !== null) {
        window.clearTimeout(copyRevertTimerRef.current);
      }
      if (textSwapTimerRef.current !== null) {
        window.clearTimeout(textSwapTimerRef.current);
      }
      if (textSwapRafRef.current) {
        window.cancelAnimationFrame(textSwapRafRef.current);
      }
    };
  }, []);

  const handleCopyLink = () => {
    if (!copiedLink) {
      setCopiedLink(true);
      swapCopyLabel('Copied link');
    }
    if (copyRevertTimerRef.current !== null) {
      window.clearTimeout(copyRevertTimerRef.current);
    }
    copyRevertTimerRef.current = window.setTimeout(() => {
      copyRevertTimerRef.current = null;
      setCopiedLink(false);
      swapCopyLabel('Copy link');
    }, 1800);

    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(downloadUrl).catch(() => {
        try {
          const helper = document.createElement('textarea');
          helper.value = downloadUrl;
          helper.setAttribute('readonly', 'true');
          helper.style.position = 'fixed';
          helper.style.opacity = '0';
          document.body.appendChild(helper);
          helper.select();
          document.execCommand('copy');
          document.body.removeChild(helper);
        } catch {
          // Ignore clipboard restrictions
        }
      });
      return;
    }
    try {
      const helper = document.createElement('textarea');
      helper.value = downloadUrl;
      helper.setAttribute('readonly', 'true');
      helper.style.position = 'fixed';
      helper.style.opacity = '0';
      document.body.appendChild(helper);
      helper.select();
      document.execCommand('copy');
      document.body.removeChild(helper);
    } catch {
      // Ignore clipboard restrictions
    }
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="drawer-backdrop"
          className="drawer-backdrop"
          id="drawer-backdrop"
          data-lenis-prevent
          initial={{ opacity: 0 }}
          animate={{ opacity: 1, transition: { duration: 0.4, ease: SMOOTH_OUT_EASE } }}
          exit={{ opacity: 0, transition: { duration: 0.25, ease: SMOOTH_OUT_EASE } }}
          onClick={onClose}
        />
      )}
      {open && (
        <motion.aside
          key="bag-drawer"
          className="bag-drawer"
          id="bag-drawer"
          role="dialog"
          aria-modal="true"
          aria-labelledby="drawer-title"
          data-lenis-prevent
          initial={{ x: '100%', y: '-50%', opacity: 0.96 }}
          animate={{
            x: 0,
            y: '-50%',
            opacity: 1,
            transition: {
              duration: 0.4,
              ease: SMOOTH_OUT_EASE,
            },
          }}
          exit={{
            x: '100%',
            y: '-50%',
            opacity: 0.96,
            transition: {
              duration: 0.25,
              ease: SMOOTH_OUT_EASE,
            },
          }}
        >
          <div className="drawer-header">
            <h2 id="drawer-title" className="drawer-title">
              Download Mavo
            </h2>
            <button
              type="button"
              className="icon-btn t-press t-press--icon"
              id="drawer-close"
              aria-label="Close download drawer"
              onClick={onClose}
            >
              <svg
                width="18"
                height="18"
                viewBox="0 0 24 24"
                fill="none"
                aria-hidden="true"
              >
                <path
                  d="M18 6L6 18M6 6l12 12"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                />
              </svg>
            </button>
          </div>

          <div className="drawer-body" id="drawer-body" data-lenis-prevent>
            <div className="drawer-section">
              <span className="drawer-section-title">
                Scan on your Android phone or tablet to download
              </span>
              <div className="qr-download-card">
                <div className="qr-matrix-wrap">
                  <QrCodeMatrix
                    value={downloadUrl}
                    sizePx={124}
                    label={`QR code to download ${release.displayName}`}
                  />
                </div>
                <div className="qr-download-copy">
                  <div className="qr-download-heading">
                    <span>{release.displayName}</span>
                  </div>
                  <p className="qr-download-note">
                    Point your phone or tablet camera at this code to open the direct APK installer on your device, or use the copy link button.
                  </p>
                  <div className="download-actions-row">
                    <button
                      type="button"
                      className="copy-link-btn t-copy t-press"
                      id="copy-apk-link-btn"
                      data-state={copiedLink ? 'copied' : 'idle'}
                      onClick={handleCopyLink}
                    >
                      <span className="t-copy-icon-slot" aria-hidden="true">
                        <Copy
                          size={14}
                          strokeWidth={2}
                          className="t-copy-icon"
                        />
                        <Check
                          size={14}
                          strokeWidth={2.3}
                          className="t-copy-check"
                        />
                      </span>
                      <span ref={copyLabelRef} className="t-text-swap">
                        {copyLabel}
                      </span>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div className="drawer-footer">
            <a
              href={downloadUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-primary btn-full t-press"
              id="save-setup-btn"
            >
              <Download size={17} strokeWidth={2.2} aria-hidden="true" />
              <span>Download Mavo APK</span>
            </a>
          </div>
        </motion.aside>
      )}
    </AnimatePresence>
  );
}
