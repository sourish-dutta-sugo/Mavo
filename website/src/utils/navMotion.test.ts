import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeNavDownloadTransfer,
  NAV_DOWNLOAD_START_BOTTOM,
  NAV_DOWNLOAD_END_BOTTOM,
} from './navMotion';

test('stays hidden and non-interactive while hero Download button is comfortably in view', () => {
  const state = computeNavDownloadTransfer({ heroBottom: 520 });
  assert.equal(state.progress, 0);
  assert.equal(state.eased, 0);
  assert.equal(state.opacity, 0);
  assert.equal(state.interactive, false);
  assert.equal(state.heroOpacity, 1);
  assert.equal(state.offsetX, 0);
  assert.ok(state.offsetY > 0);
});

test('transitions smoothly mid-scroll with progressive motion and opacity', () => {
  const midBottom = (NAV_DOWNLOAD_START_BOTTOM + NAV_DOWNLOAD_END_BOTTOM) / 2;
  const early = computeNavDownloadTransfer({ heroBottom: midBottom + 55 });
  const mid = computeNavDownloadTransfer({ heroBottom: midBottom });
  const late = computeNavDownloadTransfer({ heroBottom: midBottom - 55 });

  assert.ok(early.progress < mid.progress && mid.progress < late.progress);
  assert.ok(early.opacity < mid.opacity && mid.opacity < late.opacity);
  assert.ok(early.offsetY > mid.offsetY && mid.offsetY > late.offsetY);
  assert.equal(early.offsetX, 0);
  assert.equal(mid.offsetX, 0);
  assert.equal(late.offsetX, 0);
  assert.ok(early.scale < mid.scale && mid.scale < late.scale);
});

test('docks cleanly at exact resting coordinates once scrolled past the hero button', () => {
  const docked = computeNavDownloadTransfer({
    heroBottom: -120,
    heroCenterX: 300,
    targetCenterX: 1020,
    heroCenterY: -140,
    targetCenterY: 41,
  });

  assert.equal(docked.progress, 1);
  assert.equal(docked.eased, 1);
  assert.equal(docked.opacity, 1);
  assert.equal(docked.offsetX, 0);
  assert.equal(docked.offsetY, 0);
  assert.equal(docked.scale, 1);
  assert.equal(docked.interactive, true);
});

test('never crosses horizontally over the navbar on ultra-wide viewports', () => {
  const wide = computeNavDownloadTransfer({
    heroBottom: NAV_DOWNLOAD_START_BOTTOM,
    heroCenterX: 120,
    targetCenterX: 1600,
  });
  assert.equal(wide.offsetX, 0);
  assert.equal(wide.offsetY, 28);
});

test('respects reduced motion by omitting travel offsets and intermediate fades', () => {
  const before = computeNavDownloadTransfer({ heroBottom: 200, reducedMotion: true });
  assert.equal(before.opacity, 0);
  assert.equal(before.offsetX, 0);
  assert.equal(before.offsetY, 0);
  assert.equal(before.scale, 1);
  assert.equal(before.interactive, false);

  const after = computeNavDownloadTransfer({ heroBottom: 10, reducedMotion: true });
  assert.equal(after.opacity, 1);
  assert.equal(after.offsetX, 0);
  assert.equal(after.offsetY, 0);
  assert.equal(after.scale, 1);
  assert.equal(after.interactive, true);
});
