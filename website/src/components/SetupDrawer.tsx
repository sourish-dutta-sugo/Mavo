import { useEffect, useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';
import { ANDROID_RELEASE } from '../data/mavoConfig';
import { QrCodeMatrix } from './QrCodeMatrix';

interface SetupDrawerProps {
  open: boolean;
  onClose: () => void;
}

export function SetupDrawer({ open, onClose }: SetupDrawerProps) {
  const [copiedLink, setCopiedLink] = useState<boolean>(false);
  const downloadUrl = ANDROID_RELEASE.githubUrl;

  useEffect(() => {
    if (!copiedLink) return;
    const timer = window.setTimeout(() => setCopiedLink(false), 2200);
    return () => window.clearTimeout(timer);
  }, [copiedLink]);

  const handleCopyLink = () => {
    setCopiedLink(true);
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
    <>
      <div
        className="drawer-backdrop"
        id="drawer-backdrop"
        data-lenis-prevent
        hidden={!open}
        onClick={onClose}
      />
      <aside
        className="bag-drawer"
        id="bag-drawer"
        role="dialog"
        aria-modal="true"
        aria-labelledby="drawer-title"
        data-lenis-prevent
        hidden={!open}
      >
        <div className="drawer-header">
          <h2 id="drawer-title" className="drawer-title">
            Download Mavo
          </h2>
          <button
            type="button"
            className="icon-btn"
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
            <span className="drawer-section-title">Scan on your Android phone or tablet to download</span>
            <div className="qr-download-card">
              <div className="qr-matrix-wrap">
                <QrCodeMatrix
                  value={downloadUrl}
                  sizePx={124}
                  label={`QR code to download ${ANDROID_RELEASE.displayName}`}
                />
              </div>
              <div className="qr-download-copy">
                <div className="qr-download-heading">
                  <span>{ANDROID_RELEASE.displayName}</span>
                </div>
                <p className="qr-download-note">
                  Point your phone or tablet camera at this code to open the direct APK installer on your device, or use the copy link button.
                </p>
                <div className="download-actions-row">
                  <button
                    type="button"
                    className="copy-link-btn"
                    id="copy-apk-link-btn"
                    onClick={handleCopyLink}
                  >
                    {copiedLink ? (
                      <>
                        <Check size={14} strokeWidth={2.3} aria-hidden="true" />
                        <span>Copied link</span>
                      </>
                    ) : (
                      <>
                        <Copy size={14} strokeWidth={2} aria-hidden="true" />
                        <span>Copy link</span>
                      </>
                    )}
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
            className="btn btn-primary btn-full"
            id="save-setup-btn"
          >
            <Download size={17} strokeWidth={2.2} aria-hidden="true" />
            <span>Download Mavo APK</span>
          </a>
        </div>
      </aside>
    </>
  );
}
