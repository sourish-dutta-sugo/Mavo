import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeKnurlOffsetPx,
  computeScrollTargetFromPointer,
  computeScrollWheelMetrics,
} from './scrollMetrics';

test('computeScrollWheelMetrics maps top, midpoint, and bottom scroll positions proportionally', () => {
  const top = computeScrollWheelMetrics({
    scrollY: 0,
    scrollHeight: 5000,
    viewportHeight: 1000,
    trackHeight: 800,
    minThumbHeight: 44,
  });
  assert.equal(top.canScroll, true);
  assert.equal(top.maxScroll, 4000);
  assert.equal(top.thumbHeight, 160);
  assert.equal(top.thumbTop, 0);
  assert.equal(top.progress, 0);

  const mid = computeScrollWheelMetrics({
    scrollY: 2000,
    scrollHeight: 5000,
    viewportHeight: 1000,
    trackHeight: 800,
    minThumbHeight: 44,
  });
  assert.equal(mid.progress, 0.5);
  assert.equal(mid.thumbTop, 320);

  const bottom = computeScrollWheelMetrics({
    scrollY: 9999,
    scrollHeight: 5000,
    viewportHeight: 1000,
    trackHeight: 800,
    minThumbHeight: 44,
  });
  assert.equal(bottom.progress, 1);
  assert.equal(bottom.thumbTop, 640);
});

test('computeScrollWheelMetrics clamps thumb height to minThumbHeight on long pages', () => {
  const metrics = computeScrollWheelMetrics({
    scrollY: 0,
    scrollHeight: 40000,
    viewportHeight: 800,
    trackHeight: 700,
    minThumbHeight: 48,
  });
  assert.equal(metrics.thumbHeight, 48);
  assert.equal(metrics.usableTrack, 652);
});

test('computeScrollTargetFromPointer accurately scrubs and clamps scroll positions', () => {
  const midTarget = computeScrollTargetFromPointer({
    pointerY: 450,
    trackTop: 50,
    trackHeight: 800,
    thumbHeight: 160,
    grabOffsetY: 80,
    maxScroll: 4000,
  });
  assert.equal(midTarget, 2000);

  const topClamped = computeScrollTargetFromPointer({
    pointerY: -100,
    trackTop: 50,
    trackHeight: 800,
    thumbHeight: 160,
    grabOffsetY: 80,
    maxScroll: 4000,
  });
  assert.equal(topClamped, 0);

  const bottomClamped = computeScrollTargetFromPointer({
    pointerY: 1200,
    trackTop: 50,
    trackHeight: 800,
    thumbHeight: 160,
    grabOffsetY: 80,
    maxScroll: 4000,
  });
  assert.equal(bottomClamped, 4000);
});

test('computeKnurlOffsetPx stays bounded inside one wheel ridge pitch', () => {
  for (const y of [0, 13, 120, 999.4, -20]) {
    const offset = computeKnurlOffsetPx(y, 6);
    assert.ok(offset >= 0 && offset < 6);
  }
});
