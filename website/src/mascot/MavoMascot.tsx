import {
  useEffect,
  useId,
  useLayoutEffect,
  useRef,
  useState,
  type CSSProperties,
  type PointerEvent as ReactPointerEvent,
} from 'react';
import {
  MAVO_MASCOT_DEFAULT_NAME,
  MAVO_MASCOT_DROP_REACTIONS,
  MAVO_MASCOT_LINES,
  MAVO_MASCOT_OUCH_REACTIONS,
  buildMascotIntroSequence,
  clampMascotPosition,
  computeMascotGaze,
  createInitialLimbPhysics,
  createScrollSpeedState,
  getMascotResponsiveSize,
  getPhoneDockSpots,
  isAtPhoneDockSpot,
  isPhoneViewport,
  pickRandomCardTiming,
  pickRandomFromList,
  pickRandomMascotTapReaction,
  resolveBubblePlacement,
  resolveClearMascotPosition,
  resolveHoldMood,
  resolveMascotPalette,
  resolveNearestPhoneDockSpot,
  resolvePhoneCardLayout,
  resolveSectionDockPosition,
  resolveSmartBubbleLayout,
  stepMascotLimbPhysics,
  stepScrollSpeedState,
  type MascotBubblePlacement,
  type MascotEmote,
  type MascotGaze,
  type MascotGesture,
  type MascotLimbPhysicsState,
  type MascotMood,
  type MascotPosition,
  type MascotSmartBubbleLayout,
  type MascotTheme,
  type ScrollSpeedEvent,
  type ScrollSpeedState,
  type ViewportRect,
  type WebsiteSectionId,
} from './mascot';
import './mascot.css';

export interface MavoMascotProps {
  name?: string;
  theme?: MascotTheme;
  mood?: MascotMood;
  gesture?: MascotGesture;
  size?: number;
  interactive?: boolean;
  draggable?: boolean;
  hidden?: boolean;
  drawerOpen?: boolean;
  activeSection?: WebsiteSectionId;
  obstacleSelector?: string;
  showNote?: boolean;
  noteKicker?: string;
  noteText?: string;
  initialLineIndex?: number;
  onInteract?: (lineText: string, mood: MascotMood) => void;
  onHideForSession?: () => void;
  className?: string;
  label?: string;
}

const DEFAULT_OBSTACLE_SELECTOR =
  '.site-header, .nav-download-pill, .nav-download-mobile, .hero-title, .hero-platform-item, .hero-actions .btn, .hero-phone, .hero-tablet, .hero-swatches, .hero-hint-stack, .stage-title, .stage-sub, .stage-device-wrap > :not(.stage-pedestal), .showcase-hud, .how-header .section-title, .how-header .section-sub, .how-pointer-item, .section-header-stack > *, .bento-ledger-tile, .brand-cards-header .section-title, .brand-cards-header .section-sub, .brand-poster-card, .about-header .section-title, .about-header .section-sub, .about-list, .faq-header .section-title, .faq-header .section-sub, .faq-list, .feedback-header .section-title, .feedback-header .section-sub, .feedback-card, .feedback-actions, .hoarding-board, .site-footer, .footer-left, .footer-socials, .footer-copy, .bag-drawer, .about-modal';

const TAP_KICKER_BY_LINE_ID: Record<string, string> = {
  'okay-good': 'Okay',
  'pocket-ticket': 'Pocket',
  'no-long-hold': 'Heads up',
  'namaste-tip': 'Namaste',
  closing: 'Cozy',
};

/**
 * Mavo Counter Mascot ("Sugo")
 * Independent full-body vector companion with Doraemon-balanced proportions,
 * pocket-tucked ₹ ticket with idle pull/inspect/tuck cycle, time-aware Namaste
 * greeting, 9 facial expressions, hold-duration escalation (happy -> worried ->
 * angry -> gravity fall -> ouch!), cursor-velocity pendulum physics, and
 * frosted glassmorphism note card.
 */
