import assert from 'node:assert/strict';
import test from 'node:test';
import {
  MAVO_MASCOT_DEFAULT_NAME,
  MAVO_MASCOT_DROP_REACTIONS,
  MAVO_MASCOT_INTRO_SEQUENCE,
  MAVO_MASCOT_LINES,
  MAVO_MASCOT_OUCH_REACTIONS,
  buildMascotIntroSequence,
  clampMascotPosition,
  computeMascotGaze,
  computeRectOverlapArea,
  createInitialLimbPhysics,
  createScrollSpeedState,
  getMascotResponsiveSize,
  getNextMascotGesture,
  getNextMascotLine,
  getPhoneDockSpots,
  getTimeOfDayGreeting,
  isAtPhoneDockSpot,
  pickRandomCardTiming,
  pickRandomItemIndex,
  pickRandomMascotTapReaction,
  resolveBubblePlacement,
  resolveBubbleSide,
  resolveClearMascotPosition,
  resolveHoldMood,
  resolveMascotPalette,
  resolveMascotSectionGuide,
  resolveNearestPhoneDockSpot,
  resolvePhoneCardLayout,
  resolveSectionDockPosition,
  resolveSmartBubbleLayout,
  stepMascotLimbPhysics,
  stepScrollSpeedState,
} from './mascot';

test('computeMascotGaze returns zeroed gaze for tiny or invalid deltas', () => {
  assert.deepEqual(computeMascotGaze(0, 0), { x: 0, y: 0 });
  assert.deepEqual(computeMascotGaze(0.4, 0.3), { x: 0, y: 0 });
  assert.deepEqual(computeMascotGaze(Number.NaN, 20), { x: 0, y: 0 });
});

test('computeMascotGaze scales smoothly and clamps to maxOffset', () => {
  const farRight = computeMascotGaze(900, 0, 2.4);
  assert.equal(farRight.x, 2.4);
  assert.equal(farRight.y, 0);

  const diagonal = computeMascotGaze(300, -400, 2.5);
  assert.ok(Math.hypot(diagonal.x, diagonal.y) <= 2.51);
  assert.ok(diagonal.x > 0 && diagonal.y < 0);
});

test('clampMascotPosition lets user drop mascot anywhere while staying safely in viewport', () => {
  const mid = clampMascotPosition(420, 310, 1440, 900, 88);
  assert.deepEqual(mid, { x: 420, y: 310 });

  const offTopLeft = clampMascotPosition(-40, 10, 1440, 900, 88);
  assert.equal(offTopLeft.x, 14);
  assert.equal(offTopLeft.y, 78);

  const offBottomRight = clampMascotPosition(2000, 1200, 1440, 900, 88);
  assert.equal(offBottomRight.x, 1440 - 88 - 14);
  assert.equal(offBottomRight.y, 900 - 88 - 14);
});

test('resolveBubbleSide flips speech note away from screen edges', () => {
  assert.equal(resolveBubbleSide(40, 88, 1440), 'right');
  assert.equal(resolveBubbleSide(1200, 88, 1440), 'left');
});

test('resolveBubblePlacement prevents glass card clipping on narrow mobile screens', () => {
  assert.equal(resolveBubblePlacement(14, 700, 68, 390, 244, 88), 'right');
  assert.equal(resolveBubblePlacement(308, 700, 68, 390, 244, 88), 'left');
  assert.equal(resolveBubblePlacement(150, 700, 68, 390, 244, 88), 'above');
});

