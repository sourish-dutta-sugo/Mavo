import { useEffect, useRef, useState } from 'react';
import { X } from 'lucide-react';
import {
  ABOUT_DOCUMENTS,
  ANDROID_RELEASE,
  getWebsiteChangelog,
} from '../data/config';

export type AboutModalId = 'owner' | 'terms' | 'privacy' | 'changelog';

interface AboutModalProps {
  activeDoc: AboutModalId | null;
  onClose: () => void;
}

function readDurationMs(cssVar: string, fallback: number): number {
  if (typeof window === 'undefined') return fallback;
  const raw = getComputedStyle(document.documentElement)
    .getPropertyValue(cssVar)
    .trim();
  const value = parseFloat(raw);
  return Number.isFinite(value) ? value : fallback;
}

/**
 * Implements transitions.dev "Modal open / close" recipe:
 * - Opens via `.is-open` (250ms, scale 0.96 -> 1, cubic-bezier(0.22, 1, 0.36, 1))
 * - Closes via `.is-closing` (150ms, scale 1 -> 0.96), then unmounts after --modal-close-dur
 */
export function AboutModal({ activeDoc, onClose }: AboutModalProps) {
  const [renderedDoc, setRenderedDoc] = useState<AboutModalId | null>(activeDoc);
  const [phase, setPhase] = useState<'pre' | 'open' | 'closing'>(
    activeDoc ? 'open' : 'pre'
  );
  const renderedDocRef = useRef<AboutModalId | null>(activeDoc);
  const closeTimerRef = useRef<number | null>(null);
  const rafRef = useRef<number>(0);

  renderedDocRef.current = renderedDoc;

  useEffect(() => {
    if (closeTimerRef.current !== null) {
      window.clearTimeout(closeTimerRef.current);
      closeTimerRef.current = null;
    }
    if (rafRef.current) {
      window.cancelAnimationFrame(rafRef.current);
      rafRef.current = 0;
    }

    if (activeDoc) {
      setRenderedDoc(activeDoc);
      setPhase('pre');
      rafRef.current = window.requestAnimationFrame(() => {
        rafRef.current = window.requestAnimationFrame(() => {
          setPhase('open');
          rafRef.current = 0;
        });
      });
      return;
    }

    if (renderedDocRef.current) {
      const reduced =
        typeof window !== 'undefined' &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches;
      if (reduced) {
        setPhase('pre');
        setRenderedDoc(null);
        return;
      }
      setPhase('closing');
      const closeDur = readDurationMs('--modal-close-dur', 150);
      closeTimerRef.current = window.setTimeout(() => {
        closeTimerRef.current = null;
        setPhase('pre');
        setRenderedDoc(null);
      }, closeDur);
    }
  }, [activeDoc]);

  useEffect(() => {
    if (!activeDoc) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [activeDoc, onClose]);

  useEffect(() => {
    return () => {
      if (closeTimerRef.current !== null) {
        window.clearTimeout(closeTimerRef.current);
      }
      if (rafRef.current) {
        window.cancelAnimationFrame(rafRef.current);
      }
    };
  }, []);

  if (!renderedDoc) return null;

  const changelogEntries = getWebsiteChangelog();
  const legalDoc =
    renderedDoc === 'owner' ||
    renderedDoc === 'terms' ||
    renderedDoc === 'privacy'
      ? ABOUT_DOCUMENTS.find((doc) => doc.id === renderedDoc) ?? null
      : null;

  const title =
    renderedDoc === 'changelog'
      ? 'Change Log'
      : legalDoc?.title ?? 'About Mavo';

  const subtitle =
    renderedDoc === 'changelog'
      ? `${ANDROID_RELEASE.version} · App updates`
      : legalDoc?.meta ?? '';

  const stateClass =
    phase === 'open' ? ' is-open' : phase === 'closing' ? ' is-closing' : '';

  return (
    <div
      className={`about-modal-backdrop t-modal-backdrop${stateClass}`}
      role="presentation"
      data-lenis-prevent
      onClick={onClose}
    >
      <div
        className={`about-modal t-modal${stateClass}`}
        role="dialog"
        aria-modal="true"
        aria-labelledby="about-modal-title"
        data-lenis-prevent
        data-testid={`about-modal-${renderedDoc}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="about-modal-head">
          <div className="about-modal-head-copy">
            <h2 id="about-modal-title" className="about-modal-title">
              {title}
            </h2>
            {subtitle && <p className="about-modal-meta">{subtitle}</p>}
          </div>
          <button
            type="button"
            className="about-modal-close t-press t-press--icon"
            aria-label={`Close ${title}`}
            onClick={onClose}
          >
            <X size={20} strokeWidth={2.2} aria-hidden="true" />
          </button>
        </div>

        <div className="about-modal-body" data-lenis-prevent>
          {renderedDoc === 'changelog' ? (
            <div className="about-modal-changelog">
              {changelogEntries.map((entry) => (
                <article key={entry.version} className="about-release-block">
                  <div className="about-release-meta">
                    <span className="about-release-version">
                      {entry.version}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span>{entry.tag}</span>
                  </div>
                  <h3 className="about-release-title">{entry.title}</h3>
                  <p className="about-release-summary">{entry.summary}</p>
                  <ul className="about-release-highlights">
                    {entry.highlights.map((item) => (
                      <li key={item}>{item}</li>
                    ))}
                  </ul>
                </article>
              ))}
            </div>
          ) : (
            legalDoc &&
            (legalDoc.pointers && legalDoc.pointers.length > 0 ? (
              <div className="about-pointer-wrap">
                {legalDoc.intro && (
                  <p className="about-pointer-intro">{legalDoc.intro}</p>
                )}
                <ul className="about-pointer-list">
                  {legalDoc.pointers.map((point, idx) => (
                    <li key={`owner-point-${idx}`} className="about-pointer-item">
                      {point.lead && (
                        <strong className="about-pointer-lead">{point.lead}: </strong>
                      )}
                      <span>{point.text}</span>
                    </li>
                  ))}
                </ul>
                {legalDoc.closingNote && (
                  <p className="about-pointer-closing">{legalDoc.closingNote}</p>
                )}
              </div>
            ) : (
              <dl className="about-clause-list">
                {legalDoc.clauses.map((clause) => (
                  <div key={clause.heading} className="about-clause-row">
                    <dt className="about-clause-heading">{clause.heading}</dt>
                    <dd className="about-clause-body">{clause.body}</dd>
                  </div>
                ))}
              </dl>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
