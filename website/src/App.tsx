import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import Lenis from 'lenis';
import { AnimatePresence, MotionConfig, motion } from 'motion/react';
import { ChevronDown, ChevronRight, Download, Mail, Monitor, MousePointerClick, Send, TriangleAlert } from 'lucide-react';
import { initHeroCanvas } from './canvas/heroBg';
import { AboutModal, type AboutModalId } from './components/AboutModal';
import { ActualDataRadarChart } from './components/RadarChart';
import { MightRadialChart } from './components/RadialChart';
import { UsabilityGaugeChart } from './components/UsabilityGauge';
import { TreemapContoursChart } from './components/TreemapChart';
import { MavoLogo } from './components/Logo';
import { PhoneFrame } from './components/PhoneFrame';
import { SetupDrawer } from './components/SetupDrawer';
import { SlidingTabPill } from './components/SlidingTabs';
import { RightScrollWheel } from './components/ScrollWheel';
import {
  MavoMascot,
  resolveMascotSectionGuide,
  type WebsiteSectionId,
} from './mascot';
import { computeNavDownloadTransfer } from './utils/navMotion';
import {
  OWNER_FEEDBACK_EMAIL,
  formatFeedbackEmail,
  submitFeedbackToOwnerGmail,
  type FeedbackKind,
  type FormattedFeedbackEmail,
} from './utils/feedback';
import {
  BRAND_LOGOS,
  BRAND_POSTER_CARDS,
  BUSINESS_EDITIONS,
  HOW_IT_WORKS_STEPS,
  MAVO_FAQS,
  SYSTEM_VOUCHER_TABS,
  computeLedgerTotal,
  formatINR,
  getShowcaseStages,
  resolveShowcaseStage,
  type DeviceMode,
  type ScreenId,
  type SystemVoucherTabId,
  type ThemeMode,
} from './data/config';

gsap.registerPlugin(ScrollTrigger);

const MASCOT_ENABLED = false;

const SECTION_TICK_IDS = [
  'hero',
  'showcase',
  'how-it-works',
  'brand-cards',
  'craft',
  'about',
  'faq',
  'feedback',
] as const;