test('resolveSmartBubbleLayout avoids phone preview, text blocks, and picks top/bottom/left/right', () => {
  const phone = { left: 790, top: 140, right: 1120, bottom: 760 };
  const nearPhone = resolveSmartBubbleLayout({
    x: 660,
    y: 420,
    size: 114,
    viewportWidth: 1440,
    viewportHeight: 900,
    noteWidth: 264,
    noteHeight: 112,
    obstacles: [phone],
  });
  assert.equal(nearPhone.placement, 'left');
  assert.equal(computeRectOverlapArea(nearPhone.rect, phone), 0);

  // Squeezed in a corridor between hero text on left and phone on right -> opens ABOVE with 0 overlap!
  const leftCopy = { left: 260, top: 405, right: 560, bottom: 530 };
  const rightPhone = { left: 720, top: 405, right: 1060, bottom: 530 };
  const squeezed = resolveSmartBubbleLayout({
    x: 584,
    y: 410,
    size: 114,
    viewportWidth: 1440,
    viewportHeight: 900,
    noteWidth: 264,
    noteHeight: 112,
    obstacles: [leftCopy, rightPhone],
  });
  assert.equal(squeezed.placement, 'above');
  assert.equal(computeRectOverlapArea(squeezed.rect, leftCopy), 0);
  assert.equal(computeRectOverlapArea(squeezed.rect, rightPhone), 0);

  // Same squeeze PLUS banner right above -> opens BELOW with 0 overlap!
  const topBanner = { left: 300, top: 260, right: 980, bottom: 390 };
  const squeezedTop = resolveSmartBubbleLayout({
    x: 584,
    y: 410,
    size: 114,
    viewportWidth: 1440,
    viewportHeight: 900,
    noteWidth: 264,
    noteHeight: 112,
    obstacles: [leftCopy, rightPhone, topBanner],
  });
  assert.equal(squeezedTop.placement, 'below');
  assert.equal(computeRectOverlapArea(squeezedTop.rect, topBanner), 0);
  assert.ok(squeezedTop.rect.bottom <= 900 - 10);

  // Narrow 210px gap to the right of Sugo wraps card maxWidth cleanly inside the gap
  const rightWall = { left: 430, top: 340, right: 900, bottom: 600 };
  const leftWall = { left: 0, top: 340, right: 90, bottom: 600 };
  const wrapped = resolveSmartBubbleLayout({
    x: 100,
    y: 410,
    size: 114,
    viewportWidth: 1440,
    viewportHeight: 900,
    noteWidth: 264,
    noteHeight: 112,
    obstacles: [leftWall, rightWall],
  });
  assert.equal(wrapped.placement, 'right');
  assert.ok(wrapped.maxWidth < 264, 'card should wrap narrower than full width to fit the gap');
  assert.equal(computeRectOverlapArea(wrapped.rect, rightWall), 0);
});

test('resolveClearMascotPosition moves Sugo out of foreground obstacle rects', () => {
  const blocker = { left: 16, top: 750, right: 420, bottom: 890 };
  const resolved = resolveClearMascotPosition({
    preferred: { x: 24, y: 788 },
    current: { x: 24, y: 788 },
    viewportWidth: 1440,
    viewportHeight: 900,
    size: 88,
    obstacles: [blocker],
    includeNote: true,
    noteWidth: 250,
    noteHeight: 80,
  });

  const resolvedRect = {
    left: resolved.x,
    top: resolved.y,
    right: resolved.x + 88,
    bottom: resolved.y + 88,
  };
  assert.equal(computeRectOverlapArea(resolvedRect, blocker), 0);
});

test('resolveClearMascotPosition with includeNote false keeps Sugo anchored beside nearby obstacles', () => {
  const beside = { left: 140, top: 750, right: 420, bottom: 890 };
  const bodyOnly = resolveClearMascotPosition({
    preferred: { x: 24, y: 760 },
    current: { x: 24, y: 760 },
    viewportWidth: 1440,
    viewportHeight: 900,
    size: 100,
    obstacles: [beside],
    includeNote: false,
  });
  assert.deepEqual(bodyOnly, { x: 24, y: 760 });
});

