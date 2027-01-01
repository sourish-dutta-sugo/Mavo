import test from 'node:test';
import assert from 'node:assert/strict';
import { computePillMetrics } from './SlidingTabs';

test('computePillMetrics computes relative pill offset and dimensions rounded to 0.1px', () => {
  const metrics = computePillMetrics(
    { left: 100.25, top: 200.12 },
    { left: 154.68, top: 204.45, width: 72.34, height: 32.04 }
  );
  assert.deepEqual(metrics, {
    left: 54.4,
    top: 4.3,
    width: 72.3,
    height: 32,
  });
});

test('computePillMetrics handles aligned first tab at origin offset', () => {
  const metrics = computePillMetrics(
    { left: 40, top: 80 },
    { left: 44, top: 84, width: 64, height: 30 }
  );
  assert.deepEqual(metrics, {
    left: 4,
    top: 4,
    width: 64,
    height: 30,
  });
});
