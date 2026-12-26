import { useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import Lenis from 'lenis';
import { AnimatePresence, MotionConfig, motion } from 'motion/react';
import { ChevronDown, ChevronRight, Download, Mail, Monitor, MousePointerClick, Send, TriangleAlert } from 'lucide-react';
import { initHeroCanvas } from './webgl/heroCanvas';
import { AboutModal, type AboutModalId } from './components/AboutModal';
import { MavoLogo } from './components/MavoLogo';
import { PhoneFrame } from './components/PhoneFrame';
import { SetupDrawer } from './components/SetupDrawer';
import {
  MavoMascot,
  resolveMascotSectionGuide,
  type WebsiteSectionId,
} from './mascot';
import {
  BRAND_LOGOS,
  BRAND_POSTER_CARDS,
  BUSINESS_EDITIONS,
  HOW_IT_WORKS_STEPS,
  MAVO_FAQS,
  SYSTEM_VOUCHER_TABS,
  clampSplitPercentage,
  computeCardPointerMetrics,
  computeLedgerTotal,
  formatINR,
  getShowcaseStages,
  resolveShowcaseStage,
  type DeviceMode,
  type ScreenId,
  type SystemVoucherTabId,
  type ThemeMode,
} from './data/mavoConfig';

gsap.registerPlugin(ScrollTrigger);

export default function App() {
  const [theme, setTheme] = useState<ThemeMode>('light');
  const [device, setDevice] = useState<DeviceMode>('phone');
  const [heroScreen, setHeroScreen] = useState<ScreenId>('dashboard');
  const [activeStage, setActiveStage] = useState<number>(0);
  const [activeLedgerTab, setActiveLedgerTab] = useState<SystemVoucherTabId>('sale');
  const [splitPct, setSplitPct] = useState<number>(50);
  const [splitAnimate, setSplitAnimate] = useState<boolean>(false);
  const [drawerOpen, setDrawerOpen] = useState<boolean>(false);
  const [aboutModal, setAboutModal] = useState<AboutModalId | null>(null);
  const [mobileMenuOpen, setMobileMenuOpen] = useState<boolean>(false);
  const [activeSection, setActiveSection] = useState<WebsiteSectionId>('hero');
  const [showExtraTip, setShowExtraTip] = useState<boolean>(false);
  const [openFaqId, setOpenFaqId] = useState<string | null>(MAVO_FAQS[0]?.id ?? null);
  const [feedbackKind, setFeedbackKind] = useState<'bug' | 'glitch' | 'idea'>('bug');
  const [feedbackText, setFeedbackText] = useState<string>('');
  const [feedbackContact, setFeedbackContact] = useState<string>('');
  const [feedbackSubmitted, setFeedbackSubmitted] = useState<boolean>(false);

  const headerRef = useRef<HTMLElement | null>(null);
  const mobileMenuRef = useRef<HTMLDivElement | null>(null);
  const heroCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const faqCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const showcaseRef = useRef<HTMLElement | null>(null);
  const frameRefs = useRef<(HTMLElement | null)[]>([]);
  const bentoGridRef = useRef<HTMLDivElement | null>(null);
  const cardsGridRef = useRef<HTMLDivElement | null>(null);
  const compWrapRef = useRef<HTMLDivElement | null>(null);
  const lenisRef = useRef<InstanceType<typeof Lenis> | null>(null);
  const showcaseTriggerRef = useRef<ScrollTrigger | null>(null);
  const swipeStartRef = useRef<{ x: number; y: number } | null>(null);
  const isDraggingRef = useRef<boolean>(false);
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
      'compare',
      'craft',
      'brand-cards',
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

      setActiveSection((prev) => (prev === resolved ? prev : resolved));
    };

    detectActiveSection();
    window.addEventListener('scroll', detectActiveSection, { passive: true });
    window.addEventListener('resize', detectActiveSection);
    return () => {
      window.removeEventListener('scroll', detectActiveSection);
      window.removeEventListener('resize', detectActiveSection);
    };
  }, []);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    // Keep the Light/Dark slider synced to dark mode when user enables dark mode
    setSplitAnimate(true);
    setSplitPct(theme === 'dark' ? 0 : 50);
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

      // Scroll-wheel / scroll reveals for every section not already animated above.
      gsap.utils.toArray<HTMLElement>('[data-reveal]').forEach((el) => {
        gsap.fromTo(
          el,
          { y: 34, opacity: 0 },
          {
            y: 0,
            opacity: 1,
            duration: 0.8,
            ease: 'power3.out',
            clearProps: 'transform',
            scrollTrigger: { trigger: el, start: 'top 86%', once: true },
          }
        );
      });

      // Hoarding board drifts up as it enters (scroll-scrubbed, not a one-shot).
      if (document.querySelector('.hoarding-board')) {
        gsap.fromTo(
          '.hoarding-board',
          { y: 56, scale: 0.97 },
          {
            y: 0,
            scale: 1,
            ease: 'none',
            scrollTrigger: {
              trigger: '.hoarding-section',
              start: 'top 85%',
              end: 'top 35%',
              scrub: 0.6,
            },
          }
        );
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

  const updateSplit = (pct: number, animate: boolean) => {
    setSplitAnimate(animate);
    setSplitPct(clampSplitPercentage(pct));
  };

  const handleCompPointerDown = (e: {
    currentTarget: HTMLDivElement;
    pointerId: number;
    clientX: number;
  }) => {
    isDraggingRef.current = true;
    e.currentTarget.setPointerCapture(e.pointerId);
    const rect = e.currentTarget.getBoundingClientRect();
    updateSplit(((e.clientX - rect.left) / rect.width) * 100, false);
  };

  const handleCompPointerMove = (e: {
    currentTarget: HTMLDivElement;
    clientX: number;
  }) => {
    if (!isDraggingRef.current) return;
    const rect = e.currentTarget.getBoundingClientRect();
    updateSplit(((e.clientX - rect.left) / rect.width) * 100, false);
  };

  const handleCompPointerUp = () => {
    isDraggingRef.current = false;
  };

  const handleCardPointerMove = (e: {
    currentTarget: HTMLElement;
    clientX: number;
    clientY: number;
  }) => {
    const el = e.currentTarget;
    const metrics = computeCardPointerMetrics(
      e.clientX,
      e.clientY,
      el.getBoundingClientRect()
    );
    el.dataset.pointerActive = 'true';
    el.style.setProperty('--card-mx', metrics.mxPct);
    el.style.setProperty('--card-my', metrics.myPct);
    el.style.setProperty('--card-sx', `${metrics.shadowX}px`);
    el.style.setProperty('--card-sy', `${metrics.shadowY}px`);
    el.style.setProperty('--card-rx', `${metrics.tiltX}deg`);
    el.style.setProperty('--card-ry', `${metrics.tiltY}deg`);
  };

  const handleCardPointerReset = (e: { currentTarget: HTMLElement }) => {
    const el = e.currentTarget;
    el.dataset.pointerActive = 'false';
    el.style.setProperty('--card-sx', '0px');
    el.style.setProperty('--card-sy', '0px');
    el.style.setProperty('--card-rx', '0deg');
    el.style.setProperty('--card-ry', '0deg');
  };

  return (
    <MotionConfig reducedMotion="user">
    <>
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
            <a href="#compare" className="nav-link">
              Themes
            </a>
            <a href="#craft" className="nav-link">
              System
            </a>
            <a href="#brand-cards" className="nav-link">
              Brand
            </a>
          </nav>

          <div className="header-actions">
            <button
              type="button"
              className="icon-btn glass-btn theme-toggle"
              id="theme-toggle"
              aria-label={`Switch to ${theme === 'light' ? 'Obsidian dark' : 'Paper light'} mode`}
              title="Switch light or dark theme"
              onClick={toggleTheme}
            >
              <svg
                id="theme-icon-sun"
                width="17"
                height="17"
                viewBox="0 0 24 24"
                fill="none"
                aria-hidden="true"
              >
                <circle cx="12" cy="12" r="4" stroke="currentColor" strokeWidth="1.9" />
                <path
                  d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41"
                  stroke="currentColor"
                  strokeWidth="1.9"
                  strokeLinecap="round"
                />
              </svg>
              <svg
                id="theme-icon-moon"
                width="17"
                height="17"
                viewBox="0 0 24 24"
                fill="none"
                aria-hidden="true"
              >
                <path
                  d="M20.35 15A8.5 8.5 0 0 1 9 3.65 8.5 8.5 0 1 0 20.35 15Z"
                  stroke="currentColor"
                  strokeWidth="1.9"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </button>
            <a
              href="https://github.com"
              target="_blank"
              rel="noopener noreferrer"
              className="icon-btn glass-btn github-btn"
              id="github-trigger"
              aria-label="Mavo on GitHub"
              title="View on GitHub"
            >
              <svg
                width="18"
                height="18"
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
              className={`icon-btn glass-btn mobile-menu-btn${mobileMenuOpen ? ' is-open' : ''}`}
              id="mobile-menu-toggle"
              aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-nav-popover"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
            >
              <svg
                width="17"
                height="17"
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
          </div>
        </div>
      </header>

      <div
        id="mobile-nav-popover"
        ref={mobileMenuRef}
        className={`mobile-nav-popover${mobileMenuOpen ? ' is-open' : ''}`}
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
                href="#compare"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                Themes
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
            <li>
              <a
                href="#brand-cards"
                className="mobile-nav-link"
                tabIndex={mobileMenuOpen ? 0 : -1}
                onClick={() => setMobileMenuOpen(false)}
              >
                Brand
              </a>
            </li>
          </ul>
        </nav>
      </div>

      <main>
        {/* SECTION 1: Asymmetric Split Hero with WebGL2 green contour glow & static interactive Phone/Tablet */}
        <section id="hero" className="hero">
          <canvas
            ref={heroCanvasRef}
            id="hero-gl-canvas"
            className="hero-canvas"
            aria-hidden="true"
          />

          <div className="container hero-grid">
            <div className="hero-copy">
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
                  type="button"
                  className="btn btn-primary"
                  onClick={() => setDrawerOpen(true)}
                >
                  <Download size={18} strokeWidth={2.2} aria-hidden="true" />
                  <span>Download Mavo</span>
                </button>
              </div>
            </div>

            <div className="hero-stage" id="hero-stage">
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
                  className="hero-swatches"
                  role="radiogroup"
                  aria-label="Choose device preview"
                >
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'phone'}
                    className={`swatch-btn${device === 'phone' ? ' is-active' : ''}`}
                    onClick={() => setDevice('phone')}
                  >
                    Phone
                  </button>
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'tablet'}
                    className={`swatch-btn${device === 'tablet' ? ' is-active' : ''}`}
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
                      Mockup preview, not the real app — the actual version is different and even better.
                    </span>
                  </p>
                </div>
              </div>
            </div>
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
                      <div className="stage-meta">
                        <span>{stage.metaLeft}</span>
                        <span aria-hidden="true">·</span>
                        <span>{stage.metaRight}</span>
                      </div>
                    </div>
                  </div>
                </article>
              ))}
            </div>

            <div className="showcase-hud">
              <div
                className="showcase-dots"
                role="tablist"
                aria-label="App showcase stages"
              >
                {showcaseStages.map((stage, i) => (
                  <button
                    key={`stage-dot-${i}`}
                    type="button"
                    role="tab"
                    aria-selected={activeStage === i}
                    className={`stage-dot${activeStage === i ? ' is-active' : ''}`}
                    aria-label={`View stage ${i + 1}: ${stage.label}`}
                    onClick={() => selectStage(i)}
                  >
                    <span>{`0${i + 1}`}</span>
                  </button>
                ))}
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
              <div className="how-header" data-reveal>
                <h2 id="how-heading" className="section-title">
                  How it works.
                </h2>
                <p className="section-sub">
                  Four straightforward steps from download to balanced daily books — built for real Indian counters.
                </p>
              </div>

              <ol className="how-grid" aria-label="How Mavo works steps">
                {HOW_IT_WORKS_STEPS.map((step) => (
                  <li key={step.id} className="how-step-card" data-reveal>
                    <h3 className="how-step-title">{step.title}</h3>
                    <p className="how-step-desc">{step.description}</p>
                  </li>
                ))}
              </ol>
            </div>
          </div>
        </section>

        {/* SECTION 3: Interactive Light (Paper) vs Dark (Obsidian) Comparison Slider */}
        <section id="compare" className="thermal-section">
          <div className="container thermal-grid">
            <div className="thermal-copy" data-reveal>
              <h2 className="section-title">Day Paper and night Obsidian.</h2>
              <p className="section-sub">
                Paper stays sharp in bright shop daylight. Slide to Obsidian for a
                calm, low-glare dark mode designed separately for late-night closing.
              </p>

              <div className="compare-controls">
                <div
                  className="hero-swatches compare-device-pills"
                  role="radiogroup"
                  aria-label="Choose comparison device"
                >
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'phone'}
                    className={`swatch-btn${device === 'phone' ? ' is-active' : ''}`}
                    onClick={() => setDevice('phone')}
                  >
                    Phone
                  </button>
                  <button
                    type="button"
                    role="radio"
                    aria-checked={device === 'tablet'}
                    className={`swatch-btn${device === 'tablet' ? ' is-active' : ''}`}
                    onClick={() => setDevice('tablet')}
                  >
                    Tablet
                  </button>
                </div>
              </div>
            </div>

            <div
              className="comparison-wrap comparison-wrap--themes"
              data-reveal
              ref={compWrapRef}
              id="comparison-wrap"
              data-testid="screen-comparison-slider"
              onPointerDown={handleCompPointerDown}
              onPointerMove={handleCompPointerMove}
              onPointerUp={handleCompPointerUp}
              onPointerCancel={handleCompPointerUp}
            >
              {/* Right / under layer: Dark Obsidian */}
              <div className="comparison-layer comparison-under-dark">
                <span className="comp-corner-label comp-corner-right comp-label-dark">
                  Obsidian · Dark
                </span>
                <PhoneFrame
                  theme="dark"
                  device={device}
                  screen={heroScreen}
                  syncScreen
                  className={device === 'tablet' ? 'comp-tablet' : 'comp-phone'}
                />
              </div>

              {/* Left / clipped layer: Light Paper */}
              <div
                className="comparison-layer comparison-over-light"
                id="comparison-cold"
                style={{
                  clipPath: `inset(0 ${100 - splitPct}% 0 0)`,
                  transition: splitAnimate
                    ? 'clip-path 380ms var(--ease-out)'
                    : 'none',
                }}
              >
                <span className="comp-corner-label comp-corner-left comp-label-light">
                  Paper · Light
                </span>
                <PhoneFrame
                  theme="light"
                  device={device}
                  screen={heroScreen}
                  syncScreen
                  className={device === 'tablet' ? 'comp-tablet' : 'comp-phone'}
                />
              </div>

              <div
                className={`comparison-handle${
                  splitPct <= 2 || splitPct >= 98 ? ' is-edge' : ''
                }`}
                id="comparison-handle"
                role="slider"
                tabIndex={0}
                aria-label="Compare Light Paper mode and Dark Obsidian mode"
                aria-valuemin={0}
                aria-valuemax={100}
                aria-valuenow={Math.round(splitPct)}
                style={{
                  left: `clamp(22px, ${splitPct}%, calc(100% - 22px))`,
                  transition: splitAnimate
                    ? 'left 380ms var(--ease-out)'
                    : 'none',
                }}
                onKeyDown={(e) => {
                  if (e.key === 'ArrowLeft') updateSplit(splitPct - 8, true);
                  if (e.key === 'ArrowRight') updateSplit(splitPct + 8, true);
                }}
              >
                <div className="handle-line" />
                <div className="handle-knob" aria-hidden="true">
                  <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
                    <path
                      d="M9 18l-6-6 6-6M15 6l6 6-6 6"
                      stroke="currentColor"
                      strokeWidth="2.1"
                      strokeLinecap="round"
                      strokeLinejoin="round"
                    />
                  </svg>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* SECTION 4: Single Billing Ledger Card (Plain over clever) */}
        <section id="craft" className="bento-section">
          <div className="container">
            <div className="section-header-stack section-header-center" data-reveal>
              <h2 className="section-title">The number is the interface.</h2>
              <p className="section-sub">
                Plain shop language and exact Indian grouping built for fast counters.
              </p>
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
                    />
                  </div>

                  <div
                    className="ledger-tabs"
                    role="tablist"
                    aria-label="Voucher ledger examples"
                  >
                    {SYSTEM_VOUCHER_TABS.map((tab) => (
                      <button
                        key={tab.id}
                        type="button"
                        role="tab"
                        aria-selected={activeLedgerTab === tab.id}
                        className={`ledger-tab${activeLedgerTab === tab.id ? ' is-active' : ''}`}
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

        {/* SECTION 5: Four Brand Cards */}
        <section id="brand-cards" className="brand-cards-section">
          <div className="container">
            <div className="brand-cards-header" data-reveal>
              <div>
                <h2 className="section-title">Built for the real shop.</h2>
                <p className="section-sub">
                  Plain words, exact numbers, one clear action at a time.
                </p>
              </div>
            </div>

            <div className="brand-cards-grid" ref={cardsGridRef}>
              {BRAND_POSTER_CARDS.map((card) => (
                <article
                  key={card.id}
                  className={`brand-poster-card brand-poster-card--${card.tone}`}
                  data-pointer-active="false"
                  onPointerEnter={handleCardPointerMove}
                  onPointerMove={handleCardPointerMove}
                  onPointerDown={handleCardPointerMove}
                  onPointerUp={handleCardPointerReset}
                  onPointerCancel={handleCardPointerReset}
                  onPointerLeave={handleCardPointerReset}
                >
                  <div className="poster-top">
                    <span>Mavo</span>
                  </div>

                  <div className="poster-body">
                    <h3 className="poster-title">
                      {card.title}{' '}
                      {card.highlight && (
                        <span className="poster-highlight">{card.highlight}</span>
                      )}
                    </h3>
                    <p className="poster-text">{card.body}</p>

                    {card.kind === 'businesses' && (
                      <ul className="poster-business-list">
                        {BUSINESS_EDITIONS.map((ed) => (
                          <li key={ed.id} className="poster-business-item">
                            <span className="poster-biz-name">{ed.name}</span>
                            <span className="poster-biz-ex">{ed.examples}</span>
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>

                  <div className="poster-foot">
                    <span>{card.footerLeft}</span>
                    <img
                      src={BRAND_LOGOS.icon}
                      alt=""
                      aria-hidden="true"
                      className={`poster-mark poster-mark--${card.tone}`}
                      width={28}
                      height={28}
                    />
                  </div>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* SECTION 5.5: About Section (Clean list opening individual pop-ups) */}
        <section id="about" className="about-section" aria-labelledby="about-heading">
          <div className="container">
            <div className="about-wrap">
              <div className="about-header" data-reveal>
                <h2 id="about-heading" className="section-title">
                  About.
                </h2>
              </div>

              <ul className="about-list" aria-label="About Mavo documents" data-reveal>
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

                {/* SECTION 5.6: Frequently Asked Questions (Hero contour canvas + glass cards) */}
        <section id="faq" className="faq-section" aria-labelledby="faq-heading">
          <canvas
            ref={faqCanvasRef}
            id="faq-gl-canvas"
            className="faq-canvas"
            aria-hidden="true"
          />

          <div className="container faq-container">
            <div className="faq-layout">
              <div className="faq-header" data-reveal>
                <h2 id="faq-heading" className="section-title">
                  FAQs.
                </h2>
                <p className="section-sub">
                  Quick answers on pricing, offline storage, privacy, and supported devices.
                </p>
              </div>

              <ul className="faq-list" aria-label="Frequently asked questions">
                {MAVO_FAQS.map((item) => {
                  const isOpen = openFaqId === item.id;
                  const triggerId = `faq-trigger-${item.id}`;
                  const panelId = `faq-panel-${item.id}`;

                  return (
                    <li
                      key={item.id}
                      data-reveal
                      className={`faq-item${isOpen ? ' is-open' : ''}`}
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
                            className="faq-chevron"
                          />
                        </span>
                      </button>

                      <AnimatePresence initial={false}>
                        {isOpen && (
                          <motion.div
                            id={panelId}
                            role="region"
                            aria-labelledby={triggerId}
                            className="faq-panel"
                            initial={{ height: 0, opacity: 0 }}
                            animate={{ height: 'auto', opacity: 1 }}
                            exit={{ height: 0, opacity: 0 }}
                            transition={{ duration: 0.32, ease: [0.22, 1, 0.36, 1] }}
                          >
                            <div className="faq-panel-inner">
                              <p className="faq-answer">{item.answer}</p>
                            </div>
                          </motion.div>
                        )}
                      </AnimatePresence>
                    </li>
                  );
                })}
              </ul>
            </div>
          </div>
        </section>

        {/* SECTION 5.7: Report Bugs, Glitches & Ideas */}
        <section id="feedback" className="feedback-section" aria-labelledby="feedback-heading">
          <div className="container">
            <div className="feedback-wrap">
              <div className="feedback-header" data-reveal>
                <h2 id="feedback-heading" className="section-title">
                  Send feedback.
                </h2>
                <p className="section-sub">
                  Found a bug, visual glitch, or have an idea for a new feature? Let us know right here.
                </p>
              </div>

              <div className="feedback-card" data-reveal>
                {feedbackSubmitted ? (
                  <motion.div
                    className="feedback-success"
                    role="status"
                    initial={{ opacity: 0, y: 14 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.35, ease: 'easeOut' }}
                  >
                    <motion.div
                      className="feedback-success-icon"
                      aria-hidden="true"
                      initial={{ scale: 0.4 }}
                      animate={{ scale: 1 }}
                      transition={{ type: 'spring', stiffness: 300, damping: 18 }}
                    >✓</motion.div>
                    <h3 className="feedback-success-title">Thank you for your feedback!</h3>
                    <p className="feedback-success-sub">
                      Your note has been queued securely. We review every bug report and feature idea to make Mavo better.
                    </p>
                    <button
                      type="button"
                      className="btn btn-primary"
                      onClick={() => {
                        setFeedbackSubmitted(false);
                        setFeedbackText('');
                        setFeedbackContact('');
                      }}
                    >
                      Send another report
                    </button>
                  </motion.div>
                ) : (
                  <form
                    className="feedback-form"
                    onSubmit={(e) => {
                      e.preventDefault();
                      if (!feedbackText.trim()) return;
                      setFeedbackSubmitted(true);
                    }}
                  >
                    <div className="feedback-types" role="radiogroup" aria-label="Feedback type">
                      <button
                        type="button"
                        role="radio"
                        aria-checked={feedbackKind === 'bug'}
                        className={`feedback-type-btn${feedbackKind === 'bug' ? ' is-active' : ''}`}
                        onClick={() => setFeedbackKind('bug')}
                      >
                        {feedbackKind === 'bug' && (
                          <motion.span className="feedback-pill" layoutId="feedback-pill" transition={{ type: 'spring', stiffness: 420, damping: 34 }} />
                        )}
                        <span>Bug Report</span>
                      </button>
                      <button
                        type="button"
                        role="radio"
                        aria-checked={feedbackKind === 'glitch'}
                        className={`feedback-type-btn${feedbackKind === 'glitch' ? ' is-active' : ''}`}
                        onClick={() => setFeedbackKind('glitch')}
                      >
                        {feedbackKind === 'glitch' && (
                          <motion.span className="feedback-pill" layoutId="feedback-pill" transition={{ type: 'spring', stiffness: 420, damping: 34 }} />
                        )}
                        <span>Visual Glitch</span>
                      </button>
                      <button
                        type="button"
                        role="radio"
                        aria-checked={feedbackKind === 'idea'}
                        className={`feedback-type-btn${feedbackKind === 'idea' ? ' is-active' : ''}`}
                        onClick={() => setFeedbackKind('idea')}
                      >
                        {feedbackKind === 'idea' && (
                          <motion.span className="feedback-pill" layoutId="feedback-pill" transition={{ type: 'spring', stiffness: 420, damping: 34 }} />
                        )}
                        <span>New Idea</span>
                      </button>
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
                        onChange={(e) => setFeedbackText(e.target.value)}
                        required
                      />
                    </div>

                    <div className="feedback-field">
                      <label htmlFor="feedback-contact" className="feedback-label">
                        Your email or mobile (optional):
                      </label>
                      <input
                        id="feedback-contact"
                        type="text"
                        className="feedback-input"
                        placeholder="name@example.com or +91..."
                        value={feedbackContact}
                        onChange={(e) => setFeedbackContact(e.target.value)}
                      />
                    </div>

                    <div className="feedback-actions">
                      <button type="submit" className="btn btn-primary">
                        <Send size={16} strokeWidth={2.2} aria-hidden="true" />
                        <span>Submit Report</span>
                      </button>
                    </div>
                  </form>
                )}
              </div>
            </div>
          </div>
        </section>

        {/* SECTION 6: Outdoor Hoarding Billboard */}
        <section id="hoarding" className="hoarding-section" aria-label="Mavo brand statement">
          <div className="container">
            <div className="hoarding-wrap">
              <div className="hoarding-board">
                <div className="hoarding-copy">
                  <h2 className="hoarding-title">
                    Your books,
                    <br />
                    not your homework<span className="hoarding-dot">.</span>
                  </h2>
                  <p className="hoarding-sub">
                    Billing · Stock · Parties · Payments — free at the core.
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
                  />
                  <div className="hoarding-wordmark">Mavo</div>
                </div>
              </div>
              <div className="hoarding-posts" aria-hidden="true">
                <span className="hoarding-post" />
                <span className="hoarding-post" />
              </div>
            </div>
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <div className="container footer-inner">
          <div className="footer-left">
            <MavoLogo variant="horizontal" />
            <span className="footer-tag">Record. Transact. Grow.</span>
          </div>

          <div className="footer-socials" aria-label="Social links">
            <motion.a
              href="mailto:support@mavo.app"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="Email Mavo"
              title="Email"
            >
              <Mail size={18} strokeWidth={2.2} aria-hidden="true" />
            </motion.a>
            <motion.a
              href="https://github.com"
              target="_blank"
              rel="noreferrer"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="GitHub repository"
              title="GitHub"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M12 0C5.37 0 0 5.37 0 12c0 5.31 3.435 9.795 8.205 11.385.6.105.825-.255.825-.57 0-.285-.015-1.23-.015-2.235-3.015.555-3.795-.735-4.035-1.41-.135-.345-.72-1.41-1.23-1.695-.42-.225-1.02-.78-.015-.795.945-.015 1.62.87 1.845 1.23 1.08 1.815 2.805 1.305 3.495.99.105-.78.42-1.305.765-1.605-2.67-.3-5.46-1.335-5.46-5.925 0-1.305.465-2.385 1.23-3.225-.12-.3-.54-1.53.12-3.18 0 0 1.005-.315 3.3 1.23.96-.27 1.98-.405 3-.405s2.04.135 3 .405c2.295-1.56 3.3-1.23 3.3-1.23.66 1.65.24 2.88.12 3.18.765.84 1.23 1.905 1.23 3.225 0 4.605-2.805 5.625-5.475 5.925.435.375.81 1.095.81 2.22 0 1.605-.015 2.895-.015 3.3 0 .315.225.69.825.57A12.02 12.02 0 0 0 24 12c0-6.63-5.37-12-12-12Z" />
              </svg>
            </motion.a>
            <motion.a
              href="https://reddit.com"
              target="_blank"
              rel="noreferrer"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="Reddit community"
              title="Reddit"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M12 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0Zm5.01 4.744c.688 0 1.25.561 1.25 1.249a1.25 1.25 0 0 1-2.498.056l-2.597-.547-.8 3.747c1.824.07 3.48.632 4.674 1.488.308-.215.688-.344 1.1-.344a1.875 1.875 0 1 1 0 3.75 1.854 1.854 0 0 1-1.07-.339c-.702.502-1.579.805-2.541.895-1.07.1-2.155-.07-3.13-.483-1.037.387-2.164.577-3.32.55-1.004-.024-1.98-.242-2.884-.648a1.875 1.875 0 1 1-1.29-3.513c1.196-.538 2.508-.824 3.864-.844l.955-4.475a.313.313 0 0 1 .374-.242l3.05.643c.44-.45 1.05-.728 1.734-.728Zm-8.435 6.563a1.406 1.406 0 1 0 0 2.813 1.406 1.406 0 0 0 0-2.813Zm6.875 0a1.406 1.406 0 1 0 0 2.813 1.406 1.406 0 0 0 0-2.813Zm-7.734 4.531c.362.363 1.004.563 1.802.563s1.44-.2 1.802-.563a.313.313 0 1 1 .442.442c-.524.524-1.396.772-2.244.772s-1.72-.248-2.244-.772a.313.313 0 0 1 .442-.442Z" />
              </svg>
            </motion.a>
            <motion.a
              href="https://twitter.com"
              target="_blank"
              rel="noreferrer"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="Twitter / X"
              title="Twitter"
            >
              <svg width="17" height="17" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z" />
              </svg>
            </motion.a>
            <motion.a
              href="https://linkedin.com"
              target="_blank"
              rel="noreferrer"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="LinkedIn"
              title="LinkedIn"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M19 3a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h14m-.5 15.5v-5.3a3.26 3.26 0 0 0-3.26-3.26c-.85 0-1.84.52-2.28 1.3v-1.11h-2.79v8.37h2.79v-4.93c0-.77.62-1.4 1.39-1.4a1.4 1.4 0 0 1 1.4 1.4v4.93h2.75M6.88 8.56a1.68 1.68 0 0 0 1.68-1.68c0-.93-.75-1.69-1.68-1.69a1.69 1.69 0 0 0-1.69 1.69c0 .93.76 1.68 1.69 1.68m1.39 9.94v-8.37H5.5v8.37h2.77Z" />
              </svg>
            </motion.a>
            <motion.a
              href="https://instagram.com"
              target="_blank"
              rel="noreferrer"
              className="footer-social-link" whileHover={{ y: -3, scale: 1.15 }} whileTap={{ scale: 0.9 }}
              aria-label="Instagram"
              title="Instagram"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <path d="M12 2.163c3.204 0 3.584.012 4.85.07 3.252.148 4.771 1.691 4.919 4.919.058 1.265.069 1.645.069 4.849 0 3.205-.012 3.584-.069 4.849-.149 3.225-1.664 4.771-4.919 4.919-1.266.058-1.644.07-4.85.07-3.204 0-3.584-.012-4.849-.07-3.26-.149-4.771-1.699-4.919-4.92-.058-1.265-.07-1.644-.07-4.849 0-3.204.013-3.583.07-4.849.149-3.227 1.664-4.771 4.919-4.919 1.266-.057 1.645-.069 4.849-.069zm0-2.163c-3.259 0-3.667.014-4.947.072-4.358.2-6.78 2.618-6.98 6.98-.059 1.281-.073 1.689-.073 4.948 0 3.259.014 3.668.072 4.948.2 4.358 2.618 6.78 6.98 6.98 1.281.058 1.689.072 4.948.072 3.259 0 3.668-.014 4.948-.072 4.354-.2 6.782-2.618 6.979-6.98.059-1.28.073-1.689.073-4.948 0-3.259-.014-3.667-.072-4.947-.196-4.354-2.617-6.78-6.979-6.98-1.281-.059-1.69-.073-4.949-.073zm0 5.838c-3.403 0-6.162 2.759-6.162 6.162s2.759 6.163 6.162 6.163 6.162-2.759 6.162-6.163c0-3.403-2.759-6.162-6.162-6.162zm0 10.162c-2.209 0-4-1.79-4-4 0-2.209 1.791-4 4-4s4 1.791 4 4c0 2.21-1.791 4-4 4zm6.406-11.845c-.796 0-1.441.645-1.441 1.44s.645 1.44 1.441 1.44c.795 0 1.439-.645 1.439-1.44s-.644-1.44-1.439-1.44z" />
              </svg>
            </motion.a>
          </div>

          <span className="footer-copy">Made in India · © 2026 Mavo</span>
        </div>
      </footer>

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

      <AboutModal
        activeDoc={aboutModal}
        onClose={() => setAboutModal(null)}
      />

      <SetupDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
      />
    </>
    </MotionConfig>
  );
}