test('resolveMascotSectionGuide names mascot Sugo and describes each section clearly', () => {
  assert.equal(MAVO_MASCOT_DEFAULT_NAME, 'Sugo');

  const galleryStart = resolveMascotSectionGuide('showcase', { galleryStageIndex: 0 });
  assert.match(galleryStart.kicker, /Gallery/);
  assert.match(galleryStart.summary, /4 scrolls/i);
  assert.match(galleryStart.summary, /3 more/i);

  const galleryLast = resolveMascotSectionGuide('showcase', { galleryStageIndex: 3 });
  assert.match(galleryLast.summary, /4 of 4/i);

  const craftGuide = resolveMascotSectionGuide('craft', { ledgerTabLabel: 'GST' });
  assert.equal(craftGuide.kicker, 'System Ledger');
  assert.match(craftGuide.summary, /Purchase.*Expense.*GST/);

  const brandGuide = resolveMascotSectionGuide('brand-cards');
  assert.equal(brandGuide.kicker, 'Brand');
  assert.match(brandGuide.summary, /retail.*wholesale/i);

  const aboutGuide = resolveMascotSectionGuide('about');
  assert.equal(aboutGuide.kicker, 'About');
  assert.match(aboutGuide.summary, /Owner's Declaration/i);
  assert.match(aboutGuide.summary, /Change Log/i);
  assert.match(aboutGuide.summary, /Terms and Conditions/i);
  assert.match(aboutGuide.summary, /Privacy Policy/i);

  const drawerGuide = resolveMascotSectionGuide('hero', { drawerOpen: true });
  assert.equal(drawerGuide.kicker, 'Download');
  assert.equal(drawerGuide.gesture, 'point-right');
  assert.match(drawerGuide.summary, /QR code/i);

  const g1 = getNextMascotGesture(0);
  const g2 = getNextMascotGesture(g1.index);
  assert.notEqual(g1.gesture, g2.gesture);
});

test('resolveSectionDockPosition places mascot in calm corners before custom drag', () => {
  const heroPos = resolveSectionDockPosition('hero', 1440, 900, 88);
  const showcasePos = resolveSectionDockPosition('showcase', 1440, 900, 88);
  assert.ok(heroPos.x < 100);
  assert.ok(showcasePos.x > 1200);
});

test('getNextMascotLine cycles reliably through Mavo counter greetings', () => {
  const first = getNextMascotLine(0);
  assert.equal(first.index, 1);
  assert.equal(first.line.id, MAVO_MASCOT_LINES[1].id);

  const wrapped = getNextMascotLine(MAVO_MASCOT_LINES.length - 1);
  assert.equal(wrapped.index, 0);
  assert.equal(wrapped.line.id, MAVO_MASCOT_LINES[0].id);
});

test('resolveMascotPalette enforces Mavo Light Paper and Dark Obsidian glassmorphism tokens', () => {
  const light = resolveMascotPalette('light');
  const dark = resolveMascotPalette('dark');

  assert.equal(light.shell, '#121212');
  assert.equal(light.face, '#F9F9F6');
  assert.equal(light.lime, '#A8F542');
  assert.match(light.bubbleBg, /^rgba\(255, 255, 255/);

  assert.equal(dark.shell, '#14171C');
  assert.equal(dark.face, '#F9F9F6');
  assert.equal(dark.eye, '#121212');
  assert.equal(dark.lime, '#A8F542');
  assert.match(dark.bubbleBg, /^rgba\(18, 22, 26/);

  assert.equal(light.ticketStroke, '#121212');
  assert.equal(dark.ticketStroke, '#121212');
});

test('MAVO_MASCOT_INTRO_SEQUENCE uses Namaste time-of-day greeting and one-shot 3-4s beats', () => {
  assert.equal(MAVO_MASCOT_INTRO_SEQUENCE.length, 3);
  assert.match(getTimeOfDayGreeting(8).text, /Namaste.*Good morning/i);
  assert.match(getTimeOfDayGreeting(14).text, /Namaste.*Good afternoon/i);
  assert.match(getTimeOfDayGreeting(19).text, /Namaste.*Good evening/i);
  assert.match(getTimeOfDayGreeting(23).text, /Namaste.*Good night/i);
  const seq = buildMascotIntroSequence(9);
  assert.match(seq[0].text, /Namaste/i);
  assert.match(seq[1].text, /phone preview/i);
  assert.match(seq[2].text, /still there/i);
  assert.ok(seq.every((b) => b.displayMs >= 3000 && b.displayMs <= 4500));
  assert.ok(MAVO_MASCOT_DROP_REACTIONS.length >= 4);
  assert.ok(MAVO_MASCOT_OUCH_REACTIONS.length >= 3);
});

test('resolveHoldMood escalates happy -> worried -> angry based on continuous hold duration', () => {
  assert.equal(resolveHoldMood(500).mood, 'happy');
  assert.equal(resolveHoldMood(2800).mood, 'worried');
  assert.equal(resolveHoldMood(4600).mood, 'angry');
});

test('stepMascotLimbPhysics responds proportionally to drag velocity and damps smoothly to rest', () => {
  let state = createInitialLimbPhysics();
  for (let i = 0; i < 8; i += 1) {
    state = stepMascotLimbPhysics(state, 900, -250, 0.016, true);
  }
  assert.ok(state.bodyTilt.angle > 2, 'torso should tilt with rightward drag');
  assert.ok(state.leftLeg.angle > 4, 'left leg should swing due to horizontal inertia');
  assert.ok(state.rightArm.angle !== 0, 'right arm should react physically');

  const peaked = Math.abs(state.leftLeg.angle);
  for (let i = 0; i < 80; i += 1) {
    state = stepMascotLimbPhysics(state, 0, 0, 0.016, false);
  }
  assert.ok(Math.abs(state.leftLeg.angle) < peaked * 0.25, 'limbs must damp back to neutral when released');
});

test('pickRandomMascotTapReaction randomizes lines, moods including sad/happy, gestures, and timings without repeating', () => {
  assert.ok(MAVO_MASCOT_LINES.some((l) => l.mood === 'sad'), 'should include sad mood lines');
  assert.ok(MAVO_MASCOT_LINES.some((l) => l.mood === 'happy'), 'should include happy mood lines');
  assert.ok(MAVO_MASCOT_LINES.length >= 12, 'should have a rich varied pool of lines');

  // Even when rng returns the exact same index twice, excludeIndex prevents immediate repeats
  const idx = pickRandomItemIndex(MAVO_MASCOT_LINES.length, 2, () => 2 / MAVO_MASCOT_LINES.length);
  assert.notEqual(idx, 2);

  let seed = 0.13;
  const fakeRng = () => {
    seed = (seed * 9301 + 49297) % 233280;
    return seed / 233280;
  };
  const first = pickRandomMascotTapReaction({}, fakeRng);
  const second = pickRandomMascotTapReaction(
    { lineIndex: first.lineIndex, gestureIndex: first.gestureIndex, mood: first.mood },
    fakeRng
  );
  assert.notEqual(second.lineIndex, first.lineIndex);
  assert.notEqual(second.gestureIndex, first.gestureIndex);
  assert.notEqual(second.mood, first.mood);

  const timing = pickRandomCardTiming(() => 0.5);
  assert.ok(timing.typingMs >= 360 && timing.typingMs <= 1040);
  assert.ok(timing.displayMs >= 3200 && timing.displayMs <= 5600);
});

test('phone view uses compact sizing, curated left-spaced dock spots, and guaranteed in-bounds reply card', () => {
  assert.equal(getMascotResponsiveSize(116, 390), 72);
  assert.equal(getMascotResponsiveSize(116, 820), 96);
  assert.equal(getMascotResponsiveSize(116, 1440), 116);

  const spots = getPhoneDockSpots(390, 844, 72);
  assert.ok(spots.length >= 3);
  assert.ok(spots[0].x <= 20, 'primary phone dock spot should be left-spaced');
  assert.ok(spots.every((s) => s.x >= 12 && s.x + 72 <= 378 && s.y >= 76 && s.y + 72 <= 832));

  assert.equal(isAtPhoneDockSpot({ x: spots[0].x + 2, y: spots[0].y - 3 }, spots), true);
  assert.equal(isAtPhoneDockSpot({ x: 180, y: 420 }, spots), false);

  // When phone preview blocks the bottom-left spot, Sugo picks another designated dock spot cleanly
  const heroPhone = { left: 94, top: 410, right: 296, bottom: 830 };
  const picked = resolveNearestPhoneDockSpot({
    current: { x: 180, y: 480 },
    viewportWidth: 390,
    viewportHeight: 844,
    size: 72,
    obstacles: [heroPhone],
  });
  assert.equal(isAtPhoneDockSpot(picked, spots), true);
  assert.ok(picked.x <= 20, 'should stay in left-spaced gutter beside centered phone preview');

  // Phone reply card stays strictly inside 390x844 across every designated spot
  for (const spot of spots) {
    const layout = resolvePhoneCardLayout({
      x: spot.x,
      y: spot.y,
      size: 72,
      viewportWidth: 390,
      viewportHeight: 844,
      noteHeight: 118,
      textLength: 72,
      obstacles: [heroPhone],
    });
    assert.ok(layout.rect.left >= 12, `left edge clipped at spot ${spot.x},${spot.y}`);
    assert.ok(layout.rect.right <= 378, `right edge clipped at spot ${spot.x},${spot.y}`);
    assert.ok(layout.rect.top >= 74, `top edge clipped at spot ${spot.x},${spot.y}`);
    assert.ok(layout.rect.bottom <= 832, `bottom edge clipped at spot ${spot.x},${spot.y}`);
  }
});

test('tablet smart bubble accounts for wrapped height so footer never clips below viewport', () => {
  const layout = resolveSmartBubbleLayout({
    x: 18,
    y: 1066,
    size: 96,
    viewportWidth: 820,
    viewportHeight: 1180,
    noteWidth: 264,
    noteHeight: 122,
    textLength: 72,
    obstacles: [{ left: 450, top: 240, right: 740, bottom: 840 }],
  });
  assert.ok(layout.rect.bottom <= 1170, `expected bottom <= 1170, got ${layout.rect.bottom}`);
  assert.ok(layout.rect.top >= 84);
});

test('tablet clear dock moves Sugo out of overlapping feedback card and away from header', () => {
  const obstacles = [
    { left: 160, top: 14, right: 680, bottom: 68 }, // site-header + nav-download-pill
    { left: 32, top: 200, right: 788, bottom: 780 }, // faq-list
    { left: 32, top: 980, right: 788, bottom: 1180 }, // feedback-card
  ];
  const cleared = resolveClearMascotPosition({
    preferred: { x: 18, y: 1066 },
    current: { x: 18, y: 1066 },
    viewportWidth: 820,
    viewportHeight: 1180,
    size: 96,
    obstacles,
    includeNote: true,
    noteWidth: 264,
    noteHeight: 122,
  });
  const mascotBox = {
    left: cleared.x,
    top: cleared.y,
    right: cleared.x + 96,
    bottom: cleared.y + 96,
  };
  for (const obs of obstacles) {
    assert.equal(computeRectOverlapArea(mascotBox, obs), 0, 'cleared mascot box should not overlap any obstacle');
  }
  assert.ok(cleared.y >= 86, 'cleared mascot y should sit below floating navbar');
});

test('resolveMascotSectionGuide covers how-it-works and faq sections', () => {
  const howGuide = resolveMascotSectionGuide('how-it-works');
  assert.equal(howGuide.section, 'how-it-works');
  assert.equal(howGuide.kicker, 'How It Works');
  assert.ok(howGuide.summary.toLowerCase().includes('step'));

  const faqGuide = resolveMascotSectionGuide('faq');
  assert.equal(faqGuide.section, 'faq');
  assert.equal(faqGuide.kicker, 'FAQs');
  assert.ok(faqGuide.summary.toLowerCase().includes('question'));

  const feedbackGuide = resolveMascotSectionGuide('feedback');
  assert.equal(feedbackGuide.section, 'feedback');
  assert.equal(feedbackGuide.kicker, 'Feedback');
  assert.match(feedbackGuide.summary, /bug|idea/i);

  const faqDock = resolveSectionDockPosition('faq', 1440, 900, 116);
  assert.equal(faqDock.x, 24);
  assert.equal(faqDock.y, 900 - 116 - 24);
});

test('resolveSectionDockPosition matches exact per-section clear corner positions', () => {
  const vw = 1440;
  const vh = 900;
  const size = 116;
  const rightX = vw - size - 24;
  const bottomY = vh - size - 24;

  // Hero, FAQs & Feedback: left bottom (cleanly clear of right FAQ cards & centered Feedback Submit button)
  for (const s of ['hero', 'faq', 'feedback'] as const) {
    assert.deepEqual(resolveSectionDockPosition(s, vw, vh, size), { x: 24, y: bottomY }, `${s} should be left-bottom`);
  }
  // Gallery, How It Works, Brand, About & Hoarding: right top
  for (const s of ['showcase', 'how-it-works', 'brand-cards', 'about', 'hoarding'] as const) {
    assert.deepEqual(resolveSectionDockPosition(s, vw, vh, size), { x: rightX, y: 90 }, `${s} should be right-top`);
  }
  // Number (System Ledger): left top
  assert.deepEqual(resolveSectionDockPosition('craft', vw, vh, size), { x: 24, y: 90 }, 'craft should be left-top');
});

test('stepScrollSpeedState triggers angry dizzy reaction only on fast top-to-bottom scroll', () => {
  let st = createScrollSpeedState();

  // Visiting top records timestamp
  const atTop = stepScrollSpeedState(st, { scrollY: 0, maxScroll: 5000, viewportHeight: 900, nowMs: 1000 });
  st = atTop.nextState;
  assert.equal(atTop.event, null);
  assert.equal(st.topVisitedAt, 1000);

  // Slow scroll (> 6.5s) does NOT trigger anger
  const slow = stepScrollSpeedState(st, { scrollY: 4950, maxScroll: 5000, viewportHeight: 900, nowMs: 9500 });
  assert.equal(slow.event, null);

  // Fast sprint from top to bottom in 2.4s DOES trigger angry dizzy reaction
  const restart = stepScrollSpeedState(slow.nextState, { scrollY: 10, maxScroll: 5000, viewportHeight: 900, nowMs: 10000 });
  const sprint = stepScrollSpeedState(restart.nextState, { scrollY: 4980, maxScroll: 5000, viewportHeight: 900, nowMs: 12400 });
  assert.ok(sprint.event?.triggered);
  assert.equal(sprint.event?.mood, 'angry');
  assert.equal(sprint.event?.emote, 'angry');
  assert.equal(sprint.event?.elapsedSeconds, 2.4);
  assert.match(sprint.event?.text ?? '', /2\.4s/);

  // Bouncing at the bottom immediately does NOT re-trigger
  const bounce = stepScrollSpeedState(sprint.nextState, { scrollY: 4920, maxScroll: 5000, viewportHeight: 900, nowMs: 13000 });
  assert.equal(bounce.event, null);
});

test('all mascot lines, reactions, and section guides omit em dashes', () => {
  for (const item of [...MAVO_MASCOT_LINES, ...MAVO_MASCOT_DROP_REACTIONS, ...MAVO_MASCOT_OUCH_REACTIONS]) {
    assert.ok(!item.text.includes('—'), `Unexpected em dash in mascot line: ${item.text}`);
  }
  const sections = ['hero', 'showcase', 'how-it-works', 'craft', 'brand-cards', 'about', 'faq', 'feedback', 'hoarding'] as const;
  for (const sec of sections) {
    const guide = resolveMascotSectionGuide(sec, { galleryStageIndex: 3, ledgerTabLabel: 'GST' });
    assert.ok(!guide.summary.includes('—'), `Unexpected em dash in ${sec} summary: ${guide.summary}`);
    assert.ok(!guide.extraTip.includes('—'), `Unexpected em dash in ${sec} extraTip: ${guide.extraTip}`);
  }
});