export function MavoMascot({
  name = MAVO_MASCOT_DEFAULT_NAME,
  theme = 'light',
  mood,
  gesture,
  size = 114,
  interactive = true,
  draggable = false,
  hidden = false,
  drawerOpen = false,
  activeSection = 'hero',
  obstacleSelector = DEFAULT_OBSTACLE_SELECTOR,
  showNote = false,
  noteKicker,
  noteText,
  initialLineIndex = 0,
  onInteract,
  onHideForSession,
  className = '',
  label,
}: MavoMascotProps) {
  const safeInitial =
    ((initialLineIndex % MAVO_MASCOT_LINES.length) + MAVO_MASCOT_LINES.length) %
    MAVO_MASCOT_LINES.length;

  const [lineIndex, setLineIndex] = useState<number>(safeInitial);
  const [gestureIndex, setGestureIndex] = useState<number>(0);
  const [dropReactionIndex, setDropReactionIndex] = useState<number>(0);
  const [ouchReactionIndex, setOuchReactionIndex] = useState<number>(0);
  const [gaze, setGaze] = useState<MascotGaze>({ x: 0, y: 0 });
  const [overrideMood, setOverrideMood] = useState<MascotMood | null>(null);
  const [overrideGesture, setOverrideGesture] = useState<MascotGesture | null>(null);
  const [ticketPhase, setTicketPhase] = useState<'idle' | 'ticket-pull' | 'ticket-look' | 'ticket-tuck'>('idle');
  const [activeEmote, setActiveEmote] = useState<MascotEmote>('none');
  const [isTyping, setIsTyping] = useState<boolean>(false);
  const [typedCount, setTypedCount] = useState<number | null>(null);
  const [bubbleOpen, setBubbleOpen] = useState<boolean>(!draggable);
  const [bubbleKicker, setBubbleKicker] = useState<string | null>(null);
  const [bubbleText, setBubbleText] = useState<string | null>(null);
  const [isNoteHovered, setIsNoteHovered] = useState<boolean>(false);
  const [sessionHidden, setSessionHidden] = useState<boolean>(false);
  const [isDragging, setIsDragging] = useState<boolean>(false);
  const [isPressed, setIsPressed] = useState<boolean>(false);
  const [isFalling, setIsFalling] = useState<boolean>(false);
  const [isPhysicsActive, setIsPhysicsActive] = useState<boolean>(false);
  const [isLanding, setIsLanding] = useState<boolean>(false);
  const [isOuchLanding, setIsOuchLanding] = useState<boolean>(false);
  const [isStepping, setIsStepping] = useState<boolean>(false);
  const [isPhoneSeating, setIsPhoneSeating] = useState<boolean>(false);
  const [hasCustomPosition, setHasCustomPosition] = useState<boolean>(false);
  const [smartBubbleLayout, setSmartBubbleLayout] = useState<MascotSmartBubbleLayout | null>(null);
  const [viewportWidth, setViewportWidth] = useState<number>(() =>
    typeof window !== 'undefined' ? window.innerWidth : 1280
  );

  const initialEffectiveSize =
    typeof window !== 'undefined' && draggable
      ? getMascotResponsiveSize(size, window.innerWidth)
      : size;

  const initialPos: MascotPosition =
    typeof window !== 'undefined'
      ? resolveSectionDockPosition(
          activeSection,
          window.innerWidth,
          window.innerHeight,
          initialEffectiveSize
        )
      : { x: 24, y: 600 };

  const [position, setPosition] = useState<MascotPosition>(initialPos);

  const svgRef = useRef<SVGSVGElement | null>(null);
  const floatingRef = useRef<HTMLDivElement | null>(null);
  const noteRef = useRef<HTMLDivElement | null>(null);
  const bodyPhysRef = useRef<SVGGElement | null>(null);
  const leftArmPhysRef = useRef<SVGGElement | null>(null);
  const rightArmPhysRef = useRef<SVGGElement | null>(null);
  const leftLegPhysRef = useRef<SVGGElement | null>(null);
  const rightLegPhysRef = useRef<SVGGElement | null>(null);

  const physicsRef = useRef<MascotLimbPhysicsState>(createInitialLimbPhysics());
  const physicsRafRef = useRef<number>(0);
  const fallRafRef = useRef<number>(0);
  const velocityRef = useRef<{ vx: number; vy: number; lastX: number; lastY: number; lastT: number }>({
    vx: 0,
    vy: 0,
    lastX: 0,
    lastY: 0,
    lastT: 0,
  });

  const isHeldRef = useRef<boolean>(false);
  const isDraggingRef = useRef<boolean>(false);
  const isFallingRef = useRef<boolean>(false);
  const isActuallyHiddenRef = useRef<boolean>(false);
  const isHoveredRef = useRef<boolean>(false);
  const userPinnedRef = useRef<boolean>(false);
  const wakeAvoidanceRef = useRef<() => void>(() => {});
  const holdStartRef = useRef<number>(0);
  const holdEscalationIntervalRef = useRef<number | null>(null);
  const seqTimersRef = useRef<number[]>([]);
  const ticketTimersRef = useRef<number[]>([]);
  const typingTimerRef = useRef<number | null>(null);
  const typeIntervalRef = useRef<number | null>(null);
  const autoHideTimerRef = useRef<number | null>(null);
  const emoteTimerRef = useRef<number | null>(null);
  const landTimerRef = useRef<number | null>(null);
  const phoneSeatTimerRef = useRef<number | null>(null);
  const lastClampedOffsetYRef = useRef<number | null>(null);
  const userTookOverRef = useRef<boolean>(false);
  const introDoneRef = useRef<boolean>(false);
  const lastSectionRef = useRef<WebsiteSectionId>(activeSection);
  const lastAnnouncedSectionRef = useRef<WebsiteSectionId>(activeSection);
  const lastDrawerRef = useRef<boolean>(drawerOpen);
  const isScrollingRef = useRef<boolean>(false);
  const scrollSettleTimerRef = useRef<number | null>(null);
  const postStopDelayTimerRef = useRef<number | null>(null);
  const pendingSectionAnnounceRef = useRef<boolean>(false);
  const scrollSpeedRef = useRef<ScrollSpeedState>(createScrollSpeedState());
  const pendingMadEventRef = useRef<ScrollSpeedEvent | null>(null);
  const pendingArriveCallbackRef = useRef<(() => void) | null>(null);
  const activeSectionRef = useRef<WebsiteSectionId>(activeSection);
  const hasCustomPositionRef = useRef<boolean>(false);
  const lastViewportWRef = useRef<number>(
    typeof window !== 'undefined' ? window.innerWidth : 1280
  );
  const preferredPosRef = useRef<MascotPosition>(initialPos);
  const renderPosRef = useRef<MascotPosition>(initialPos);
  const lockedBubbleSlotRef = useRef<{
    anchorX: number;
    anchorY: number;
    layout: MascotSmartBubbleLayout;
  } | null>(null);
  const dragRef = useRef<{
    pointerId: number;
    startX: number;
    startY: number;
    originX: number;
    originY: number;
    moved: boolean;
  } | null>(null);

  const visorClipId = useId();
  const pocketClipId = useId();

  isHoveredRef.current = isNoteHovered;

  const isPhone = draggable && isPhoneViewport(viewportWidth);
  const effectiveSize = draggable ? getMascotResponsiveSize(size, viewportWidth) : size;
  const palette = resolveMascotPalette(theme);
  const activeLine = MAVO_MASCOT_LINES[lineIndex] ?? MAVO_MASCOT_LINES[0];

  const resolvedMood: MascotMood =
    overrideMood ?? (ticketPhase === 'ticket-look' ? 'focused' : null) ?? mood ?? activeLine.mood;

  const resolvedGesture: MascotGesture =
    isPressed || isDragging || isFalling
      ? 'dangling'
      : overrideGesture ??
        (isStepping ? 'step' : null) ??
        (ticketPhase !== 'idle' ? ticketPhase : null) ??
        gesture ??
        'idle';

  // Eyes look down-right toward the ₹ ticket while inspecting it!
  const effectiveGaze: MascotGaze =
    ticketPhase === 'ticket-look'
      ? { x: 2.3, y: 1.4 }
      : gaze;

  const resolvedName = name || MAVO_MASCOT_DEFAULT_NAME;
  const accessibleLabel = label ?? `${resolvedName}, Mavo mascot`;
  const displayedText = bubbleText ?? noteText ?? activeLine.text;
  const visibleText =
    typedCount === null ? displayedText : displayedText.slice(0, Math.max(0, typedCount));
  const rawKicker = bubbleKicker ?? noteKicker ?? '';
  // Guard strictly against ever showing duplicate "Sugo · Sugo"
  const displayedKicker =
    rawKicker && rawKicker.trim().toLowerCase() !== resolvedName.trim().toLowerCase()
      ? rawKicker.trim()
      : '';

  const hideShadow = isPressed || isDragging || isFalling;
  const isActuallyHidden = hidden || sessionHidden;
  isDraggingRef.current = isDragging;
  isActuallyHiddenRef.current = isActuallyHidden;
  const noteVisible = showNote && bubbleOpen && !isPressed && !isDragging && !isFalling;
  const prevNoteVisibleRef = useRef<boolean>(noteVisible);

  // Whenever the card closes (dismiss button or auto-hide), keep Sugo sitting right where it moved
  // instead of snapping back to the previous pre-card coordinate.
  useEffect(() => {
    if (prevNoteVisibleRef.current && !noteVisible && draggable && !drawerOpen && !isDragging && !isFallingRef.current) {
      preferredPosRef.current = { ...renderPosRef.current };
    }
    prevNoteVisibleRef.current = noteVisible;
  }, [draggable, drawerOpen, isDragging, noteVisible]);

  const bubblePlacement: MascotBubblePlacement = draggable
    ? smartBubbleLayout?.placement ??
      resolveBubblePlacement(
        position.x,
        position.y,
        effectiveSize,
        viewportWidth,
        viewportWidth < 640 ? 244 : 280,
        112
      )
    : 'right';

  const sampleVisibleObstacles = (): ViewportRect[] => {
    if (typeof window === 'undefined') return [];
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const nodes = document.querySelectorAll(obstacleSelector);
    const rects: ViewportRect[] = [];

    nodes.forEach((node) => {
      // Ignore hidden gallery slides or visually hidden elements
      const inactiveFrame = node.closest('.showcase-frame:not(.is-active)');
      if (inactiveFrame) return;
      const elStyle = window.getComputedStyle(node);
      if (elStyle.display === 'none' || elStyle.visibility === 'hidden' || Number(elStyle.opacity) === 0) {
        return;
      }

      let rect = node.getBoundingClientRect();
      if (
        node.matches('.hero-title, .hero-platform-item, .stage-title, .stage-sub, .section-title, .section-sub') &&
        node.firstChild &&
        typeof document.createRange === 'function'
      ) {
        const range = document.createRange();
        range.selectNodeContents(node);
        const rangeRect = range.getBoundingClientRect();
        if (rangeRect.width > 0 && rangeRect.height > 0) {
          rect = rangeRect;
        }
      }
      if (rect.width <= 0 || rect.height <= 0) return;
      if (rect.bottom < -40 || rect.top > vh + 40) return;
      if (rect.right < 0 || rect.left > vw) return;
      rects.push({
        left: rect.left,
        top: rect.top,
        right: rect.right,
        bottom: rect.bottom,
      });
    });

    return rects;
  };

  // Lock Sugo's card placement & wrapped width per resting spot so repeated taps
  // and typing -> text transitions NEVER jump the card left/right/top/bottom.
  useLayoutEffect(() => {
    if (!draggable || !noteVisible || typeof window === 'undefined') {
      lastClampedOffsetYRef.current = null;
      return;
    }

    let scrollDebounceId = 0;

    const lockedRectStillClear = (rect: ViewportRect, vw: number, vh: number): boolean => {
      const margin = 8;
      const topLimit = isPhoneViewport(vw) ? 72 : 84;
      if (rect.left < margin || rect.right > vw - margin) return false;
      if (rect.top < topLimit || rect.bottom > vh - margin) return false;
      const obstacles = sampleVisibleObstacles();
      for (const obs of obstacles) {
        const ow = Math.min(rect.right, obs.right) - Math.max(rect.left, obs.left);
        const oh = Math.min(rect.bottom, obs.bottom) - Math.max(rect.top, obs.top);
        if (ow > 6 && oh > 6) {
          return false;
        }
      }
      return true;
    };

    const recomputeCard = (forceFresh: boolean) => {
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const curX = Math.round(renderPosRef.current.x);
      const curY = Math.round(renderPosRef.current.y);
      const locked = lockedBubbleSlotRef.current;

      // Reuse exact locked slot whenever Sugo stays at the same spot (tap / typing / text swap)!
      if (
        !forceFresh &&
        locked &&
        Math.abs(locked.anchorX - curX) <= 3 &&
        Math.abs(locked.anchorY - curY) <= 3
      ) {
        setSmartBubbleLayout((prev) => {
          if (
            prev &&
            prev.placement === locked.layout.placement &&
            prev.offsetX === locked.layout.offsetX &&
            prev.offsetY === locked.layout.offsetY &&
            prev.maxWidth === locked.layout.maxWidth
          ) {
            return prev;
          }
          return locked.layout;
        });
        return;
      }

      const phoneNow = isPhoneViewport(vw);
      const defaultW = phoneNow ? Math.min(284, vw - 24) : 264;
      const defaultH = phoneNow ? 118 : 122;
      const textLen = Math.max(24, (displayedText || noteText || '').length);
      const obstacles = sampleVisibleObstacles();

      const next = phoneNow
        ? resolvePhoneCardLayout({
            x: curX,
            y: curY,
            size: effectiveSize,
            viewportWidth: vw,
            viewportHeight: vh,
            noteHeight: defaultH,
            textLength: textLen,
            obstacles,
          })
        : resolveSmartBubbleLayout({
            x: curX,
            y: curY,
            size: effectiveSize,
            viewportWidth: vw,
            viewportHeight: vh,
            noteWidth: defaultW,
            noteHeight: defaultH,
            textLength: textLen,
            obstacles,
          });

      lastClampedOffsetYRef.current = null;
      lockedBubbleSlotRef.current = { anchorX: curX, anchorY: curY, layout: next };
      setSmartBubbleLayout((prev) => {
        if (
          prev &&
          prev.placement === next.placement &&
          prev.offsetX === next.offsetX &&
          prev.offsetY === next.offsetY &&
          prev.maxWidth === next.maxWidth
        ) {
          return prev;
        }
        return next;
      });
    };

    // Debounce scroll checks and only move the card if it becomes occluded or off-screen.
    // Never teleport the card on every scroll frame!
    const handleScroll = () => {
      if (scrollDebounceId) window.clearTimeout(scrollDebounceId);
      scrollDebounceId = window.setTimeout(() => {
        scrollDebounceId = 0;
        const locked = lockedBubbleSlotRef.current;
        if (
          locked &&
          Math.abs(locked.anchorX - Math.round(renderPosRef.current.x)) <= 3 &&
          Math.abs(locked.anchorY - Math.round(renderPosRef.current.y)) <= 3 &&
          lockedRectStillClear(locked.layout.rect, window.innerWidth, window.innerHeight)
        ) {
          return;
        }
        lockedBubbleSlotRef.current = null;
        recomputeCard(true);
      }, 180);
    };

    const handleResize = () => {
      if (scrollDebounceId) {
        window.clearTimeout(scrollDebounceId);
        scrollDebounceId = 0;
      }
      lockedBubbleSlotRef.current = null;
      recomputeCard(true);
    };

    recomputeCard(false);
    window.addEventListener('scroll', handleScroll, { passive: true });
    window.addEventListener('resize', handleResize);
    return () => {
      if (scrollDebounceId) window.clearTimeout(scrollDebounceId);
      window.removeEventListener('scroll', handleScroll);
      window.removeEventListener('resize', handleResize);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    draggable,
    drawerOpen,
    effectiveSize,
    noteVisible,
    obstacleSelector,
    position.x,
    position.y,
    viewportWidth,
  ]);

  // Safety vertical clamp after actual wrapped text renders so Hide Sugo / card footer
  // never clips off the bottom of tablet, phone, or desktop screens (with loop guard!).
  useLayoutEffect(() => {
    if (!draggable || !noteVisible || !smartBubbleLayout || typeof window === 'undefined') {
      return;
    }
    const el = noteRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const bottomLimit = window.innerHeight - 10;
    const topLimit = isPhoneViewport(window.innerWidth) ? 72 : 84;
    let deltaY = 0;
    if (smartBubbleLayout.placement === 'above') {
      const mascotTop = Math.round(renderPosRef.current.y) - 10;
      if (rect.bottom > mascotTop) {
        deltaY = Math.round(Math.max(topLimit - rect.top, mascotTop - rect.bottom));
      }
    }
    if (deltaY === 0) {
      if (rect.bottom > bottomLimit) {
        deltaY = Math.round(bottomLimit - rect.bottom);
      } else if (rect.top < topLimit) {
        deltaY = Math.round(topLimit - rect.top);
      }
    }
    if (Math.abs(deltaY) >= 2) {
      const candidateOffsetY = smartBubbleLayout.offsetY + deltaY;
      if (lastClampedOffsetYRef.current === candidateOffsetY) {
        return;
      }
      lastClampedOffsetYRef.current = candidateOffsetY;
      setSmartBubbleLayout((prev) => {
        if (!prev || prev.offsetY === candidateOffsetY) return prev;
        const updated: MascotSmartBubbleLayout = {
          ...prev,
          offsetY: candidateOffsetY,
          rect: {
            ...prev.rect,
            top: prev.rect.top + deltaY,
            bottom: prev.rect.bottom + deltaY,
          },
        };
        if (lockedBubbleSlotRef.current) {
          lockedBubbleSlotRef.current = {
            ...lockedBubbleSlotRef.current,
            layout: updated,
          };
        }
        return updated;
      });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [displayedText, draggable, isTyping, noteVisible, smartBubbleLayout?.placement, position.x, position.y]);

  const clearIntroTimers = () => {
    for (const id of seqTimersRef.current) {
      window.clearTimeout(id);
    }
    seqTimersRef.current = [];
  };

  const clearTicketTimers = () => {
    for (const id of ticketTimersRef.current) {
      window.clearTimeout(id);
    }
    ticketTimersRef.current = [];
    setTicketPhase('idle');
  };

  const clearHoldTimer = () => {
    if (holdEscalationIntervalRef.current !== null) {
      window.clearInterval(holdEscalationIntervalRef.current);
      holdEscalationIntervalRef.current = null;
    }
  };

  const clearPhoneSeatTimer = () => {
    if (phoneSeatTimerRef.current !== null) {
      window.clearTimeout(phoneSeatTimerRef.current);
      phoneSeatTimerRef.current = null;
    }
    setIsPhoneSeating(false);
  };

  const resolveClearSectionTarget = (
    targetSection: WebsiteSectionId = activeSectionRef.current,
    sizeNow: number = effectiveSize
  ): MascotPosition => {
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const preferred = resolveSectionDockPosition(targetSection, vw, vh, sizeNow);
    if (isPhoneViewport(vw)) return preferred;
    return resolveClearMascotPosition({
      preferred,
      current: renderPosRef.current,
      viewportWidth: vw,
      viewportHeight: vh,
      size: sizeNow,
      obstacles: sampleVisibleObstacles(),
      includeNote: showNote,
      noteWidth: 264,
      noteHeight: 122,
    });
  };

  /**
   * On compact phone viewports, Sugo only opens its reply card from curated
   * left-spaced safe spots. If Sugo isn't already seated at one, it moves
   * there smoothly first, sits down, and only THEN types & answers.
   */
  const runAtPhoneDockThen = (onReady: () => void) => {
    if (typeof window === 'undefined' || !draggable || !isPhoneViewport(window.innerWidth)) {
      onReady();
      return;
    }

    const vw = window.innerWidth;
    const vh = window.innerHeight;
    const sizeNow = getMascotResponsiveSize(size, vw);
    const spots = getPhoneDockSpots(vw, vh, sizeNow);
    const cur = renderPosRef.current;

    if (isAtPhoneDockSpot(cur, spots, 14)) {
      clearPhoneSeatTimer();
      onReady();
      return;
    }

    const targetSpot = resolveNearestPhoneDockSpot({
      current: cur,
      preferred: cur,
      viewportWidth: vw,
      viewportHeight: vh,
      size: sizeNow,
      obstacles: sampleVisibleObstacles(),
    });

    clearBubbleTimers();
    clearPhoneSeatTimer();
    setBubbleOpen(false);
    setIsTyping(false);
    lockedBubbleSlotRef.current = null;
    preferredPosRef.current = targetSpot;
    renderPosRef.current = targetSpot;
    userPinnedRef.current = true;
    setIsPhoneSeating(true);
    setIsStepping(true);
    setPosition(targetSpot);

    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const travelMs = reduced ? 0 : 370;

    phoneSeatTimerRef.current = window.setTimeout(() => {
      phoneSeatTimerRef.current = null;
      setIsPhoneSeating(false);
      setIsStepping(false);
      setIsLanding(true);
      if (landTimerRef.current !== null) window.clearTimeout(landTimerRef.current);
      landTimerRef.current = window.setTimeout(() => {
        setIsLanding(false);
        landTimerRef.current = null;
      }, 420);
      onReady();
    }, travelMs);
  };

  const clearBubbleTimers = () => {
    if (typingTimerRef.current !== null) {
      window.clearTimeout(typingTimerRef.current);
      typingTimerRef.current = null;
    }
    if (typeIntervalRef.current !== null) {
      window.clearInterval(typeIntervalRef.current);
      typeIntervalRef.current = null;
    }
    if (autoHideTimerRef.current !== null) {
      window.clearTimeout(autoHideTimerRef.current);
      autoHideTimerRef.current = null;
    }
  };

  const scheduleAutoHide = (ms: number) => {
    if (autoHideTimerRef.current !== null) {
      window.clearTimeout(autoHideTimerRef.current);
    }
    autoHideTimerRef.current = window.setTimeout(() => {
      if (isHoveredRef.current) {
        scheduleAutoHide(1800);
        return;
      }
      setBubbleOpen(false);
      setIsTyping(false);
      setTypedCount(null);
      autoHideTimerRef.current = null;
    }, ms);
  };

  const showTypedMessage = (opts: {
    kicker: string | null;
    text: string | null;
    typingMs?: number;
    displayMs?: number | null;
    nextMood?: MascotMood | null;
    nextGesture?: MascotGesture | null;
    emote?: MascotEmote;
  }) => {
    if (typeof window === 'undefined') return;
    clearBubbleTimers();
    clearTicketTimers();
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const {
      kicker,
      text,
      typingMs = 340,
      displayMs = 4400,
      nextMood = null,
      nextGesture = null,
      emote = 'none',
    } = opts;

    const fullText = text ?? noteText ?? activeLine.text;

    setBubbleKicker(kicker);
    setBubbleText(text);
    setOverrideMood(nextMood);
    setOverrideGesture(nextGesture);
    setActiveEmote(emote);
    setBubbleOpen(true);

    if (emoteTimerRef.current !== null) {
      window.clearTimeout(emoteTimerRef.current);
      emoteTimerRef.current = null;
    }

    if (reduced || !fullText) {
      setIsTyping(false);
      setTypedCount(null);
      if (displayMs) scheduleAutoHide(displayMs);
      if (nextMood || nextGesture || emote !== 'none') {
        emoteTimerRef.current = window.setTimeout(() => {
          setOverrideMood(null);
          setOverrideGesture(null);
          setActiveEmote('none');
          emoteTimerRef.current = null;
        }, displayMs ?? 3200);
      }
      return;
    }

    // Brief calm dots beat followed by crisp progressive typewriter reveal (zero layout shift!)
    const dotsDelay = Math.max(240, Math.min(440, Math.round(typingMs * 0.55)));
    setIsTyping(true);
    setTypedCount(0);
    typingTimerRef.current = window.setTimeout(() => {
      typingTimerRef.current = null;
      setIsTyping(false);
      let cursor = 0;
      const step = fullText.length > 72 ? 2 : 1;
      const intervalMs = fullText.length > 72 ? 16 : 20;
      typeIntervalRef.current = window.setInterval(() => {
        cursor = Math.min(fullText.length, cursor + step);
        setTypedCount(cursor);
        if (cursor >= fullText.length) {
          if (typeIntervalRef.current !== null) {
            window.clearInterval(typeIntervalRef.current);
            typeIntervalRef.current = null;
          }
          setTypedCount(null);
          if (displayMs) scheduleAutoHide(displayMs);
          if (nextMood || nextGesture || emote !== 'none') {
            emoteTimerRef.current = window.setTimeout(() => {
              setOverrideMood(null);
              setOverrideGesture(null);
              setActiveEmote('none');
              emoteTimerRef.current = null;
            }, Math.min(3600, displayMs ?? 3200));
          }
        }
      }, intervalMs);
    }, dotsDelay);
  };

  // Apply damped pendulum transforms directly to SVG DOM for silky 60fps cursor physics
  const startPhysicsLoop = () => {
    if (physicsRafRef.current || typeof window === 'undefined') return;
    setIsPhysicsActive(true);
    let lastNow = performance.now();

    const tick = (now: number) => {
      const dt = Math.min(0.036, Math.max(0.008, (now - lastNow) / 1000));
      lastNow = now;

      const held = isHeldRef.current;
      if (held && now - velocityRef.current.lastT > 42) {
        velocityRef.current.vx *= 0.72;
        velocityRef.current.vy *= 0.72;
      } else if (!held) {
        velocityRef.current.vx = 0;
        velocityRef.current.vy = 0;
      }

      const next = stepMascotLimbPhysics(
        physicsRef.current,
        velocityRef.current.vx,
        velocityRef.current.vy,
        dt,
        held
      );
      physicsRef.current = next;

      bodyPhysRef.current?.setAttribute(
        'transform',
        `rotate(${next.bodyTilt.angle.toFixed(2)} 72 46)`
      );
      leftArmPhysRef.current?.setAttribute(
        'transform',
        `rotate(${next.leftArm.angle.toFixed(2)} 38 61)`
      );
      rightArmPhysRef.current?.setAttribute(
        'transform',
        `rotate(${next.rightArm.angle.toFixed(2)} 106 61)`
      );
      leftLegPhysRef.current?.setAttribute(
        'transform',
        `rotate(${next.leftLeg.angle.toFixed(2)} 56 94)`
      );
      rightLegPhysRef.current?.setAttribute(
        'transform',
        `rotate(${next.rightLeg.angle.toFixed(2)} 88 94)`
      );

      const energy =
        Math.abs(next.bodyTilt.angle) +
        Math.abs(next.bodyTilt.velocity) +
        Math.abs(next.leftArm.angle) +
        Math.abs(next.leftArm.velocity) +
        Math.abs(next.leftLeg.angle) +
        Math.abs(next.leftLeg.velocity);

      if (held || energy > 0.35) {
        physicsRafRef.current = window.requestAnimationFrame(tick);
      } else {
        bodyPhysRef.current?.removeAttribute('transform');
        leftArmPhysRef.current?.removeAttribute('transform');
        rightArmPhysRef.current?.removeAttribute('transform');
        leftLegPhysRef.current?.removeAttribute('transform');
        rightLegPhysRef.current?.removeAttribute('transform');
        physicsRef.current = createInitialLimbPhysics();
        physicsRafRef.current = 0;
        setIsPhysicsActive(false);
      }
    };

    physicsRafRef.current = window.requestAnimationFrame(tick);
  };

  // Real gravity fall to the bottom edge after holding Sugo too long (>= 4.2s)
  const startGravityFall = () => {
    if (typeof window === 'undefined') return;
    if (fallRafRef.current) {
      window.cancelAnimationFrame(fallRafRef.current);
      fallRafRef.current = 0;
    }

    const margin = window.innerWidth < 640 ? 14 : 24;
    const floorPos = clampMascotPosition(
      renderPosRef.current.x,
      window.innerHeight,
      window.innerWidth,
      window.innerHeight,
      effectiveSize,
      margin
    );

    setIsFalling(true);
    isFallingRef.current = true;
    setHasCustomPosition(true);
    setOverrideMood('worried');
    setActiveEmote('sweat');

    let y = renderPosRef.current.y;
    let vy = -60; // tiny upward slip before accelerating downward
    let lastNow = performance.now();

    const stepFall = (now: number) => {
      const dt = Math.min(0.06, Math.max(0.008, (now - lastNow) / 1000));
      lastNow = now;
      vy += 2650 * dt;
      y += vy * dt;

      if (y >= floorPos.y) {
        const landed = { x: floorPos.x, y: floorPos.y };
        preferredPosRef.current = landed;
        renderPosRef.current = landed;
        lockedBubbleSlotRef.current = null;
        userPinnedRef.current = true;
        setPosition(landed);
        isFallingRef.current = false;
        setIsFalling(false);
        fallRafRef.current = 0;

        // Hard squash impact + ouch face + dizzy stars + randomized timing bubble
        setIsOuchLanding(true);
        if (landTimerRef.current !== null) window.clearTimeout(landTimerRef.current);
        landTimerRef.current = window.setTimeout(() => {
          setIsOuchLanding(false);
          landTimerRef.current = null;
        }, 680);

        const pickedOuch = pickRandomFromList(MAVO_MASCOT_OUCH_REACTIONS, ouchReactionIndex);
        setOuchReactionIndex(pickedOuch.index);
        const timing = pickRandomCardTiming();
        showTypedMessage({
          kicker: pickedOuch.item.kicker,
          text: pickedOuch.item.text,
          typingMs: Math.min(620, timing.typingMs),
          displayMs: timing.displayMs,
          nextMood: 'ouch',
          nextGesture: 'ouch',
          emote: 'ouch',
        });
        return;
      }

      const nextPos = { x: floorPos.x, y: Math.round(y * 10) / 10 };
      renderPosRef.current = nextPos;
      setPosition(nextPos);
      fallRafRef.current = window.requestAnimationFrame(stepFall);
    };

    fallRafRef.current = window.requestAnimationFrame(stepFall);
  };

  // One-shot timed first-visit intro
  useEffect(() => {
    if (!draggable || isActuallyHidden || userTookOverRef.current) return;
    if (typeof window === 'undefined') return;
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced) {
      introDoneRef.current = true;
      return;
    }

    clearIntroTimers();
    const introBeats = buildMascotIntroSequence(new Date().getHours());
    let elapsed = 0;
    for (let i = 0; i < introBeats.length; i += 1) {
      const beat = introBeats[i];
      elapsed += i === 0 ? 750 : beat.delayBeforeMs;
      const startAt = elapsed;
      const t = window.setTimeout(() => {
        if (userTookOverRef.current || isHeldRef.current || isFallingRef.current) return;
        runAtPhoneDockThen(() => {
          showTypedMessage({
            kicker: beat.kicker,
            text: beat.text,
            typingMs: 360,
            displayMs: beat.displayMs,
            nextMood: beat.mood,
            nextGesture: beat.gesture,
            emote: beat.emote,
          });
        });
      }, startAt);
      seqTimersRef.current.push(t);
      elapsed += beat.text.length * 20 + 400 + beat.displayMs;
    }

    const doneTimer = window.setTimeout(() => {
      introDoneRef.current = true;
    }, elapsed + 500);
    seqTimersRef.current.push(doneTimer);

    return () => clearIntroTimers();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [draggable, isActuallyHidden]);

  // Calm repeating idle pocket ₹ ticket animation: pull out -> inspect -> tuck back in
  useEffect(() => {
    if (!draggable || isActuallyHidden || typeof window === 'undefined') return;
    if (isPressed || isDragging || isFalling || bubbleOpen || drawerOpen || isStepping || overrideMood) {
      clearTicketTimers();
      return;
    }
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced) return;

    let cancelled = false;
    const scheduleCycle = (waitMs: number) => {
      const t0 = window.setTimeout(() => {
        if (cancelled || isHeldRef.current || isFallingRef.current) return;
        if (!introDoneRef.current && !userTookOverRef.current) {
          scheduleCycle(2500);
          return;
        }
        setTicketPhase('ticket-pull');

        const t1 = window.setTimeout(() => {
          if (cancelled) return;
          setTicketPhase('ticket-look');
        }, 680);
        const t2 = window.setTimeout(() => {
          if (cancelled) return;
          setTicketPhase('ticket-tuck');
        }, 3280);
        const t3 = window.setTimeout(() => {
          if (cancelled) return;
          setTicketPhase('idle');
          scheduleCycle(6200);
        }, 3980);
        ticketTimersRef.current.push(t1, t2, t3);
      }, waitMs);
      ticketTimersRef.current.push(t0);
    };

    scheduleCycle(5200);

    return () => {
      cancelled = true;
      clearTicketTimers();
    };
  }, [
    bubbleOpen,
    draggable,
    drawerOpen,
    isActuallyHidden,
    isDragging,
    isFalling,
    isPressed,
    isStepping,
    overrideMood,
  ]);

  // Keep latest activeSection & custom position flag accessible inside scroll listeners without re-binding
  useEffect(() => {
    activeSectionRef.current = activeSection;
  }, [activeSection]);

  useEffect(() => {
    hasCustomPositionRef.current = hasCustomPosition;
  }, [hasCustomPosition]);

  // React cleanly when user scrolls into a new section or opens Download Mavo drawer
  useEffect(() => {
    const sectionChanged = lastSectionRef.current !== activeSection;
    const drawerChanged = lastDrawerRef.current !== drawerOpen;
    if (!sectionChanged && !drawerChanged) return;
    lastSectionRef.current = activeSection;
    lastDrawerRef.current = drawerOpen;

    if (sectionChanged || drawerChanged) {
      userTookOverRef.current = true;
      introDoneRef.current = true;
      lockedBubbleSlotRef.current = null;
      clearIntroTimers();
    }

    // Drawer opens from an explicit click -> respond immediately!
    if (drawerChanged && showNote && !isActuallyHidden && !isHeldRef.current && !isFallingRef.current) {
      pendingSectionAnnounceRef.current = false;
      runAtPhoneDockThen(() => {
        showTypedMessage({
          kicker: null,
          text: null,
          typingMs: 320,
          displayMs: drawerOpen ? 6400 : 4600,
          emote: drawerOpen ? 'spark' : 'none',
        });
      });
      return;
    }

    // Section changed during scrolling -> wait until scroll stops before typing!
    if (sectionChanged) {
      pendingSectionAnnounceRef.current = true;
      if (isScrollingRef.current) {
        clearBubbleTimers();
        setBubbleOpen(false);
        setIsTyping(false);
        setTypedCount(null);
      } else if (
        showNote &&
        !isActuallyHidden &&
        !isHeldRef.current &&
        !isFallingRef.current &&
        !pendingMadEventRef.current
      ) {
        if (postStopDelayTimerRef.current !== null) {
          window.clearTimeout(postStopDelayTimerRef.current);
        }
        postStopDelayTimerRef.current = window.setTimeout(() => {
          postStopDelayTimerRef.current = null;
          if (isScrollingRef.current || isHeldRef.current || isFallingRef.current) return;
          if (pendingMadEventRef.current) return;
          pendingSectionAnnounceRef.current = false;
          lastAnnouncedSectionRef.current = activeSectionRef.current;
          if (!drawerOpen && !userPinnedRef.current && !hasCustomPositionRef.current && !isPhoneViewport(window.innerWidth)) {
            preferredPosRef.current = resolveClearSectionTarget(activeSectionRef.current, effectiveSize);
            wakeAvoidanceRef.current();
          }
          runAtPhoneDockThen(() => {
            showTypedMessage({
              kicker: null,
              text: null,
              typingMs: 320,
              displayMs: 4600,
              emote: 'none',
            });
          });
        }, 260);
      }
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeSection, drawerOpen, isActuallyHidden, showNote]);

  // Keep preferred dock strictly at the section's designated anchor spot (or opposite drawer)
  useEffect(() => {
    if (!draggable || typeof window === 'undefined') return;
    if (drawerOpen) {
      userPinnedRef.current = false;
      const margin = window.innerWidth < 640 ? 14 : 28;
      preferredPosRef.current = clampMascotPosition(
        margin,
        window.innerHeight - effectiveSize - (window.innerWidth < 640 ? 18 : 28),
        window.innerWidth,
        window.innerHeight,
        effectiveSize
      );
      wakeAvoidanceRef.current();
      return;
    }
    if (hasCustomPosition && !isScrollingRef.current) return;
    preferredPosRef.current = isScrollingRef.current
      ? resolveSectionDockPosition(
          activeSection,
          window.innerWidth,
          window.innerHeight,
          effectiveSize
        )
      : resolveClearSectionTarget(activeSection, effectiveSize);
    wakeAvoidanceRef.current();
  }, [activeSection, draggable, drawerOpen, effectiveSize, hasCustomPosition]);

  // Calm section-anchored travel on scroll + scroll-stop typing + speed-scroll anger easter egg
  useEffect(() => {
    if (!draggable || typeof window === 'undefined' || isActuallyHidden) return;

    const prefersReduced = window.matchMedia(
      '(prefers-reduced-motion: reduce)'
    ).matches;

    let rafId = 0;
    let lastTime = performance.now();
    let idleTicks = 0;
    let steppingState = false;

    const step = (now: number) => {
      const dt = Math.min(0.05, Math.max(0.008, (now - lastTime) / 1000));
      lastTime = now;

      if (
        !isDraggingRef.current &&
        !isHeldRef.current &&
        !isFallingRef.current &&
        !isActuallyHiddenRef.current &&
        !userPinnedRef.current
      ) {
        // Sit calmly at the exact designated anchor spot for the active section
        // (no frantic wandering around mid-scroll obstacles!).
        const target = preferredPosRef.current;
        const cur = renderPosRef.current;
        const dx = target.x - cur.x;
        const dy = target.y - cur.y;
        const dist = Math.hypot(dx, dy);

        if (dist > 0.6) {
          idleTicks = 0;
          if (!steppingState && dist > 10) {
            steppingState = true;
            setIsStepping(true);
          }
          const factor = prefersReduced ? 1 : 1 - Math.exp(-13.5 * dt);
          const nextPos: MascotPosition =
            dist < 2.0 || factor >= 1
              ? target
              : {
                  x: Math.round((cur.x + dx * factor) * 10) / 10,
                  y: Math.round((cur.y + dy * factor) * 10) / 10,
                };
          renderPosRef.current = nextPos;
          setPosition(nextPos);
          if (nextPos.x !== target.x || nextPos.y !== target.y) {
            rafId = window.requestAnimationFrame(step);
            return;
          }
        }
      }

      if (steppingState) {
        steppingState = false;
        setIsStepping(false);
      }

      // Only fire the queued post-scroll answer AFTER Sugo has fully stopped at its spot!
      if (!isScrollingRef.current && pendingArriveCallbackRef.current) {
        const cb = pendingArriveCallbackRef.current;
        pendingArriveCallbackRef.current = null;
        cb();
      }

      idleTicks += 1;
      if (idleTicks < 12) {
        rafId = window.requestAnimationFrame(step);
      } else {
        rafId = 0;
      }
    };

    const wakeLoop = () => {
      idleTicks = 0;
      if (!rafId) {
        lastTime = performance.now();
        rafId = window.requestAnimationFrame(step);
      }
    };

    const runWhenArrived = (cb: () => void) => {
      const target = preferredPosRef.current;
      const cur = renderPosRef.current;
      const dist = Math.hypot(target.x - cur.x, target.y - cur.y);
      if (dist <= 2.5 || prefersReduced) {
        pendingArriveCallbackRef.current = null;
        cb();
        return;
      }
      pendingArriveCallbackRef.current = cb;
      wakeLoop();
    };

    const flushAfterScrollStop = () => {
      isScrollingRef.current = false;
      if (isHeldRef.current || isDraggingRef.current || isFallingRef.current) return;
      if (!showNote || isActuallyHiddenRef.current) return;

      // Speed-scroll top-to-bottom Easter egg takes priority with angry reaction!
      const mad = pendingMadEventRef.current;
      if (mad) {
        pendingMadEventRef.current = null;
        pendingSectionAnnounceRef.current = false;
        lastAnnouncedSectionRef.current = activeSectionRef.current;
        if (!userPinnedRef.current && !hasCustomPositionRef.current && !isPhoneViewport(window.innerWidth)) {
          preferredPosRef.current = resolveClearSectionTarget(activeSectionRef.current, effectiveSize);
        }
        runWhenArrived(() => {
          runAtPhoneDockThen(() => {
            showTypedMessage({
              kicker: mad.kicker,
              text: mad.text,
              typingMs: 280,
              displayMs: 5600,
              nextMood: mad.mood,
              nextGesture: mad.gesture,
              emote: mad.emote,
            });
          });
        });
        return;
      }

      // Otherwise only speak if the user actually landed on a different section
      if (
        pendingSectionAnnounceRef.current ||
        lastAnnouncedSectionRef.current !== activeSectionRef.current
      ) {
        pendingSectionAnnounceRef.current = false;
        lastAnnouncedSectionRef.current = activeSectionRef.current;
        if (postStopDelayTimerRef.current !== null) {
          window.clearTimeout(postStopDelayTimerRef.current);
        }
        postStopDelayTimerRef.current = window.setTimeout(() => {
          postStopDelayTimerRef.current = null;
          if (isScrollingRef.current || isHeldRef.current || isFallingRef.current) return;
          if (!userPinnedRef.current && !hasCustomPositionRef.current && !isPhoneViewport(window.innerWidth)) {
            preferredPosRef.current = resolveClearSectionTarget(activeSectionRef.current, effectiveSize);
          }
          runWhenArrived(() => {
            runAtPhoneDockThen(() => {
              showTypedMessage({
                kicker: null,
                text: null,
                typingMs: 320,
                displayMs: 4600,
                emote: 'none',
              });
            });
          });
        }, 140);
      }
    };

    const onScrollOrWheel = () => {
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
      const { nextState, event } = stepScrollSpeedState(scrollSpeedRef.current, {
        scrollY: window.scrollY,
        maxScroll,
        viewportHeight: vh,
        nowMs: performance.now(),
      });
      scrollSpeedRef.current = nextState;
      if (event) {
        pendingMadEventRef.current = event;
      }

      // Scrolling takes over from custom still-page placement so Sugo always
      // moves cleanly to the active section's designated anchor spot.
      userPinnedRef.current = false;
      if (hasCustomPositionRef.current) {
        hasCustomPositionRef.current = false;
        setHasCustomPosition(false);
      }
      preferredPosRef.current = resolveSectionDockPosition(
        activeSectionRef.current,
        vw,
        vh,
        effectiveSize
      );

      // Immediately pause/hide typing while the page is moving!
      isScrollingRef.current = true;
      userTookOverRef.current = true;
      introDoneRef.current = true;
      pendingArriveCallbackRef.current = null;
      clearIntroTimers();
      clearBubbleTimers();
      if (postStopDelayTimerRef.current !== null) {
        window.clearTimeout(postStopDelayTimerRef.current);
        postStopDelayTimerRef.current = null;
      }
      setBubbleOpen(false);
      setIsTyping(false);
      setTypedCount(null);
      lockedBubbleSlotRef.current = null;

      wakeLoop();

      if (scrollSettleTimerRef.current !== null) {
        window.clearTimeout(scrollSettleTimerRef.current);
      }
      scrollSettleTimerRef.current = window.setTimeout(() => {
        scrollSettleTimerRef.current = null;
        flushAfterScrollStop();
      }, 420);
    };

    const onResize = () => {
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const nextIsPhone = isPhoneViewport(vw);
      const prevIsPhone = isPhoneViewport(lastViewportWRef.current);
      lastViewportWRef.current = vw;

      userPinnedRef.current = false;
      lockedBubbleSlotRef.current = null;
      clearPhoneSeatTimer();
      setViewportWidth(vw);
      const nextSize = getMascotResponsiveSize(size, vw);
      const nextDock =
        !nextIsPhone && hasCustomPositionRef.current && nextIsPhone === prevIsPhone
          ? clampMascotPosition(
              preferredPosRef.current.x,
              preferredPosRef.current.y,
              vw,
              vh,
              nextSize
            )
          : resolveClearSectionTarget(activeSectionRef.current, nextSize);

      preferredPosRef.current = nextDock;
      if (nextIsPhone !== prevIsPhone) {
        hasCustomPositionRef.current = false;
        setHasCustomPosition(false);
        renderPosRef.current = nextDock;
        setPosition(nextDock);
      }
      wakeLoop();
    };

    // Seed speed-scroll start timestamp if the visitor begins at the top of the page
    if (window.scrollY <= Math.max(220, window.innerHeight * 0.35)) {
      scrollSpeedRef.current = {
        ...scrollSpeedRef.current,
        topVisitedAt: performance.now(),
      };
    }

    wakeAvoidanceRef.current = wakeLoop;
    if (!userPinnedRef.current) {
      wakeLoop();
    }
    window.addEventListener('scroll', onScrollOrWheel, { passive: true });
    window.addEventListener('wheel', onScrollOrWheel, { passive: true });
    window.addEventListener('resize', onResize);

    return () => {
      wakeAvoidanceRef.current = () => {};
      if (rafId) window.cancelAnimationFrame(rafId);
      if (scrollSettleTimerRef.current !== null) {
        window.clearTimeout(scrollSettleTimerRef.current);
        scrollSettleTimerRef.current = null;
      }
      if (postStopDelayTimerRef.current !== null) {
        window.clearTimeout(postStopDelayTimerRef.current);
        postStopDelayTimerRef.current = null;
      }
      window.removeEventListener('scroll', onScrollOrWheel);
      window.removeEventListener('wheel', onScrollOrWheel);
      window.removeEventListener('resize', onResize);
    };
  }, [
    draggable,
    effectiveSize,
    isActuallyHidden,
    showNote,
    size,
  ]);

  // Calm eye tracking
  useEffect(() => {
    if (!interactive || isActuallyHidden) {
      setGaze({ x: 0, y: 0 });
      return;
    }

    const reducedMotion =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reducedMotion) return;

    const handlePointerMove = (e: PointerEvent) => {
      const svg = svgRef.current;
      if (!svg) return;
      const rect = svg.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      const cx = rect.left + rect.width / 2;
      const cy = rect.top + rect.height * 0.38;
      setGaze(computeMascotGaze(e.clientX - cx, e.clientY - cy, 2.5));
    };

    window.addEventListener('pointermove', handlePointerMove, { passive: true });
    return () => {
      window.removeEventListener('pointermove', handlePointerMove);
    };
  }, [interactive, isActuallyHidden]);

  // Free drag-and-drop with hold escalation, cursor-velocity limb physics & hard-drop gravity fall
  useEffect(() => {
    if (!isPressed && !isDragging) return;

    const onWindowPointerMove = (e: PointerEvent) => {
      if (!draggable) return;
      const state = dragRef.current;
      if (!state || e.pointerId !== state.pointerId) return;

      const now = performance.now();
      const dtSec = Math.max(0.008, (now - velocityRef.current.lastT) / 1000);
      const rawVx = (e.clientX - velocityRef.current.lastX) / dtSec;
      const rawVy = (e.clientY - velocityRef.current.lastY) / dtSec;
      velocityRef.current = {
        vx: velocityRef.current.vx * 0.35 + rawVx * 0.65,
        vy: velocityRef.current.vy * 0.35 + rawVy * 0.65,
        lastX: e.clientX,
        lastY: e.clientY,
        lastT: now,
      };

      const dx = e.clientX - state.startX;
      const dy = e.clientY - state.startY;
      if (!state.moved && Math.hypot(dx, dy) >= 5) {
        state.moved = true;
        isDraggingRef.current = true;
        setIsDragging(true);
        startPhysicsLoop();
      }
      if (!state.moved) return;

      userTookOverRef.current = true;
      introDoneRef.current = true;
      clearIntroTimers();
      setHasCustomPosition(true);
      const clamped = clampMascotPosition(
        state.originX + dx,
        state.originY + dy,
        window.innerWidth,
        window.innerHeight,
        effectiveSize
      );
      preferredPosRef.current = clamped;
      renderPosRef.current = clamped;
      userPinnedRef.current = true;
      setPosition(clamped);
    };

    const releasePointer = (e: PointerEvent) => {
      const state = dragRef.current;
      if (state && e.pointerId !== state.pointerId) return;
      const wasDrag = state?.moved ?? false;
      const holdDurationMs = performance.now() - holdStartRef.current;
      clearHoldTimer();
      dragRef.current = null;
      isHeldRef.current = false;
      isDraggingRef.current = false;
      setIsDragging(false);
      setIsPressed(false);

      // Held/dragged for >= 4.2s -> gravity fall to bottom of screen + ouch landing!
      if (draggable && holdDurationMs >= 4200) {
        startGravityFall();
        return;
      }

      if (wasDrag) {
        lockedBubbleSlotRef.current = null;
        const pickedDrop = pickRandomFromList(MAVO_MASCOT_DROP_REACTIONS, dropReactionIndex);
        setDropReactionIndex(pickedDrop.index);
        const timing = pickRandomCardTiming();

        const announceDrop = () => {
          setIsLanding(true);
          if (landTimerRef.current !== null) window.clearTimeout(landTimerRef.current);
          landTimerRef.current = window.setTimeout(() => {
            setIsLanding(false);
            landTimerRef.current = null;
          }, 500);
          showTypedMessage({
            kicker: pickedDrop.item.kicker,
            text: pickedDrop.item.text,
            typingMs: timing.typingMs,
            displayMs: timing.displayMs,
            nextMood: pickedDrop.item.mood,
            nextGesture: pickedDrop.item.gesture,
            emote: pickedDrop.item.emote,
          });
        };

        if (isPhoneViewport(window.innerWidth)) {
          runAtPhoneDockThen(announceDrop);
        } else {
          preferredPosRef.current = { ...renderPosRef.current };
          userPinnedRef.current = true;
          announceDrop();
        }
      } else if (draggable) {
        // On desktop/tablet keep Sugo anchored right where tapped;
        // on phone, move to a designated safe spot first before answering.
        preferredPosRef.current = { ...renderPosRef.current };
        userPinnedRef.current = true;
        triggerTap();
      }
    };

    window.addEventListener('pointermove', onWindowPointerMove);
    window.addEventListener('pointerup', releasePointer);
    window.addEventListener('pointercancel', releasePointer);
    return () => {
      window.removeEventListener('pointermove', onWindowPointerMove);
      window.removeEventListener('pointerup', releasePointer);
      window.removeEventListener('pointercancel', releasePointer);
    };
  });

  useEffect(() => {
    return () => {
      clearIntroTimers();
      clearTicketTimers();
      clearHoldTimer();
      clearBubbleTimers();
      clearPhoneSeatTimer();
      if (emoteTimerRef.current !== null) window.clearTimeout(emoteTimerRef.current);
      if (landTimerRef.current !== null) window.clearTimeout(landTimerRef.current);
      if (physicsRafRef.current) window.cancelAnimationFrame(physicsRafRef.current);
      if (fallRafRef.current) window.cancelAnimationFrame(fallRafRef.current);
    };
  }, []);

  const triggerTap = () => {
    if (!interactive) return;
    userTookOverRef.current = true;
    introDoneRef.current = true;
    clearIntroTimers();
    clearTicketTimers();

    const reaction = pickRandomMascotTapReaction({
      lineIndex,
      gestureIndex,
      mood: overrideMood,
    });
    setGestureIndex(reaction.gestureIndex);
    setLineIndex(reaction.lineIndex);

    runAtPhoneDockThen(() => {
      showTypedMessage({
        kicker: TAP_KICKER_BY_LINE_ID[reaction.line.id] ?? reaction.kicker,
        text: reaction.line.text,
        typingMs: reaction.typingMs,
        displayMs: reaction.displayMs,
        nextMood: reaction.mood,
        nextGesture: reaction.gesture,
        emote: reaction.emote,
      });

      onInteract?.(reaction.line.text, reaction.mood);
    });
  };

  const handleHideForSession = () => {
    clearIntroTimers();
    clearTicketTimers();
    clearHoldTimer();
    clearBubbleTimers();
    clearPhoneSeatTimer();
    setSessionHidden(true);
    onHideForSession?.();
  };

  const handlePointerDown = (e: ReactPointerEvent<HTMLButtonElement>) => {
    if (e.button > 0) return;
    if (fallRafRef.current) {
      window.cancelAnimationFrame(fallRafRef.current);
      fallRafRef.current = 0;
      isFallingRef.current = false;
      setIsFalling(false);
    }

    userTookOverRef.current = true;
    introDoneRef.current = true;
    clearIntroTimers();
    clearTicketTimers();
    clearBubbleTimers();
    clearPhoneSeatTimer();
    clearHoldTimer();
    setBubbleOpen(false);
    setIsTyping(false);
    setIsPressed(true);
    isHeldRef.current = true;
    holdStartRef.current = performance.now();

    // Start happy, then live-escalate to worried (2.4s) and angry (4.2s) if held
    setOverrideMood('happy');
    setActiveEmote('none');
    holdEscalationIntervalRef.current = window.setInterval(() => {
      if (!isHeldRef.current) {
        clearHoldTimer();
        return;
      }
      const nextHold = resolveHoldMood(performance.now() - holdStartRef.current);
      setOverrideMood(nextHold.mood);
      setActiveEmote(nextHold.emote);
    }, 180);

    velocityRef.current = {
      vx: 0,
      vy: 0,
      lastX: e.clientX,
      lastY: e.clientY,
      lastT: performance.now(),
    };

    if (!draggable) return;
    dragRef.current = {
      pointerId: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      originX: renderPosRef.current.x,
      originY: renderPosRef.current.y,
      moved: false,
    };
  };

  const handleClick = () => {
    if (draggable) return;
    triggerTap();
  };

  if (sessionHidden) {
    return null;
  }

  const noteVars = {
    '--mascot-bubble-bg': palette.bubbleBg,
    '--mascot-bubble-border': palette.bubbleBorder,
    '--mascot-bubble-highlight': palette.bubbleHighlight,
    '--mascot-bubble-text': palette.bubbleText,
    '--mascot-bubble-meta': palette.bubbleMeta,
    ...(draggable && smartBubbleLayout
      ? {
          left: `${smartBubbleLayout.offsetX}px`,
          top: `${smartBubbleLayout.offsetY}px`,
          width: `${smartBubbleLayout.maxWidth}px`,
          maxWidth: `${smartBubbleLayout.maxWidth}px`,
        }
      : {}),
  } as CSSProperties;

  const floatingStyle: CSSProperties | undefined = draggable
    ? {
        left: `${position.x}px`,
        top: `${position.y}px`,
        width: `${effectiveSize}px`,
        height: `${effectiveSize}px`,
      }
    : undefined;

  const artwork = (
    <svg
      ref={svgRef}
      width={effectiveSize}
      height={effectiveSize}
      viewBox="0 0 144 138"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className="mavo-mascot-svg"
      aria-hidden={interactive ? 'true' : undefined}
      role={interactive ? undefined : 'img'}
      aria-label={interactive ? undefined : accessibleLabel}
    >
      <defs>
        <clipPath id={visorClipId}>
          <rect x="46" y="38" width="52" height="32" rx="12" />
        </clipPath>
        <clipPath id={pocketClipId}>
          <rect x="-24" y="0" width="200" height="89.5" />
        </clipPath>
      </defs>

      {/* Surface shadow strictly visible when free & resting (hidden when pressed/dragged/falling) */}
      <ellipse
        className="mavo-mascot-shadow"
        cx="72"
        cy="126"
        rx="30"
        ry="4.5"
        fill={palette.shadow}
      />

      {/* Emote badges above/beside Sugo */}
      {(activeEmote === 'spark' || activeEmote === 'cheer') && (
        <g className="mavo-mascot-emote" aria-hidden="true">
          <path
            d="M114 14L116 19.5L121.5 21.5L116 23.5L114 29L112 23.5L106.5 21.5L112 19.5Z"
            fill={palette.lime}
            stroke={palette.shellStroke}
            strokeWidth="1.2"
            strokeLinejoin="round"
          />
          <circle cx="31" cy="21" r="3" fill={palette.lime} stroke={palette.shellStroke} strokeWidth="1.2" />
        </g>
      )}
      {activeEmote === 'cozy-sit' && (
        <g className="mavo-mascot-emote" aria-hidden="true">
          <circle cx="114" cy="20" r="3" fill={palette.lime} opacity="0.9" />
          <circle cx="122" cy="14" r="2.1" fill={palette.lime} opacity="0.7" />
        </g>
      )}
      {activeEmote === 'peek' && (
        <g className="mavo-mascot-emote" aria-hidden="true">
          <text
            x="114"
            y="26"
            fontSize="16"
            fontWeight="800"
            fontFamily="Manrope, Inter, sans-serif"
            fill={palette.shell}
          >
            ?
          </text>
        </g>
      )}
      {(activeEmote === 'sweat' || activeEmote === 'tear') && (
        <g className="mavo-mascot-emote mavo-mascot-emote--sweat" aria-hidden="true">
          <path
            d="M112 20C112 20 117 27 117 30.5C117 33.3 114.8 35.5 112 35.5C109.2 35.5 107 33.3 107 30.5C107 27 112 20 112 20Z"
            fill={activeEmote === 'tear' ? '#38BDF8' : '#60B8FF'}
            stroke={palette.shellStroke}
            strokeWidth="1.4"
          />
          <circle cx="110.4" cy="30" r="1.2" fill="#FFFFFF" opacity="0.85" />
        </g>
      )}
      {activeEmote === 'angry' && (
        <g className="mavo-mascot-emote mavo-mascot-emote--angry" aria-hidden="true">
          <path
            d="M107 16C110 19.5 110 21.5 106 23M117 15C114 18.5 114 20.5 118 22M109 28C112 24 114.5 24 117 28M118 26C114.5 23.5 114.5 21.5 118.5 19"
            stroke="#EF4444"
            strokeWidth="2.8"
            strokeLinecap="round"
            fill="none"
          />
        </g>
      )}
      {activeEmote === 'ouch' && (
        <g className="mavo-mascot-emote mavo-mascot-emote--ouch" aria-hidden="true">
          <circle cx="58" cy="7" r="3" fill={palette.lime} stroke={palette.shellStroke} strokeWidth="1.2" />
          <circle cx="72" cy="4" r="2.7" fill="#FACC15" stroke={palette.shellStroke} strokeWidth="1.2" />
          <circle cx="86" cy="7" r="3" fill={palette.lime} stroke={palette.shellStroke} strokeWidth="1.2" />
        </g>
      )}
      {activeEmote === 'okay' && (
        <g className="mavo-mascot-emote" aria-hidden="true">
          <circle cx="114" cy="21" r="8" fill={palette.lime} stroke={palette.shellStroke} strokeWidth="1.5" />
          <path
            d="M110.5 21.2L113 23.7L117.8 18.4"
            stroke="#121212"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </g>
      )}

      {/* Outer physics torso group */}
      <g ref={bodyPhysRef}>
        <g className="mavo-mascot-body">
          {/* Compact Doraemon-balanced Left Leg + Rounded Foot */}
          <g ref={leftLegPhysRef}>
            <g className="mavo-pose-leg-left">
              <rect
                x="49.5"
                y="90"
                width="13"
                height="20"
                rx="6.5"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <rect
                x="45.5"
                y="106"
                width="20.5"
                height="12"
                rx="6"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <rect x="49" y="112" width="13.5" height="2.6" rx="1.3" fill={palette.lime} />
            </g>
          </g>

          {/* Compact Doraemon-balanced Right Leg + Rounded Foot */}
          <g ref={rightLegPhysRef}>
            <g className="mavo-pose-leg-right">
              <rect
                x="81.5"
                y="90"
                width="13"
                height="20"
                rx="6.5"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <rect
                x="78"
                y="106"
                width="20.5"
                height="12"
                rx="6"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <rect x="81.5" y="112" width="13.5" height="2.6" rx="1.3" fill={palette.lime} />
            </g>
          </g>

          {/* Balanced Left Arm hanging relaxed down at rest (FREE hand) */}
          <g ref={leftArmPhysRef}>
            <g className="mavo-pose-arm-left">
              <line
                x1="38"
                y1="61"
                x2="22"
                y2="75"
                stroke={palette.shellStroke}
                strokeWidth="15.2"
                strokeLinecap="round"
              />
              <line
                x1="38"
                y1="61"
                x2="22"
                y2="75"
                stroke={palette.shell}
                strokeWidth="11.6"
                strokeLinecap="round"
              />
              <circle
                cx="20"
                cy="77"
                r="6.8"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <circle cx="20" cy="77" r="2.3" fill={palette.lime} />
            </g>
          </g>

          {/* Twin angled architectural crest strokes + Signal Lime dot */}
          <path
            d="M54 25L60.5 13C61.5 11.1 64 10.8 65.6 12.3L70.5 18.5"
            stroke={palette.shell}
            strokeWidth="6"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
          <path
            d="M69.5 24L76 13C77 11.1 79.5 10.8 81.1 12.3L86 18.5"
            stroke={palette.shell}
            strokeWidth="6"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
          <circle
            className="mavo-mascot-dot"
            cx="93"
            cy="16"
            r="5.2"
            fill={palette.lime}
            stroke={palette.shellStroke}
            strokeWidth="1.8"
          />

          {/* Compact Doraemon-friendly squircle body/head */}
          <rect
            x="36"
            y="23"
            width="72"
            height="72"
            rx="26"
            fill={palette.shell}
            stroke={palette.shellStroke}
            strokeWidth="2"
          />
          <rect x="39.5" y="26.5" width="65" height="65" rx="23" fill={palette.shellInner} />

          {/* Ledger visor face */}
          <rect
            x="46"
            y="38"
            width="52"
            height="32"
            rx="12"
            fill={palette.face}
            stroke={palette.faceStroke}
            strokeWidth="1.8"
          />

          {/* Subtle voucher notches inside visor top */}
          <rect x="54" y="42" width="8.5" height="1.9" rx="0.95" fill={palette.ink} opacity="0.22" />
          <rect x="81.5" y="42" width="8.5" height="1.9" rx="0.95" fill={palette.ink} opacity="0.22" />

          {/* Rich 9-mood facial expressions clipped cleanly inside visor */}
          <g clipPath={`url(#${visorClipId})`}>
            <g className="mavo-mascot-eyes" transform={`translate(${effectiveGaze.x} ${effectiveGaze.y})`}>
              {resolvedMood === 'ouch' ? (
                <>
                  <path d="M55.5 48.5L63.5 55.5M63.5 48.5L55.5 55.5" stroke={palette.eye} strokeWidth="2.8" strokeLinecap="round" />
                  <path d="M80.5 48.5L88.5 55.5M88.5 48.5L80.5 55.5" stroke={palette.eye} strokeWidth="2.8" strokeLinecap="round" />
                </>
              ) : resolvedMood === 'angry' ? (
                <>
                  <path d="M54.5 45.8L64.5 49.4" stroke={palette.eye} strokeWidth="2.6" strokeLinecap="round" />
                  <path d="M89.5 45.8L79.5 49.4" stroke={palette.eye} strokeWidth="2.6" strokeLinecap="round" />
                  <rect x="56" y="49.5" width="7.2" height="7" rx="3" fill={palette.eye} />
                  <rect x="80.8" y="49.5" width="7.2" height="7" rx="3" fill={palette.eye} />
                </>
              ) : resolvedMood === 'sad' ? (
                <>
                  <path d="M54.5 48.2L63.5 45.2" stroke={palette.eye} strokeWidth="2.3" strokeLinecap="round" />
                  <path d="M89.5 48.2L80.5 45.2" stroke={palette.eye} strokeWidth="2.3" strokeLinecap="round" />
                  <ellipse cx="59.5" cy="53.6" rx="3.2" ry="4" fill={palette.eye} />
                  <ellipse cx="84.5" cy="53.6" rx="3.2" ry="4" fill={palette.eye} />
                  <circle cx="58.6" cy="52" r="1.2" fill={palette.pupilHighlight} />
                  <circle cx="83.6" cy="52" r="1.2" fill={palette.pupilHighlight} />
                  <path d="M54.5 58C54.5 58 56.2 60.4 56.2 61.8C56.2 62.9 55.4 63.7 54.5 63.7C53.6 63.7 52.8 62.9 52.8 61.8C52.8 60.4 54.5 58 54.5 58Z" fill="#38BDF8" />
                </>
              ) : resolvedMood === 'worried' ? (
                <>
                  <path d="M54.5 48.5L63.5 45.6" stroke={palette.eye} strokeWidth="2.2" strokeLinecap="round" />
                  <path d="M89.5 48.5L80.5 45.6" stroke={palette.eye} strokeWidth="2.2" strokeLinecap="round" />
                  <ellipse cx="59.5" cy="53" rx="3.4" ry="4.4" fill={palette.eye} />
                  <ellipse cx="84.5" cy="53" rx="3.4" ry="4.4" fill={palette.eye} />
                  <circle cx="58.7" cy="51.5" r="1.2" fill={palette.pupilHighlight} />
                  <circle cx="83.7" cy="51.5" r="1.2" fill={palette.pupilHighlight} />
                </>
              ) : resolvedMood === 'wink' || activeEmote === 'wink' ? (
                <>
                  <path d="M55.5 53C57.5 49.8 61.5 49.8 63.5 53" stroke={palette.eye} strokeWidth="3" strokeLinecap="round" />
                  <rect x="81" y="48" width="7.2" height="9.6" rx="3.6" fill={palette.eye} />
                  <circle cx="85.5" cy="50.8" r="1.3" fill={palette.pupilHighlight} />
                </>
              ) : resolvedMood === 'happy' || resolvedMood === 'okay' || resolvedGesture === 'arms-open' || resolvedGesture === 'cheer' ? (
                <>
                  <path d="M55.5 53.5C57.5 49.8 61.5 49.8 63.5 53.5" stroke={palette.eye} strokeWidth="3" strokeLinecap="round" />
                  <path d="M80.5 53.5C82.5 49.8 86.5 49.8 88.5 53.5" stroke={palette.eye} strokeWidth="3" strokeLinecap="round" />
                </>
              ) : resolvedMood === 'focused' ? (
                <>
                  <rect x="56" y="48.5" width="7" height="8.5" rx="3.5" fill={palette.eye} />
                  <rect x="81" y="48.5" width="7" height="8.5" rx="3.5" fill={palette.eye} />
                  <path d="M54.5 46.2L63.5 47.4" stroke={palette.eye} strokeWidth="1.9" strokeLinecap="round" />
                  <path d="M89.5 46.2L80.5 47.4" stroke={palette.eye} strokeWidth="1.9" strokeLinecap="round" />
                </>
              ) : (
                <>
                  <rect x="55.8" y="48" width="7.2" height="9.6" rx="3.6" fill={palette.eye} />
                  <rect x="81" y="48" width="7.2" height="9.6" rx="3.6" fill={palette.eye} />
                  <circle cx="60.3" cy="50.8" r="1.3" fill={palette.pupilHighlight} />
                  <circle cx="85.5" cy="50.8" r="1.3" fill={palette.pupilHighlight} />
                </>
              )}
            </g>

            {/* Mood-matched mouths */}
            {resolvedMood === 'ouch' ? (
              <path
                d="M64.5 61.5Q67 59 69.5 61.5T74.5 61.5T79.5 61.5"
                stroke={palette.eye}
                strokeWidth="2.3"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedMood === 'angry' ? (
              <path
                d="M66 63.5C69 60.2 75 60.2 78 63.5"
                stroke={palette.eye}
                strokeWidth="2.5"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedMood === 'sad' ? (
              <path
                d="M66.5 63.8C69.5 60.6 74.5 60.6 77.5 63.8"
                stroke={palette.eye}
                strokeWidth="2.3"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedMood === 'worried' ? (
              <path
                d="M66.5 62.5Q69.2 60.8 72 62.5T77.5 62.5"
                stroke={palette.eye}
                strokeWidth="2.2"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedMood === 'happy' || resolvedMood === 'waving' || resolvedGesture === 'cheer' ? (
              <path
                d="M66 60.5C69 64.2 75 64.2 78 60.5"
                stroke={palette.eye}
                strokeWidth="2.5"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedMood === 'okay' ? (
              <path
                d="M67 61.5C70 63.8 74.8 63.8 77.5 60.2"
                stroke={palette.eye}
                strokeWidth="2.4"
                strokeLinecap="round"
                fill="none"
              />
            ) : resolvedGesture === 'shrug' ? (
              <path
                d="M67.5 62C70 60.8 74 60.8 76.5 62"
                stroke={palette.eye}
                strokeWidth="2.2"
                strokeLinecap="round"
              />
            ) : (
              <path
                d="M67.5 61.5C70 63.1 74 63.1 76.5 61.5"
                stroke={palette.eye}
                strokeWidth="2.2"
                strokeLinecap="round"
              />
            )}
          </g>

          {/* Pocket back slit */}
          <rect x="55.5" y="78.2" width="33" height="2.6" rx="1.3" fill="#0B0C0E" />

          {/* Pocket-tucked ₹ voucher ticket (slides up & right during idle pull-inspect-tuck!) */}
          <g clipPath={`url(#${pocketClipId})`}>
            <g className="mavo-pocket-ticket">
              <path
                d="M62.5 69H81.5C82.9 69 84 70.1 84 71.5V76.3C82.8 76.3 81.9 77.2 81.9 78.4C81.9 79.6 82.8 80.5 84 80.5V88C84 89.4 82.9 90.5 81.5 90.5H62.5C61.1 90.5 60 89.4 60 88V80.5C61.2 80.5 62.1 79.6 62.1 78.4C62.1 77.2 61.2 76.3 60 76.3V71.5C60 70.1 61.1 69 62.5 69Z"
                fill={palette.ticketBg}
                stroke={palette.ticketStroke}
                strokeWidth="1.6"
                strokeLinejoin="round"
              />
              <rect x="64" y="72.4" width="16" height="2.6" rx="1.3" fill={palette.lime} />
              <text
                x="72"
                y="83.6"
                textAnchor="middle"
                fontSize="9.8"
                fontWeight="800"
                fontFamily="Manrope, Inter, sans-serif"
                fill="#121212"
              >
                ₹
              </text>
            </g>
          </g>

          {/* Front Doraemon-style belly pocket pouch flap drawn OVER ticket bottom */}
          <path
            d="M54 79.5H90V84.5C90 89.2 86 92 81 92H63C58 92 54 89.2 54 84.5Z"
            fill={palette.shell}
            stroke={palette.shellStroke}
            strokeWidth="1.7"
            strokeLinejoin="round"
          />
          <rect x="63" y="84.2" width="18" height="2.4" rx="1.2" fill={palette.lime} opacity="0.92" />

          {/* Balanced Right Arm hanging relaxed down at rest (FREE hand — no glued ticket!) */}
          <g ref={rightArmPhysRef}>
            <g className="mavo-pose-arm-right">
              <line
                x1="106"
                y1="61"
                x2="122"
                y2="75"
                stroke={palette.shellStroke}
                strokeWidth="15.2"
                strokeLinecap="round"
              />
              <line
                x1="106"
                y1="61"
                x2="122"
                y2="75"
                stroke={palette.shell}
                strokeWidth="11.6"
                strokeLinecap="round"
              />
              <circle
                cx="124"
                cy="77"
                r="6.8"
                fill={palette.shell}
                stroke={palette.shellStroke}
                strokeWidth="1.8"
              />
              <circle cx="124" cy="77" r="2.3" fill={palette.lime} />

              {/* Palm-gripped ₹ ticket rides rigidly inside Sugo's right arm (never detaches!) */}
              <g className="mavo-hand-ticket" transform="translate(124 76) rotate(28)">
                <g className="mavo-hand-ticket-inner">
                  <path
                    d="M-9.5 -23H9.5C10.9 -23 12 -21.9 12 -20.5V-15.5C10.8 -15.5 9.9 -14.6 9.9 -13.4C9.9 -12.2 10.8 -11.3 12 -11.3V-1.5C12 -0.1 10.9 1 9.5 1H-9.5C-10.9 1 -12 -0.1 -12 -1.5V-11.3C-10.8 -11.3 -9.9 -12.2 -9.9 -13.4C-9.9 -14.6 -10.8 -15.5 -12 -15.5V-20.5C-12 -21.9 -10.9 -23 -9.5 -23Z"
                    fill={palette.ticketBg}
                    stroke={palette.ticketStroke}
                    strokeWidth="1.6"
                    strokeLinejoin="round"
                  />
                  <rect x="-8" y="-19.5" width="16" height="2.7" rx="1.35" fill={palette.lime} />
                  <text
                    x="0"
                    y="-7.5"
                    textAnchor="middle"
                    fontSize="10.2"
                    fontWeight="800"
                    fontFamily="Manrope, Inter, sans-serif"
                    fill="#121212"
                  >
                    ₹
                  </text>
                  <ellipse
                    cx="-4.2"
                    cy="-0.2"
                    rx="4.3"
                    ry="2.8"
                    fill={palette.shell}
                    stroke={palette.shellStroke}
                    strokeWidth="1.4"
                  />
                  <circle cx="-4.2" cy="-0.2" r="1.2" fill={palette.lime} />
                </g>
              </g>
            </g>
          </g>
        </g>
      </g>
    </svg>
  );

  const classes = [
    'mavo-mascot-wrap',
    draggable ? 'mavo-mascot-floating' : '',
    bubblePlacement === 'left' ? 'mavo-mascot-wrap--bubble-left' : '',
    bubblePlacement === 'above' ? 'mavo-mascot-wrap--bubble-above' : '',
    bubblePlacement === 'below' ? 'mavo-mascot-wrap--bubble-below' : '',
    drawerOpen ? 'is-over-drawer' : '',
    isDragging ? 'is-dragging' : '',
    isFalling ? 'is-falling' : '',
    isPhysicsActive ? 'is-physics-active' : '',
    isPhoneSeating ? 'is-phone-seating' : '',
    isLanding ? 'is-landing' : '',
    isOuchLanding ? 'is-ouch-landing' : '',
    hideShadow ? 'is-shadow-hidden' : '',
    hidden ? 'is-hidden' : '',
    className,
  ]
    .filter(Boolean)
    .join(' ');

  return (
    <div
      ref={floatingRef}
      className={classes}
      style={floatingStyle}
      data-testid="mavo-mascot"
      data-mood={resolvedMood}
      data-gesture={resolvedGesture}
      data-emote={activeEmote}
      data-ticket-phase={ticketPhase}
      data-section={activeSection}
      data-theme-mode={theme}
      data-viewport-mode={isPhone ? 'phone' : viewportWidth <= 1024 ? 'tablet' : 'desktop'}
      data-shadow-visible={hideShadow ? 'false' : 'true'}
      data-drawer-open={drawerOpen ? 'true' : 'false'}
      data-bubble-open={noteVisible ? 'true' : 'false'}
      data-bubble-placement={bubblePlacement}
    >
      {interactive ? (
        <button
          type="button"
          className={`mavo-mascot-btn${isPressed ? ' is-pressed' : ''}`}
          onPointerDown={handlePointerDown}
          onClick={handleClick}
          onKeyDown={(e) => {
            if (draggable && (e.key === 'Enter' || e.key === ' ')) {
              e.preventDefault();
              triggerTap();
            }
          }}
          aria-label={`${accessibleLabel}. ${displayedKicker ? `${displayedKicker}: ` : ''}${displayedText}${
            draggable ? ' Drag anywhere on screen or tap.' : ' Tap to interact.'
          }`}
        >
          {artwork}
        </button>
      ) : (
        <div className="mavo-mascot-static">{artwork}</div>
      )}

      {noteVisible && (
        <div
          ref={noteRef}
          className="mavo-mascot-note"
          data-smart-layout={draggable && smartBubbleLayout ? 'true' : undefined}
          style={noteVars}
          onMouseEnter={() => setIsNoteHovered(true)}
          onMouseLeave={() => setIsNoteHovered(false)}
        >
          <div className="mavo-mascot-note-head">
            <span className="mavo-mascot-note-meta">
              <span className="mavo-mascot-note-name">{resolvedName}</span>
              {displayedKicker && (
                <>
                  <span className="mavo-mascot-note-sep" aria-hidden="true">
                    ·
                  </span>
                  <span className="mavo-mascot-note-kicker">{displayedKicker}</span>
                </>
              )}
            </span>
          </div>

          {draggable && (
            <button
              type="button"
              className="mavo-mascot-note-dismiss"
              aria-label={`Close ${resolvedName} card`}
              onClick={() => {
                preferredPosRef.current = { ...renderPosRef.current };
                clearBubbleTimers();
                setBubbleOpen(false);
              }}
            >
              <svg width="14" height="14" viewBox="0 0 16 16" fill="none" aria-hidden="true">
                <path
                  d="M4 4L12 12M12 4L4 12"
                  stroke="currentColor"
                  strokeWidth="1.9"
                  strokeLinecap="round"
                />
              </svg>
            </button>
          )}

          {isTyping ? (
            <span
              className="mavo-mascot-typing"
              role="status"
              aria-label={`${resolvedName} is typing`}
            >
              <i />
              <i />
              <i />
            </span>
          ) : (
            <span className="mavo-mascot-note-text mavo-mascot-type-stack">
              <span className="mavo-mascot-type-sizer" aria-hidden="true">
                {displayedText}
              </span>
              <span className="mavo-mascot-type-live">
                {visibleText}
                {typedCount !== null && typedCount < displayedText.length && (
                  <span className="mavo-mascot-caret" aria-hidden="true" />
                )}
              </span>
            </span>
          )}

          {draggable && (
            <div className="mavo-mascot-note-actions">
              <button
                type="button"
                className="mavo-mascot-hide-btn"
                data-testid="mavo-mascot-hide-btn"
                onClick={handleHideForSession}
              >
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                  <path
                    d="M17.94 17.94A10.94 10.94 0 0 1 12 20c-7 0-11-8-11-8a21.77 21.77 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a21.84 21.84 0 0 1-2.16 3.19M1 1l22 22"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
                <span>Hide {resolvedName}</span>
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
