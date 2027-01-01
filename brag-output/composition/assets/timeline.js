(() => {
  const root = document.querySelector('[data-composition-id]');
  const id = root.dataset.compositionId;
  const tl = gsap.timeline({ paused: true });

  const pop = (selector, at, from = {}) => tl.fromTo(selector,
    { opacity: 0, y: 76, scale: 0.78, ...from },
    { opacity: 1, y: 0, scale: 1, duration: 0.34, ease: 'back.out(1.65)' }, at);
  const exit = (selector, at, to = {}) => tl.to(selector,
    { opacity: 0, scale: 1.18, duration: 0.16, ease: 'power3.in', ...to }, at);
  const slam = (selector, at, scale = 0.68) => tl.fromTo(selector,
    { opacity: 0, y: 100, scale, rotation: -2 },
    { opacity: 1, y: 0, scale: 1, rotation: 0, duration: 0.34, ease: 'back.out(1.7)' }, at);

  // 0–3s: hook. Text holds after each fast slam.
  slam('.hook-a', 0.12, 0.72);
  slam('.hook-b', 1.53, 0.72);
  tl.to('.hook-a', { scale: 1.025, duration: 0.7, ease: 'sine.inOut', yoyo: true, repeat: 1 }, 0.6);

  // 3–8s: readable filler-word cuts and the lime slash.
  const fillerTimes = [3.12, 4.18, 5.24, 6.30];
  ['.filler-1', '.filler-2', '.filler-3', '.filler-4'].forEach((selector, i) => {
    slam(selector, fillerTimes[i], 0.55);
    tl.to(`.strike-${i + 1}`, { scaleX: 1, duration: 0.11, ease: 'power3.in' }, fillerTimes[i] + 0.66);
    exit(selector, fillerTimes[i] + 0.82);
  });
  tl.fromTo('.slash-a', { scaleX: 0, x: -180 }, { scaleX: 1, x: 1800, duration: 0.42, ease: 'power4.in' }, 7.72);

  // 8–22s: full phone captures from the working App Preview, plus tapped UI moments.
  pop('.home-word', 8.18, { y: 70, scale: 0.8 });
  tl.fromTo('.home-screen', { opacity: 0, scale: 0.88, y: 76, rotation: -2.4 },
    { opacity: 1, scale: 1.015, y: 0, rotation: 0, duration: 0.62, ease: 'back.out(1.35)' }, 8.08);
  tl.to('.home-screen', { scale: 1.045, y: -16, rotation: 0.5, duration: 3.45, ease: 'none' }, 8.72);
  pop('.home-callout', 8.64, { y: 55, scale: 0.86 });
  tl.fromTo('.tap-home', { opacity: 0.95, scale: 0.1 }, { opacity: 0, scale: 2.2, duration: 0.7, ease: 'power2.out' }, 10.36);
  tl.fromTo('.tap-dot-home', { opacity: 0, scale: 0.2 }, { opacity: 1, scale: 1, duration: 0.12, ease: 'power2.out' }, 10.29);
  tl.to('.tap-dot-home', { opacity: 0, duration: 0.12 }, 10.57);
  exit('.home-callout', 12.22, { y: -34 });

  // Create → form → review, with hard, tactile handoffs.
  const flow = [
    ['.flow-create', 12.67],
    ['.flow-form', 14.15],
    ['.flow-review', 15.63],
  ];
  flow.forEach(([selector, at]) => {
    tl.fromTo(selector, { opacity: 0, scale: 0.93, y: 38 },
      { opacity: 1, scale: 1, y: 0, duration: 0.24, ease: 'back.out(1.35)' }, at);
  });
  tl.to('.flow-create', { opacity: 0, scale: 1.025, duration: 0.1 }, 14.11);
  tl.to('.flow-form', { opacity: 0, scale: 1.025, duration: 0.1 }, 15.59);
  pop('.flow-callout', 12.78, { y: 48, scale: 0.86 });
  tl.fromTo('.tap-flow', { opacity: 0.95, scale: 0.1 }, { opacity: 0, scale: 2.05, duration: 0.65, ease: 'power2.out' }, 16.02);
  exit('.flow-callout', 17.12, { y: -28 });

  pop('.party-word', 17.49, { y: 64, scale: 0.82 });
  tl.fromTo('.party-screen', { opacity: 0, scale: 0.9, y: 56, rotation: 2.2 },
    { opacity: 1, scale: 1.015, y: 0, rotation: 0, duration: 0.52, ease: 'back.out(1.3)' }, 17.38);
  tl.to('.party-screen', { scale: 1.04, y: -12, rotation: -0.3, duration: 3.5, ease: 'none' }, 18.0);
  pop('.party-callout', 17.92, { y: 50, scale: 0.87 });
  tl.fromTo('.tap-party', { opacity: 0.95, scale: 0.1 }, { opacity: 0, scale: 2.0, duration: 0.7, ease: 'power2.out' }, 19.74);
  tl.to('.party-callout', { opacity: 0, y: -26, duration: 0.18, ease: 'power3.in' }, 21.76);

  // 22–28s: three readable escalation beats, no unreadable flash text.
  const featureTimes = [22.12, 24.05, 26.00];
  ['.feature-products', '.feature-bill', '.feature-offline'].forEach((selector, i) => {
    tl.fromTo(selector, { opacity: 0, scale: 0.9, y: 52, rotation: i % 2 ? 1.8 : -1.8 },
      { opacity: 1, scale: 1, y: 0, rotation: 0, duration: 0.32, ease: 'back.out(1.4)' }, featureTimes[i]);
    if (i < 2) tl.to(selector, { opacity: 0, scale: 1.04, duration: 0.12, ease: 'power2.in' }, featureTimes[i] + 1.76);
  });
  ['.label-products', '.label-bill', '.label-offline'].forEach((selector, i) => pop(selector, featureTimes[i] + 0.12, { y: 38, scale: 0.88 }));
  tl.fromTo('.tap-feature', { opacity: 0.95, scale: 0.1 }, { opacity: 0, scale: 1.9, duration: 0.55, ease: 'power2.out' }, 24.72);
  tl.fromTo('.slash-b', { scaleX: 0, x: -180 }, { scaleX: 1, x: 1900, duration: 0.4, ease: 'power4.in' }, 27.72);

  // 28–32s: logo pushes in and settles; CTA lands last.
  tl.fromTo('.logo-halo', { opacity: 0, scale: 0.45 }, { opacity: 0.55, scale: 1, duration: 0.55, ease: 'power2.out' }, 28.0);
  tl.fromTo('.lockup-art', { opacity: 0, y: 110, scale: 0.68, rotation: -7 },
    { opacity: 1, y: 0, scale: 1, rotation: 0, duration: 0.62, ease: 'back.out(1.55)' }, 28.05);
  tl.to('.lockup-art', { scale: 1.035, duration: 1.25, ease: 'sine.out' }, 28.8);
  tl.fromTo('.tagline-text', { opacity: 0, y: 45 }, { opacity: 1, y: 0, duration: 0.34, ease: 'power3.out' }, 29.45);
  tl.fromTo('.cta-inner', { opacity: 0, y: 60, scale: 0.75 },
    { opacity: 1, y: 0, scale: 1, duration: 0.42, ease: 'back.out(1.7)' }, 30.38);

  window.__timelines = window.__timelines || {};
  window.__timelines[id] = tl;
})();
