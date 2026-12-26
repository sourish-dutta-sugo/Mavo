import { useEffect } from 'react';
import { X } from 'lucide-react';
import {
  ABOUT_DOCUMENTS,
  ANDROID_RELEASE,
  getReleasedChangelog,
} from '../data/mavoConfig';

export type AboutModalId = 'owner' | 'terms' | 'privacy' | 'changelog';

interface AboutModalProps {
  activeDoc: AboutModalId | null;
  onClose: () => void;
}

export function AboutModal({ activeDoc, onClose }: AboutModalProps) {
  useEffect(() => {
    if (!activeDoc) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [activeDoc, onClose]);

  if (!activeDoc) return null;

  const releasedEntries = getReleasedChangelog();
  const legalDoc =
    activeDoc === 'owner' || activeDoc === 'terms' || activeDoc === 'privacy'
      ? ABOUT_DOCUMENTS.find((doc) => doc.id === activeDoc) ?? null
      : null;

  const title =
    activeDoc === 'changelog'
      ? 'Change Log'
      : legalDoc?.title ?? 'About Mavo';

  const subtitle =
    activeDoc === 'changelog'
      ? `${ANDROID_RELEASE.version} · Released updates only`
      : legalDoc?.meta ?? '';

  return (
    <div
      className="about-modal-backdrop"
      role="presentation"
      data-lenis-prevent
      onClick={onClose}
    >
      <div
        className="about-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="about-modal-title"
        data-lenis-prevent
        data-testid={`about-modal-${activeDoc}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="about-modal-head">
          <div className="about-modal-head-copy">
            <h3 id="about-modal-title" className="about-modal-title">
              {title}
            </h3>
            {subtitle && <p className="about-modal-meta">{subtitle}</p>}
          </div>
          <button
            type="button"
            className="about-modal-close"
            aria-label={`Close ${title}`}
            onClick={onClose}
          >
            <X size={20} strokeWidth={2.2} aria-hidden="true" />
          </button>
        </div>

        <div className="about-modal-body" data-lenis-prevent>
          {activeDoc === 'changelog' ? (
            <div className="about-modal-changelog">
              {releasedEntries.map((entry) => (
                <article key={entry.version} className="about-release-block">
                  <div className="about-release-meta">
                    <span className="about-release-version">{entry.version}</span>
                    <span aria-hidden="true">·</span>
                    <span>{entry.tag}</span>
                  </div>
                  <h4 className="about-release-title">{entry.title}</h4>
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
            legalDoc && (
              <dl className="about-clause-list">
                {legalDoc.clauses.map((clause) => (
                  <div key={clause.heading} className="about-clause-row">
                    <dt className="about-clause-heading">{clause.heading}</dt>
                    <dd className="about-clause-body">{clause.body}</dd>
                  </div>
                ))}
              </dl>
            )
          )}
        </div>
      </div>
    </div>
  );
}