export default function App() {
  const [theme, setTheme] = useState<ThemeMode>('light');
  const [device, setDevice] = useState<DeviceMode>('phone');
  const [heroScreen, setHeroScreen] = useState<ScreenId>('dashboard');
  const [activeStage, setActiveStage] = useState<number>(0);
  const [activeLedgerTab, setActiveLedgerTab] = useState<SystemVoucherTabId>('sale');
  const [drawerOpen, setDrawerOpen] = useState<boolean>(false);
  const [aboutModal, setAboutModal] = useState<AboutModalId | null>(null);
  const [mobileMenuOpen, setMobileMenuOpen] = useState<boolean>(false);
  const [mobileMenuClosing, setMobileMenuClosing] = useState<boolean>(false);
  const [activeSection, setActiveSection] = useState<WebsiteSectionId>('hero');
  const [showExtraTip, setShowExtraTip] = useState<boolean>(false);
  const [openFaqId, setOpenFaqId] = useState<string | null>(MAVO_FAQS[0]?.id ?? null);
  const [feedbackKind, setFeedbackKind] = useState<FeedbackKind>('bug');
  const [feedbackText, setFeedbackText] = useState<string>('');
  const [feedbackContact, setFeedbackContact] = useState<string>('');
  const [feedbackSubmitting, setFeedbackSubmitting] = useState<boolean>(false);
  const [feedbackError, setFeedbackError] = useState<string | null>(null);
  const [submittedReport, setSubmittedReport] = useState<FormattedFeedbackEmail | null>(null);
  const [feedbackSubmitted, setFeedbackSubmitted] = useState<boolean>(false);
  const [showNavDownload, setShowNavDownload] = useState<boolean>(false);

  const headerRef = useRef<HTMLElement | null>(null);
  const heroDownloadBtnRef = useRef<HTMLButtonElement | null>(null);
  const navDownloadDesktopRef = useRef<HTMLButtonElement | null>(null);
  const navDownloadMobileRef = useRef<HTMLButtonElement | null>(null);
  const mobileMenuRef = useRef<HTMLDivElement | null>(null);
  const mobileMenuCloseTimerRef = useRef<number | null>(null);
  const heroSwatchesRef = useRef<HTMLDivElement | null>(null);
  const showcaseDotsRef = useRef<HTMLDivElement | null>(null);
  const ledgerTabsRef = useRef<HTMLDivElement | null>(null);
  const heroCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const faqCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const showcaseRef = useRef<HTMLElement | null>(null);
  const frameRefs = useRef<(HTMLElement | null)[]>([]);
  const bentoGridRef = useRef<HTMLDivElement | null>(null);
  const cardsGridRef = useRef<HTMLDivElement | null>(null);
  const lenisRef = useRef<InstanceType<typeof Lenis> | null>(null);
  const showcaseTriggerRef = useRef<ScrollTrigger | null>(null);
  const swipeStartRef = useRef<{ x: number; y: number } | null>(null);
  const stageIdxRef = useRef<number>(0);
  const stageTimerRef = useRef<number | null>(null);

  const showcaseStages = useMemo(
    () => getShowcaseStages(theme, device),
    [theme, device]
  );

  const currentLedger = useMemo(
    () => SYSTEM_VOUCHER_TABS.find((t) => t.id === activeLedgerTab) ?? SYSTEM_VOUCHER_TABS[0],
    [activeLedgerTab]
  );

  const mascotGuide = useMemo(
    () =>
      resolveMascotSectionGuide(activeSection, {
        galleryStageIndex: activeStage,
        ledgerTabLabel: currentLedger.label,
        drawerOpen,
      }),
    [activeSection, activeStage, currentLedger.label, drawerOpen]
  );

  useEffect(() => {
    setShowExtraTip(false);
  }, [activeSection, drawerOpen]);

  useEffect(() => {
    const sectionIds: WebsiteSectionId[] = [
      'hero',
      'showcase',
      'how-it-works',
      'brand-cards',
      'craft',
      'about',
      'faq',
      'feedback',
      'hoarding',
    ];

    const detectActiveSection = () => {
      const markerY = window.innerHeight * 0.44;
      let resolved: WebsiteSectionId = 'hero';

      for (const id of sectionIds) {
        const el = document.getElementById(id);
        if (!el) continue;
        // Account for GSAP pin-spacer wrapping #showcase across all 4 scroll stages
        const container =
          id === 'showcase' && el.parentElement?.classList.contains('pin-spacer')
            ? el.parentElement
            : el;
        const rect = container.getBoundingClientRect();
        if (rect.top <= markerY && rect.bottom >= 80) {
          resolved = id;
        }
      }

      if (
        window.innerHeight + window.scrollY >=
        document.documentElement.scrollHeight - 72
      ) {
        resolved = 'hoarding';
      }

      setActiveSection((prev) => (prev === resolved ? prev : resolved));
    };

    const reducedMotionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
    let rafId: number | null = null;

    const applyNavDownloadTransfer = () => {
      const btn = heroDownloadBtnRef.current;
      const desktopPill = navDownloadDesktopRef.current;
      const mobileBtn = navDownloadMobileRef.current;
      const headerEl = headerRef.current;
      if (!btn) return;

      const heroRect = btn.getBoundingClientRect();
      const headerRect = headerEl?.getBoundingClientRect();
      const targetCenterX = headerRect ? headerRect.right + 11 + 27 : undefined;
      const targetCenterY = headerRect ? headerRect.top + headerRect.height / 2 : 41;

      const transfer = computeNavDownloadTransfer({
        heroBottom: heroRect.bottom,
        heroCenterX: heroRect.left + heroRect.width / 2,
        targetCenterX,
        heroCenterY: heroRect.top + heroRect.height / 2,
        targetCenterY,
        reducedMotion: reducedMotionQuery.matches,
      });

      if (desktopPill) {
        desktopPill.style.setProperty('--dl-x', `${transfer.offsetX}px`);
        desktopPill.style.setProperty('--dl-y', `${transfer.offsetY}px`);
        desktopPill.style.setProperty('--dl-scale', `${transfer.scale}`);
        desktopPill.style.setProperty('--dl-opacity', `${transfer.opacity}`);
      }

      if (mobileBtn) {
        mobileBtn.style.setProperty('--dl-progress', `${transfer.eased}`);
        mobileBtn.style.setProperty('--dl-opacity', `${transfer.opacity}`);
      }

      btn.style.opacity = transfer.heroOpacity < 0.999 ? `${transfer.heroOpacity}` : '';

      setShowNavDownload((prev) => (prev === transfer.interactive ? prev : transfer.interactive));
    };

    const scheduleUpdate = () => {
      if (rafId !== null) return;
      rafId = window.requestAnimationFrame(() => {
        rafId = null;
        detectActiveSection();
        applyNavDownloadTransfer();
      });
    };

    detectActiveSection();
    applyNavDownloadTransfer();
    window.addEventListener('scroll', scheduleUpdate, { passive: true });
    window.addEventListener('resize', scheduleUpdate);
    return () => {
      if (rafId !== null) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', scheduleUpdate);
      window.removeEventListener('resize', scheduleUpdate);
      if (heroDownloadBtnRef.current) {
        heroDownloadBtnRef.current.style.opacity = '';
      }
    };
  }, []);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
  }, [theme]);

  useEffect(() => {
    const prefersReduced = window.matchMedia(
      '(prefers-reduced-motion: reduce)'
    ).matches;

    const cleanupHeroGl = initHeroCanvas(heroCanvasRef.current);
    const cleanupFaqGl = initHeroCanvas(faqCanvasRef.current);

    let lenis: InstanceType<typeof Lenis> | null = null;
    let lenisTicker: ((time: number) => void) | null = null;
    if (!prefersReduced) {
      lenis = new Lenis({
        duration: 1.05,
        easing: (t: number) => Math.min(1, 1.001 - Math.pow(2, -10 * t)),
        smoothWheel: true,
      });
      lenisRef.current = lenis;
      lenis.on('scroll', ScrollTrigger.update);
      lenisTicker = (time: number) => {
        lenis?.raf(time * 1000);
      };
      gsap.ticker.add(lenisTicker);
      gsap.ticker.lagSmoothing(0);
    }

    const gsapCtx = gsap.context(() => {
      if (prefersReduced) return;

      const frames = frameRefs.current.filter(
        (el): el is HTMLElement => el !== null
      );
      if (showcaseRef.current && frames.length === 4) {
        const tl = gsap.timeline({
          scrollTrigger: {
            trigger: showcaseRef.current,
            start: 'top top',
            end: '+=280%',
            pin: true,
            scrub: 0.65,
            onUpdate: (self: { progress: number }) => {
              const nextIdx = resolveShowcaseStage(self.progress);
              if (nextIdx !== stageIdxRef.current) {
                stageIdxRef.current = nextIdx;
                if (stageTimerRef.current !== null) {
                  window.clearTimeout(stageTimerRef.current);
                }
                stageTimerRef.current = window.setTimeout(() => {
                  stageTimerRef.current = null;
                  setActiveStage(nextIdx);
                }, 90);
              }
            },
          },
        });

        const wipeStarts = [0.25, 1.3, 2.35];
        frames.forEach((frame, i) => {
          if (i === 0) return;
          tl.fromTo(
            frame,
            { clipPath: 'inset(0 0 0 100%)' },
            { clipPath: 'inset(0 0 0 0%)', ease: 'none', duration: 0.8 },
            wipeStarts[i - 1]
          );
        });
        tl.set({}, {}, 3.5);
        showcaseTriggerRef.current = tl.scrollTrigger ?? null;
      }

      if (bentoGridRef.current) {
        gsap.from('.reveal-tile', {
          y: 28,
          scale: 0.97,
          opacity: 0,
          duration: 0.62,
          stagger: 0.08,
          ease: 'power3.out',
          clearProps: 'transform,opacity',
          scrollTrigger: {
            trigger: bentoGridRef.current,
            start: 'top 82%',
            once: true,
          },
        });
      }

      if (cardsGridRef.current) {
        gsap.from('.brand-poster-card', {
          y: 26,
          opacity: 0,
          duration: 0.58,
          stagger: 0.07,
          ease: 'power3.out',
          clearProps: 'transform,opacity',
          scrollTrigger: {
            trigger: cardsGridRef.current,
            start: 'top 84%',
            once: true,
          },
        });
      }
    });

    return () => {
      if (stageTimerRef.current !== null) {
        window.clearTimeout(stageTimerRef.current);
        stageTimerRef.current = null;
      }
      cleanupHeroGl();
      cleanupFaqGl();
      showcaseTriggerRef.current = null;
      gsapCtx.revert();
      if (lenisTicker) gsap.ticker.remove(lenisTicker);
      lenis?.destroy();
      lenisRef.current = null;
    };
  }, []);

  useEffect(() => {
    const isOverlayOpen = drawerOpen || aboutModal !== null;
    if (isOverlayOpen) {
      lenisRef.current?.stop();
      document.documentElement.classList.add('is-drawer-open');
      document.body.classList.add('is-drawer-open');
    } else {
      document.documentElement.classList.remove('is-drawer-open');
      document.body.classList.remove('is-drawer-open');
      lenisRef.current?.start();
    }
    return () => {
      document.documentElement.classList.remove('is-drawer-open');
      document.body.classList.remove('is-drawer-open');
      lenisRef.current?.start();
    };
  }, [aboutModal, drawerOpen]);

  const prevMobileMenuOpenRef = useRef<boolean>(false);

  useEffect(() => {
    // One-time passive touch listener so iOS Safari activates :active press states
    const noop = () => {};
    document.addEventListener('touchstart', noop, { passive: true });
    return () => {
      document.removeEventListener('touchstart', noop);
      if (mobileMenuCloseTimerRef.current !== null) {
        window.clearTimeout(mobileMenuCloseTimerRef.current);
      }
    };
  }, []);

  useEffect(() => {
    if (mobileMenuCloseTimerRef.current !== null) {
      window.clearTimeout(mobileMenuCloseTimerRef.current);
      mobileMenuCloseTimerRef.current = null;
    }
    if (mobileMenuOpen) {
      setMobileMenuClosing(false);
    } else if (prevMobileMenuOpenRef.current) {
      setMobileMenuClosing(true);
      const raw = getComputedStyle(document.documentElement)
        .getPropertyValue('--dropdown-close-dur')
        .trim();
      const closeDur = Number.isFinite(parseFloat(raw)) ? parseFloat(raw) : 150;
      mobileMenuCloseTimerRef.current = window.setTimeout(() => {
        mobileMenuCloseTimerRef.current = null;
        setMobileMenuClosing(false);
      }, closeDur);
    }
    prevMobileMenuOpenRef.current = mobileMenuOpen;
  }, [mobileMenuOpen]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (drawerOpen) setDrawerOpen(false);
        if (mobileMenuOpen) setMobileMenuOpen(false);
      }
    };
    const onPointerDown = (e: PointerEvent) => {
      if (!mobileMenuOpen) return;
      const target = e.target as Node | null;
      if (
        target &&
        !headerRef.current?.contains(target) &&
        !mobileMenuRef.current?.contains(target)
      ) {
        setMobileMenuOpen(false);
      }
    };
    document.addEventListener('keydown', onKeyDown);
    document.addEventListener('pointerdown', onPointerDown);
    return () => {
      document.removeEventListener('keydown', onKeyDown);
      document.removeEventListener('pointerdown', onPointerDown);
    };
  }, [drawerOpen, mobileMenuOpen]);

  const toggleTheme = () => {
    setTheme((prev) => (prev === 'light' ? 'dark' : 'light'));
  };

  const scrollPageTo = useCallback((targetY: number, immediate: boolean) => {
    if (lenisRef.current) {
      lenisRef.current.scrollTo(
        targetY,
        immediate ? { immediate: true } : { duration: 0.45 }
      );
    } else {
      window.scrollTo({
        top: targetY,
        behavior: immediate ? 'instant' : 'smooth',
      });
    }
  }, []);

  const selectStage = (idx: number) => {
    const clamped = Math.max(0, Math.min(showcaseStages.length - 1, idx));
    const trigger = showcaseTriggerRef.current;
    if (trigger) {
      const stageProgress = [0.02, 0.33, 0.64, 0.94][clamped] ?? 0;
      const targetY = trigger.start + (trigger.end - trigger.start) * stageProgress;
      if (lenisRef.current) {
        lenisRef.current.scrollTo(targetY, { duration: 0.72 });
      } else {
        window.scrollTo({ top: targetY, behavior: 'smooth' });
      }
      return;
    }

    stageIdxRef.current = clamped;
    if (stageTimerRef.current !== null) {
      window.clearTimeout(stageTimerRef.current);
    }
    stageTimerRef.current = window.setTimeout(() => {
      stageTimerRef.current = null;
      setActiveStage(clamped);
    }, 90);
    frameRefs.current.forEach((frame, i) => {
      if (!frame) return;
      frame.style.clipPath =
        i <= clamped ? 'inset(0 0 0 0%)' : 'inset(0 0 0 100%)';
    });
  };

  const handleShowcasePointerDown = (e: {
    clientX: number;
    clientY: number;
    target: EventTarget | null;
  }) => {
    const targetEl = e.target as HTMLElement | null;
    if (targetEl?.closest('.showcase-hud')) return;
    swipeStartRef.current = { x: e.clientX, y: e.clientY };
  };

  const handleShowcasePointerUp = (e: { clientX: number; clientY: number }) => {
    const start = swipeStartRef.current;
    swipeStartRef.current = null;
    if (!start) return;
    const dx = e.clientX - start.x;
    const dy = e.clientY - start.y;
    if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy) * 1.35) {
      selectStage(stageIdxRef.current + (dx < 0 ? 1 : -1));
    }
  };

  const handleShowcasePointerCancel = () => {
    swipeStartRef.current = null;
  };


  return (
    <MotionConfig reducedMotion="user">
      <div className="grain-overlay" aria-hidden="true" />

      <header className="site-header" id="site-header" ref={headerRef}>
        <div className="header-inner">
          <a href="#hero" className="brand-lockup" aria-label="Mavo home">
            <MavoLogo variant="horizontal" />
          </a>

          <nav className="header-nav" aria-label="Primary navigation">
            <a href="#showcase" className="nav-link">
              Gallery
            </a>
            <a href="#how-it-works" className="nav-link">
              Workflow
            </a>
            <a href="#brand-cards" className="nav-link">
              Benchmarks
            </a>
            <a href="#craft" className="nav-link">
              System
            </a>
          </nav>

          <div className="header-actions">
            <button
              type="button"
              className="theme-toggle t-icon-swap t-press t-press--icon"
              id="theme-toggle"
              data-state={theme === 'dark' ? 'sun' : 'moon'}
              aria-label={`Switch to ${theme === 'light' ? 'Obsidian dark' : 'Paper light'} mode`}
              title="Switch light or dark theme"
              onClick={toggleTheme}
            >
              <span className="t-icon" data-icon="sun" aria-hidden="true">
                <svg
                  id="theme-icon-sun"
                  width="23"
                  height="23"
                  viewBox="0 0 24 24"
                  fill="none"
                >
                  <circle cx="12" cy="12" r="4" stroke="currentColor" strokeWidth="2" />
                  <path
                    d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                  />
                </svg>
              </span>
              <span className="t-icon" data-icon="moon" aria-hidden="true">
                <svg
                  id="theme-icon-moon"
                  width="23"
                  height="23"
                  viewBox="0 0 24 24"
                  fill="none"
                >
                  <path
                    d="M20.35 15A8.5 8.5 0 0 1 9 3.65 8.5 8.5 0 1 0 20.35 15Z"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </span>
            </button>
            <a
              href="https://github.com/sourish-dutta-sugo/Mavo"
              target="_blank"
              rel="noopener noreferrer"
              className="github-btn"
              id="github-trigger"
              aria-label="Mavo on GitHub"
              title="View on GitHub"
            >
              <svg
                width="25"
                height="25"
                viewBox="0 0 24 24"
                fill="currentColor"
                aria-hidden="true"
              >
                <path
                  fillRule="evenodd"
                  clipRule="evenodd"
                  d="M12 2C6.477 2 2 6.484 2 12.017c0 4.425 2.865 8.18 6.839 9.504.5.092.682-.217.682-.483 0-.237-.008-.868-.013-1.703-2.782.605-3.369-1.343-3.369-1.343-.454-1.158-1.11-1.466-1.11-1.466-.908-.62.069-.608.069-.608 1.003.07 1.53 1.032 1.53 1.032.892 1.53 2.341 1.088 2.91.832.092-.647.35-1.088.636-1.338-2.22-.253-4.555-1.113-4.555-4.951 0-1.093.39-1.988 1.029-2.688-.103-.253-.446-1.272.098-2.65 0 0 .84-.27 2.75 1.026A9.564 9.564 0 0 1 12 6.844a9.59 9.59 0 0 1 2.504.337c1.909-1.296 2.747-1.027 2.747-1.027.546 1.379.202 2.398.1 2.651.64.7 1.028 1.595 1.028 2.688 0 3.848-2.339 4.695-4.566 4.943.359.309.678.92.678 1.855 0 1.338-.012 2.419-.012 2.747 0 .268.18.58.688.482A10.02 10.02 0 0 0 22 12.017C22 6.484 17.522 2 12 2Z"
                />
              </svg>
            </a>
            <button
              type="button"
              className={`mobile-menu-btn${mobileMenuOpen ? ' is-open' : ''}`}
              id="mobile-menu-toggle"
              aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-nav-popover"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
            >
              <svg
                width="21"
                height="21"
                viewBox="0 0 24 24"
                fill="none"
                aria-hidden="true"
              >
                <circle cx="5.2" cy="7" r="1.45" fill="currentColor" />
                <circle cx="5.2" cy="12" r="1.45" fill="currentColor" />
                <circle cx="5.2" cy="17" r="1.45" fill="currentColor" />
                <path
                  d="M9.5 7H19.5M9.5 12H19.5M9.5 17H19.5"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                />
              </svg>
            </button>
            <button
              ref={navDownloadMobileRef}
              type="button"
              className={`nav-download-mobile${showNavDownload ? ' is-visible' : ''}`}
              id="nav-download-mobile"
              aria-label="Download Mavo"
              title="Download Mavo"
              aria-hidden={!showNavDownload}
              tabIndex={showNavDownload ? 0 : -1}
              onClick={() => setDrawerOpen(true)}
            >
              <Download size={20} strokeWidth={2.2} aria-hidden="true" />
            </button>
          </div>
        </div>

        <button
          ref={navDownloadDesktopRef}
          type="button"
          className={`nav-download-pill${showNavDownload ? ' is-visible' : ''}`}
          id="nav-download-desktop"
          aria-label="Download Mavo"
          aria-hidden={!showNavDownload}
          tabIndex={showNavDownload ? 0 : -1}
          onClick={() => setDrawerOpen(true)}
        >
          <Download size={20} strokeWidth={2.25} aria-hidden="true" className="nav-download-icon" />
          <span className="nav-download-label">Download Mavo</span>
        </button>
      </header>

      <div
        id="mobile-nav-popover"
        ref={mobileMenuRef}
        data-origin="top-right"
        className={`mobile-nav-popover t-dropdown${mobileMenuOpen ? ' is-open' : ''}${mobileMenuClosing ? ' is-closing' : ''}`}
        aria-hidden={!mobileMenuOpen}
      >
        <nav aria-label="Mobile navigation">
          <ul className="mobile-nav-list">
            <li>
              <a
                href="#showcase"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                Gallery
              </a>
            </li>
            <li>
              <a
                href="#how-it-works"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                Workflow
              </a>
            </li>
            <li>
              <a
                href="#brand-cards"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                Benchmarks
              </a>
            </li>
            <li>
              <a
                href="#craft"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                System
              </a>
            </li>
          </ul>
        </nav>
      </div>

      <main id="main-content">
        {/* SECTION 1: Asymmetric Split Hero with WebGL2 green contour glow & static interactive Phone/Tablet */}
        <section id="hero" className="hero">
          <canvas
            ref={heroCanvasRef}
            id="hero-gl-canvas"
            className="hero-canvas"
            aria-hidden="true"
          />

          <div className="container hero-grid">
            <motion.div
              className="hero-copy"
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.65, ease: [0.22, 1, 0.36, 1] }}
            >
              <h1 className="hero-title">Momentum, accounted for.</h1>

              <ul className="hero-platforms" aria-label="Platform availability">
                <li className="hero-platform-item">
                  <svg
                    width="17"
                    height="17"
                    viewBox="0 0 24 24"
                    fill="currentColor"
                    aria-hidden="true"
                  >
                    <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24a11.463 11.463 0 0 0-8.94 0L5.65 5.67c-.19-.29-.55-.38-.84-.22-.3.16-.42.54-.26.85L6.4 9.48C3.3 11.25 1.28 14.44 1 18h22c-.28-3.56-2.3-6.75-5.4-8.52ZM7 15.25a1.25 1.25 0 1 1 0-2.5 1.25 1.25 0 0 1 0 2.5Zm10 0a1.25 1.25 0 1 1 0-2.5 1.25 1.25 0 0 1 0 2.5Z" />
                  </svg>
                  <span className="platform-name">Android</span>
                  <span className="platform-sep" aria-hidden="true">·</span>
                  <span className="platform-status platform-status--live">In production</span>
                </li>
                <li className="hero-platform-item">
                  <svg
                    width="16"
                    height="16"
                    viewBox="0 0 24 24"
                    fill="currentColor"
                    aria-hidden="true"
                  >
                    <path d="M16.365 1.43c0 1.14-.493 2.27-1.177 3.08-.744.9-1.99 1.57-2.987 1.57-.12 0-.23-.02-.3-.03-.01-.06-.04-.22-.04-.39 0-1.15.572-2.27 1.206-2.98.804-.94 2.142-1.64 3.248-1.68.03.13.05.28.05.43Zm4.565 15.71c-.03.07-.463 1.58-1.518 3.12-.945 1.34-1.94 2.71-3.43 2.71-1.517 0-1.9-.88-3.63-.88-1.698 0-2.302.91-3.67.91-1.377 0-2.332-1.26-3.428-2.8-1.287-1.82-2.323-4.63-2.323-7.28 0-4.28 2.797-6.55 5.552-6.55 1.448 0 2.675.95 3.6.95.865 0 2.222-1.01 3.902-1.01.613 0 2.886.06 4.374 2.19-.13.09-2.383 1.37-2.383 4.19 0 3.26 2.854 4.42 2.955 4.45Z" />
                  </svg>
                  <span className="platform-name">iOS</span>
                  <span className="platform-sep" aria-hidden="true">·</span>
                  <span className="platform-status">Coming soon</span>
                </li>
                <li className="hero-platform-item">
                  <Monitor size={16} strokeWidth={2.1} aria-hidden="true" />
                  <span className="platform-name">Desktop</span>
                  <span className="platform-sep" aria-hidden="true">·</span>
                  <span className="platform-status">Coming soon</span>
                </li>
              </ul>

              <div className="hero-actions">
                <button
                  ref={heroDownloadBtnRef}
                  type="button"
                  className="btn btn-primary t-press"
                  onClick={() => setDrawerOpen(true)}
                >
                  <Download size={18} strokeWidth={2.2} aria-hidden="true" />
                  <span>Download Mavo</span>
                </button>
              </div>
            </motion.div>

            <motion.div
              className="hero-stage"
              id="hero-stage"
              initial={{ opacity: 0, y: 24, scale: 0.985 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              transition={{ duration: 0.72, delay: 0.08, ease: [0.22, 1, 0.36, 1] }}
            >
              <div className="hero-device-holder" id="hero-device-holder">
                <PhoneFrame
                  theme={theme}
                  device={device}
                  screen={heroScreen}
                  interactive
                  onScreenChange={setHeroScreen}
                  onThemeChange={setTheme}
                  className={device === 'tablet' ? 'hero-tablet' : 'hero-phone'}
                />
              </div>

              {/* Single global device switcher — updates Phone/Tablet across the entire website */}
              <div className="hero-control-bar">
                <div
                  ref={heroSwatchesRef}
                  className="hero-swatches t-tabs"
                  role="radiogroup"
                  aria-label="Choose device preview"
                >
                  <SlidingTabPill
                    containerRef={heroSwatchesRef}
                    activeKey={device}
                    className="hero-swatches-pill"
                  />
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'phone'}
                    className={`swatch-btn t-tab${device === 'phone' ? ' is-active' : ''}`}
                    onClick={() => setDevice('phone')}
                  >
                    Phone
                  </button>
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'tablet'}
                    className={`swatch-btn t-tab${device === 'tablet' ? ' is-active' : ''}`}
                    onClick={() => setDevice('tablet')}
                  >
                    Tablet
                  </button>
                </div>
                <div className="hero-hint-stack">
                  <p className="hero-interactive-hint">
                    <MousePointerClick size={14} strokeWidth={2.1} aria-hidden="true" />
                    <span>Tap inside the screen to navigate</span>
                  </p>
                  <p className="hero-mockup-disclaimer">
                    <TriangleAlert size={13} strokeWidth={2.1} aria-hidden="true" />
                    <span>
                      Mockup preview, not the real app. The actual version is different and even better.
                    </span>
                  </p>
                </div>
              </div>
            </motion.div>
          </div>
        </section>

        {/* SECTION 2: Pinned 4-Stage Apple-Style Scroll Gallery (swipe/scroll only; mockup screen locked) */}
        <section id="showcase" ref={showcaseRef} className="showcase-pin">
          <div
            className="showcase-viewport"
            id="showcase-viewport"
            onPointerDown={handleShowcasePointerDown}
            onPointerUp={handleShowcasePointerUp}
            onPointerCancel={handleShowcasePointerCancel}
          >
            <div className="showcase-frames" id="showcase-frames">
              {showcaseStages.map((stage, i) => (
                <article
                  key={`stage-${i}`}
                  ref={(el: HTMLElement | null) => {
                    frameRefs.current[i] = el;
                  }}
                  className={`showcase-frame ${stage.stageClass}${i === 0 ? ' is-active' : ''}`}
                  data-index={i}
                >
                  <div className="stage-grid-lines" aria-hidden="true" />
                  <div
                    className={`container stage-layout${
                      stage.device === 'tablet' ? ' stage-layout--tablet' : ''
                    }`}
                  >
                    <div className="stage-device-wrap">
                      <div className="stage-pedestal" aria-hidden="true" />
                      <PhoneFrame
                        theme={stage.theme}
                        device={stage.device}
                        screen={stage.screen}
                        className={
                          stage.device === 'tablet' ? 'stage-tablet' : 'stage-phone'
                        }
                      />
                    </div>

                    <div className="stage-copy">
                      <h2 className="stage-title">{stage.title}</h2>
                      <p className="stage-sub">{stage.sub}</p>
                    </div>
                  </div>
                </article>
              ))}
            </div>

            <div className="showcase-hud">
              <div
                className={`container showcase-hud-grid${
                  device === 'tablet' ? ' showcase-hud-grid--tablet' : ''
                }`}
              >
                <div
                  ref={showcaseDotsRef}
                  className="showcase-dots t-tabs"
                  role="tablist"
                  aria-label="App showcase stages"
                >
                  <SlidingTabPill
                    containerRef={showcaseDotsRef}
                    activeKey={`${activeStage}-${device}`}
                    className="showcase-dots-pill"
                  />
                  {showcaseStages.map((stage, i) => (
                    <button
                      key={`stage-dot-${i}`}
                      type="button"
                      role="tab"
                      aria-selected={activeStage === i}
                      className={`stage-dot t-tab${activeStage === i ? ' is-active' : ''}`}
                      aria-label={`View stage ${i + 1}: ${stage.label}`}
                      onClick={() => selectStage(i)}
                    >
                      <span>{`0${i + 1}`}</span>
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* SECTION 2.5: How It Works */}
        <section
          id="how-it-works"
          className="how-section"
          aria-labelledby="how-heading"
        >
          <div className="container">
            <div className="how-wrap">
              <div className="how-header">
                <h2 id="how-heading" className="section-title">
                  How it works.
                </h2>
              </div>

              <ol className="how-pointer-list" aria-label="How Mavo works steps">
                {HOW_IT_WORKS_STEPS.map((step, idx) => (
                  <li key={step.id} className="how-pointer-item">
                    <span className="how-pointer-num" aria-hidden="true">
                      {idx + 1})
                    </span>
                    <div className="how-pointer-body">
                      <h3 className="how-pointer-title">{step.title}</h3>
                      <ul className="how-subpointer-list">
                        {step.points.map((pt) => (
                          <li key={pt.text} className="how-subpointer-item">
                            {pt.label && (
                              <strong className="how-subpointer-label">{pt.label}: </strong>
                            )}
                            <span>{pt.text}</span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  </li>
                ))}
              </ol>
            </div>
          </div>
        </section>

        {/* SECTION 3: Four Brand Cards directly from Mavo brand-book.html */}
        <section id="brand-cards" className="brand-cards-section">
          <div className="container">
            <div className="brand-cards-header">
              <div>
                <h2 className="section-title">Built for the real shop.</h2>
              </div>
            </div>

            <div className="brand-cards-grid" ref={cardsGridRef}>
              {BRAND_POSTER_CARDS.map((card) => (
                <article
                  key={card.id}
                  className={`brand-poster-card brand-poster-card--${card.tone}`}
                >
                  <div className="poster-body poster-body--clean">
                    <h3 className="poster-title">
                      {card.title}{' '}
                      {card.highlight && (
                        <span className="poster-highlight">{card.highlight}</span>
                      )}
                    </h3>

                    {card.id === 'plain-card' ? (
                      <ActualDataRadarChart />
                    ) : card.id === 'counter-card' ? (
                      <MightRadialChart />
                    ) : card.id === 'free-card' ? (
                      <UsabilityGaugeChart value={94} brandLabel="Mavo" />
                    ) : card.id === 'businesses-card' ? (
                      <TreemapContoursChart theme={theme} />
                    ) : (
                      <p className="poster-text">{card.body}</p>
                    )}
                  </div>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* SECTION 4: Single Billing Ledger Card (Plain over clever) */}
        <section id="craft" className="bento-section">
          <div className="container">
            <div className="section-header-stack section-header-center">
              <h2 className="section-title">The number is the interface.</h2>
            </div>

            <div className="bento-grid bento-grid--single" ref={bentoGridRef}>
              <article className="bento-tile bento-ledger-tile reveal-tile">
                <div className="ledger-showcase">
                  <div className="ledger-header-row">
                    <div>
                      <span className="ledger-eyebrow">{currentLedger.eyebrow}</span>
                      <h3 className="ledger-party">{currentLedger.party}</h3>
                    </div>
                    <img
                      src={BRAND_LOGOS.submark}
                      alt=""
                      aria-hidden="true"
                      className="ledger-submark"
                      width={34}
                      height={34}
                      loading="lazy"
                      decoding="async"
                    />
                  </div>

                  <div
                    ref={ledgerTabsRef}
                    className="ledger-tabs t-tabs"
                    role="tablist"
                    aria-label="Voucher ledger examples"
                  >
                    <SlidingTabPill
                      containerRef={ledgerTabsRef}
                      activeKey={activeLedgerTab}
                      className="ledger-tabs-pill"
                    />
                    {SYSTEM_VOUCHER_TABS.map((tab) => (
                      <button
                        key={tab.id}
                        type="button"
                        role="tab"
                        aria-selected={activeLedgerTab === tab.id}
                        className={`ledger-tab t-tab${activeLedgerTab === tab.id ? ' is-active' : ''}`}
                        onClick={() => setActiveLedgerTab(tab.id)}
                      >
                        {tab.label}
                      </button>
                    ))}
                  </div>

                  <div
                    className="ledger-table"
                    role="tabpanel"
                    aria-label={`${currentLedger.label} ledger`}
                  >
                    <div className="ledger-row ledger-row-head">
                      <span>Item &amp; detail</span>
                      <span className="num-right">Amount</span>
                    </div>
                    {currentLedger.entries.map((row) => (
                      <div key={row.label} className="ledger-row">
                        <div>
                          <div className="ledger-row-name">{row.label}</div>
                          <div className="ledger-row-meta">{row.meta}</div>
                        </div>
                        <span className="ledger-row-amt">
                          {formatINR(row.amount, Boolean(row.showPlus))}
                        </span>
                      </div>
                    ))}
                  </div>

                  <div className="ledger-total-strip">
                    <span>{currentLedger.totalLabel}</span>
                    <span className="ledger-total-value">
                      {formatINR(computeLedgerTotal(currentLedger.entries))}
                    </span>
                  </div>
                </div>

                <div className="bento-footer bento-footer-light">
                  <h3 className="bento-title">Plain over clever</h3>
                  <p className="bento-sub">
                    Tabular ₹ figures, GST breakdown and clean voucher numbers that never jump columns.
                  </p>
                </div>
              </article>
            </div>
          </div>
        </section>


        {/* SECTION 5.5: About Section (Clean list opening individual pop-ups) */}
        <section id="about" className="about-section" aria-labelledby="about-heading">
          <div className="container">
            <div className="about-wrap">
              <div className="about-header">
                <h2 id="about-heading" className="section-title">
                  About.
                </h2>
              </div>

              <ul className="about-list" aria-label="About Mavo documents">
                <li className="about-list-item">
                  <button
                    type="button"
                    className="about-list-row"
                    data-testid="about-open-owner"
                    onClick={() => setAboutModal('owner')}
                  >
                    <span className="about-list-title">Owner's Declaration</span>
                    <ChevronRight size={19} strokeWidth={2.2} aria-hidden="true" />
                  </button>
                </li>
                <li className="about-list-item">
                  <button
                    type="button"
                    className="about-list-row"
                    data-testid="about-open-terms"
                    onClick={() => setAboutModal('terms')}
                  >
                    <span className="about-list-title">Terms and Conditions</span>
                    <ChevronRight size={19} strokeWidth={2.2} aria-hidden="true" />
                  </button>
                </li>
                <li className="about-list-item">
                  <button
                    type="button"
                    className="about-list-row"
                    data-testid="about-open-privacy"
                    onClick={() => setAboutModal('privacy')}
                  >
                    <span className="about-list-title">Privacy Policy</span>
                    <ChevronRight size={19} strokeWidth={2.2} aria-hidden="true" />
                  </button>
                </li>
                <li className="about-list-item">
                  <button
                    type="button"
                    className="about-list-row"
                    data-testid="about-open-changelog"
                    onClick={() => setAboutModal('changelog')}
                  >
                    <span className="about-list-title">Change Log</span>
                    <ChevronRight size={19} strokeWidth={2.2} aria-hidden="true" />
                  </button>
                </li>
              </ul>
            </div>
          </div>
        </section>

        {/* SECTION 5.5: Frequently Asked Questions (Hero contour canvas + glass cards) */}
        <section id="faq" className="faq-section" aria-labelledby="faq-heading">
          <canvas
            ref={faqCanvasRef}
            id="faq-gl-canvas"
            className="faq-canvas"
            aria-hidden="true"
          />

          <div className="container faq-container">
            <div className="faq-layout">
              <motion.div
                className="faq-header"
                initial={{ opacity: 0, y: 18 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, amount: 0.2 }}
                transition={{ duration: 0.5, ease: [0.22, 1, 0.36, 1] }}
              >
                <h2 id="faq-heading" className="section-title">
                  FAQs.
                </h2>
              </motion.div>

              <ul className="faq-list" aria-label="Frequently asked questions">
                {MAVO_FAQS.map((item) => {
                  const isOpen = openFaqId === item.id;
                  const triggerId = `faq-trigger-${item.id}`;
                  const panelId = `faq-panel-${item.id}`;

                  return (
                    <li
                      key={item.id}
                      className={`faq-item t-acc${isOpen ? ' is-open' : ''}`}
                      data-open={isOpen ? 'true' : 'false'}
                    >
                      <button
                        id={triggerId}
                        type="button"
                        className="faq-trigger"
                        aria-expanded={isOpen}
                        aria-controls={panelId}
                        data-testid={`faq-trigger-${item.id}`}
                        onClick={() =>
                          setOpenFaqId((prev) => (prev === item.id ? null : item.id))
                        }
                      >
                        <span className="faq-question">{item.question}</span>
                        <span className="faq-chevron-wrap" aria-hidden="true">
                          <ChevronDown
                            size={18}
                            strokeWidth={2.4}
                            className="faq-chevron t-acc-chevron"
                          />
                        </span>
                      </button>

                      <div
                        id={panelId}
                        role="region"
                        aria-labelledby={triggerId}
                        className="faq-panel t-acc-panel"
                        aria-hidden={!isOpen}
                      >
                        <div className="faq-panel-inner t-acc-panel-inner">
                          <p className="faq-answer">{item.answer}</p>
                        </div>
                      </div>
                    </li>
                  );
                })}
              </ul>
            </div>
          </div>
        </section>

        {/* SECTION 5.75: Send Feedback (Bugs, Glitches & Ideas) — directly below FAQs */}
        <section id="feedback" className="feedback-section" aria-labelledby="feedback-heading">
          <div className="container">
            <div className="feedback-wrap">
              <motion.div
                className="feedback-header"
                initial={{ opacity: 0, y: 18 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, amount: 0.2 }}
                transition={{ duration: 0.5, ease: [0.22, 1, 0.36, 1] }}
              >
                <h2 id="feedback-heading" className="section-title">
                  Send feedback.
                </h2>
              </motion.div>

              <motion.div
                className="feedback-card"
                initial={{ opacity: 0, y: 20 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, amount: 0.16 }}
                transition={{ duration: 0.52, delay: 0.06, ease: [0.22, 1, 0.36, 1] }}
              >
                <AnimatePresence mode="wait">
                  {feedbackSubmitted && submittedReport ? (
                    <motion.div
                      key="feedback-success"
                      className="feedback-success"
                      role="status"
                      initial={{ opacity: 0, scale: 0.96, y: 8 }}
                      animate={{ opacity: 1, scale: 1, y: 0 }}
                      exit={{ opacity: 0, scale: 0.96, y: -6 }}
                      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
                    >
                      <div className="feedback-success-icon" aria-hidden="true">
                        <span className="t-success-check" data-state="in">
                          <svg
                            width="26"
                            height="26"
                            viewBox="0 0 24 24"
                            fill="none"
                          >
                            <path
                              d="M5 12.5L9.5 17L19 7.5"
                              stroke="currentColor"
                              strokeWidth="2.8"
                              strokeLinecap="round"
                              strokeLinejoin="round"
                            />
                          </svg>
                        </span>
                      </div>
                      <h3 className="feedback-success-title">Sent to Mavo Gmail!</h3>
                      <p className="feedback-success-sub">
                        Submitted &ldquo;{submittedReport.headline}&rdquo; directly to{' '}
                        <strong>{OWNER_FEEDBACK_EMAIL}</strong>. We review every bug report, visual glitch, and idea to improve Mavo.
                      </p>
                      <div className="feedback-success-actions">
                        <button
                          type="button"
                          className="btn btn-primary t-press"
                          onClick={() => {
                            setFeedbackSubmitted(false);
                            setSubmittedReport(null);
                            setFeedbackError(null);
                            setFeedbackText('');
                            setFeedbackContact('');
                          }}
                        >
                          Send another report
                        </button>
                      </div>
                    </motion.div>
                  ) : (
                    <motion.form
                      key="feedback-form"
                      className="feedback-form"
                      initial={{ opacity: 0, y: 8 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: -8 }}
                      transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
                      onSubmit={async (e) => {
                        e.preventDefault();
                        if (feedbackSubmitting || !feedbackText.trim()) return;
                        setFeedbackSubmitting(true);
                        setFeedbackError(null);
                        const result = await submitFeedbackToOwnerGmail({
                          kind: feedbackKind,
                          message: feedbackText,
                          contact: feedbackContact,
                        });
                        setFeedbackSubmitting(false);
                        if (result.ok) {
                          setSubmittedReport(result.formatted);
                          setFeedbackSubmitted(true);
                        } else {
                          setFeedbackError(
                            result.error ??
                              'Could not complete direct submission right now.'
                          );
                        }
                      }}
                    >
                      <div className="feedback-types" role="radiogroup" aria-label="Feedback type">
                        {(
                          [
                            { id: 'bug', label: 'Bug Report' },
                            { id: 'glitch', label: 'Visual Glitch' },
                            { id: 'idea', label: 'New Idea' },
                          ] as const
                        ).map((opt) => {
                          const isActive = feedbackKind === opt.id;
                          return (
                            <button
                              key={opt.id}
                              type="button"
                              role="radio"
                              aria-checked={isActive}
                              className={`feedback-type-btn${isActive ? ' is-active' : ''}`}
                              onClick={() => setFeedbackKind(opt.id)}
                            >
                              {isActive && (
                                <motion.span
                                  layoutId="feedbackTypePill"
                                  className="feedback-type-pill"
                                  transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
                                  aria-hidden="true"
                                />
                              )}
                              <span className="feedback-type-label">{opt.label}</span>
                            </button>
                          );
                        })}
                      </div>

                      <div className="feedback-field">
                        <label htmlFor="feedback-input" className="feedback-label">
                          Describe what you experienced or suggested:
                        </label>
                        <textarea
                          id="feedback-input"
                          rows={4}
                          className="feedback-textarea"
                          placeholder="Type bug details, steps to reproduce, or feature suggestions..."
                          value={feedbackText}
                          onChange={(e) => {
                            setFeedbackText(e.target.value);
                            if (feedbackError) setFeedbackError(null);
                          }}
                          required
                        />
                      </div>

                      <div className="feedback-field">
                        <label htmlFor="feedback-contact" className="feedback-label">
                          Your username, email, or mobile (optional):
                        </label>
                        <input
                          id="feedback-contact"
                          type="text"
                          className="feedback-input"
                          placeholder="Your name, name@example.com, or +91..."
                          value={feedbackContact}
                          onChange={(e) => setFeedbackContact(e.target.value)}
                        />
                      </div>

                      {feedbackError && (
                        <div className="feedback-error-box" role="alert">
                          <p className="feedback-error-text">{feedbackError}</p>
                          <div className="feedback-error-actions">
                            <a
                              href={
                                formatFeedbackEmail({
                                  kind: feedbackKind,
                                  message: feedbackText,
                                  contact: feedbackContact,
                                }).gmailComposeHref
                              }
                              target="_blank"
                              rel="noopener noreferrer"
                              className="feedback-gmail-link"
                            >
                              Send directly in Gmail ({OWNER_FEEDBACK_EMAIL})
                            </a>
                            <a
                              href={
                                formatFeedbackEmail({
                                  kind: feedbackKind,
                                  message: feedbackText,
                                  contact: feedbackContact,
                                }).mailtoHref
                              }
                              className="feedback-gmail-link"
                            >
                              Open Email App
                            </a>
                          </div>
                        </div>
                      )}

                      <div className="feedback-actions">
                        <button
                          type="submit"
                          className="btn btn-primary t-press"
                          disabled={feedbackSubmitting}
                        >
                          <Send size={16} strokeWidth={2.2} aria-hidden="true" />
                          <span>
                            {feedbackSubmitting ? 'Sending to Gmail...' : 'Submit Report'}
                          </span>
                        </button>
                      </div>
                    </motion.form>
                  )}
                </AnimatePresence>
              </motion.div>
            </div>
          </div>
        </section>

        {/* SECTION 6: Outdoor Hoarding Billboard from Mavo brand-book.html */}
        <section id="hoarding" className="hoarding-section" aria-label="Mavo brand statement">
          <div className="container">
            <motion.div
              className="hoarding-wrap"
              initial={{ opacity: 0, y: 26 }}
              whileInView={{ opacity: 1, y: 0 }}
              viewport={{ once: true, amount: 0.2 }}
              transition={{ duration: 0.62, ease: [0.22, 1, 0.36, 1] }}
            >
              <div className="hoarding-board">
                <div className="hoarding-copy">
                  <h2 className="hoarding-title">
                    Your books,
                    <br />
                    not your homework<span className="hoarding-dot">.</span>
                  </h2>
                  <p className="hoarding-sub">
                    Billing · Stock · Parties · Payments, free at the core.
                  </p>
                </div>

                <div className="hoarding-brand">
                  <img
                    src={BRAND_LOGOS.icon}
                    alt=""
                    aria-hidden="true"
                    className="hoarding-mark"
                    width={64}
                    height={64}
                    loading="lazy"
                    decoding="async"
                  />
                  <div className="hoarding-wordmark">Mavo</div>
                </div>
              </div>
              <div className="hoarding-posts" aria-hidden="true">
                <span className="hoarding-post" />
                <span className="hoarding-post" />
              </div>
            </motion.div>
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <div className="container footer-inner">
          <div className="footer-left">
            <MavoLogo variant="horizontal" />
            <span className="footer-dot" aria-hidden="true">·</span>
            <span className="footer-tag">Record. Transact. Grow.</span>
          </div>

          <div className="footer-socials" aria-label="Contact and links">
            <a
              href="https://www.linkedin.com/in/sourishduttasugo"
              target="_blank"
              rel="noopener noreferrer"
              className="footer-social-link"
              aria-label="LinkedIn"
              title="LinkedIn"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M19 3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h14m-.5 15.5v-5.3a3.26 3.26 0 0 0-3.26-3.26c-.85 0-1.84.52-2.28 1.3v-1.11h-2.79v8.37h2.79v-4.93c0-.77.62-1.4 1.39-1.4a1.4 1.4 0 0 1 1.4 1.4v4.93h2.75M6.88 8.56a1.68 1.68 0 0 0 1.68-1.68c0-.93-.75-1.69-1.68-1.69a1.69 1.69 0 0 0-1.69 1.69c0 .93.76 1.68 1.69 1.68m1.39 9.94v-8.37H5.5v8.37h2.77Z" />
              </svg>
            </a>
            <a
              href={`mailto:${OWNER_FEEDBACK_EMAIL}`}
              className="footer-social-link"
              aria-label="Email"
              title="Email"
            >
              <Mail size={19} strokeWidth={2.1} aria-hidden="true" />
            </a>
            <a
              href="https://github.com/sourish-dutta-sugo"
              target="_blank"
              rel="noopener noreferrer"
              className="footer-social-link"
              aria-label="GitHub"
              title="GitHub"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M12 0C5.37 0 0 5.37 0 12c0 5.31 3.435 9.795 8.205 11.385.6.105.825-.255.825-.57 0-.285-.015-1.23-.015-2.235-3.015.555-3.795-.735-4.035-1.41-.135-.345-.72-1.41-1.23-1.695-.42-.225-1.02-.78-.015-.795.945-.015 1.62.87 1.845 1.23 1.08 1.815 2.805 1.305 3.495.99.105-.78.42-1.305.765-1.605-2.67-.3-5.46-1.335-5.46-5.925 0-1.305.465-2.385 1.23-3.225-.12-.3-.54-1.53.12-3.18 0 0 1.005-.315 3.3 1.23.96-.27 1.98-.405 3-.405s2.04.135 3 .405c2.295-1.56 3.3-1.23 3.3-1.23.66 1.65.24 2.88.12 3.18.765.84 1.23 1.905 1.23 3.225 0 4.605-2.805 5.625-5.475 5.925.435.375.81 1.095.81 2.22 0 1.605-.015 2.895-.015 3.3 0 .315.225.69.825.57A12.02 12.02 0 0 0 24 12c0-6.63-5.37-12-12-12Z" />
              </svg>
            </a>
          </div>

          <div className="footer-right">
            <span className="footer-copy">Made in India · © 2026 Mavo</span>
          </div>
        </div>
      </footer>

      {MASCOT_ENABLED && (
        <MavoMascot
          name="Sugo"
          theme={theme}
          mood={mascotGuide.mood}
          gesture={mascotGuide.gesture}
          size={116}
          draggable
          interactive
          drawerOpen={drawerOpen}
          activeSection={activeSection}
          showNote
          noteKicker={mascotGuide.kicker}
          noteText={showExtraTip ? mascotGuide.extraTip : mascotGuide.summary}
          onInteract={() => setShowExtraTip((prev) => !prev)}
        />
      )}

      <AboutModal
        activeDoc={aboutModal}
        onClose={() => setAboutModal(null)}
      />

      <SetupDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
      />

      <RightScrollWheel
        onScrollTo={scrollPageTo}
        locked={drawerOpen || aboutModal !== null}
        sectionIds={SECTION_TICK_IDS}
      />
    </MotionConfig>
  );
}
