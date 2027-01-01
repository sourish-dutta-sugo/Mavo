import test from 'node:test';
import assert from 'node:assert/strict';
import {
  ABOUT_DOCUMENTS,
  ANDROID_RELEASE,
  APP_EMBED_PATH,
  APP_ROUTES,
  BRAND_POSTER_CARDS,
  HOW_IT_WORKS_STEPS,
  MAVO_CHANGELOG,
  MAVO_FAQS,
  SYSTEM_VOUCHER_TABS,
  buildAppEmbedUrl,
  buildQrMatrix,
  clampSplitPercentage,
  computeCardPointerMetrics,
  computeLedgerTotal,
  formatINR,
  getReleasedChangelog,
  getShowcaseStages,
  isKnownScreenId,
  resolveShowcaseStage,
  validateContactInput,
} from './mavoConfig';

test('clampSplitPercentage bounds values between 0 and 100', () => {
  assert.equal(clampSplitPercentage(-15), 0);
  assert.equal(clampSplitPercentage(42.5), 42.5);
  assert.equal(clampSplitPercentage(150), 100);
  assert.equal(clampSplitPercentage(Number.NaN), 50);
});

test('computeCardPointerMetrics maps cursor/finger coordinates to bounded elevation & shadow', () => {
  const rect = { left: 100, top: 200, width: 200, height: 400 };
  const center = computeCardPointerMetrics(200, 400, rect);
  assert.equal(center.mxPct, '50.00%');
  assert.equal(center.myPct, '50.00%');
  assert.equal(center.shadowX, 0);
  assert.equal(center.shadowY, 0);
  assert.equal(center.tiltX, 0);
  assert.equal(center.tiltY, 0);

  const bottomRight = computeCardPointerMetrics(300, 600, rect);
  assert.equal(bottomRight.mxPct, '100.00%');
  assert.equal(bottomRight.myPct, '100.00%');
  assert.equal(bottomRight.shadowX, 8);
  assert.equal(bottomRight.shadowY, 8);

  const clampedOutside = computeCardPointerMetrics(-50, 0, rect);
  assert.equal(clampedOutside.mxPct, '0.00%');
  assert.equal(clampedOutside.myPct, '0.00%');
  assert.equal(clampedOutside.shadowX, -8);
  assert.equal(clampedOutside.shadowY, -8);
});

test('resolveShowcaseStage advances along the pinned scroll dwell cadence', () => {
  assert.equal(resolveShowcaseStage(0), 0);
  assert.equal(resolveShowcaseStage(0.2), 0);
  assert.equal(resolveShowcaseStage(0.32), 1);
  assert.equal(resolveShowcaseStage(0.62), 2);
  assert.equal(resolveShowcaseStage(0.92), 3);
  assert.equal(resolveShowcaseStage(1.2), 3);
});

test('getShowcaseStages syncs four distinct live screens to active theme and device', () => {
  const lightPhone = getShowcaseStages('light', 'phone');
  assert.equal(lightPhone.length, 4);
  assert.ok(lightPhone.every((s) => s.theme === 'light'));
  assert.ok(lightPhone.every((s) => s.device === 'phone'));
  assert.deepEqual(
    lightPhone.map((s) => s.screen),
    ['dashboard', 'vouchers', 'parties', 'reports']
  );

  const darkTablet = getShowcaseStages('dark', 'tablet');
  assert.equal(darkTablet.length, 4);
  assert.ok(darkTablet.every((s) => s.theme === 'dark'));
  assert.ok(darkTablet.every((s) => s.device === 'tablet'));
  assert.deepEqual(
    darkTablet.map((s) => s.screen),
    ['dashboard', 'vouchers', 'parties', 'reports']
  );
});

test('buildAppEmbedUrl targets the live embed page with device, theme, and screen hash', () => {
  const heroUrl = buildAppEmbedUrl('light', 'phone', 'dashboard', true);
  assert.equal(heroUrl, `${APP_EMBED_PATH}?device=phone&theme=light&interactive=1`);

  const compUrl = buildAppEmbedUrl('dark', 'tablet', 'vouchers', false);
  assert.equal(compUrl, `${APP_EMBED_PATH}?device=tablet&theme=dark&interactive=0#vouchers`);

  assert.equal(isKnownScreenId('parties'), true);
  assert.equal(isKnownScreenId('unknown'), false);
  assert.ok(APP_ROUTES.reports.title.toLowerCase().includes('reports'));
});

test('BRAND_POSTER_CARDS defines four cards from the Mavo brand book', () => {
  assert.equal(BRAND_POSTER_CARDS.length, 4);
});

test('formatINR applies Indian grouping and true minus sign', () => {
  assert.equal(formatINR(140000), '₹1,40,000.00');
  assert.equal(formatINR(47200, true), '+₹47,200.00');
  assert.equal(formatINR(-22408.2), '−₹22,408.20');
  assert.equal(formatINR(-10030), '−₹10,030.00');
  assert.equal(formatINR(0, true), '₹0.00');
});

test('SYSTEM_VOUCHER_TABS provides four interactive voucher ledgers with exact computed totals', () => {
  assert.deepEqual(
    SYSTEM_VOUCHER_TABS.map((tab) => tab.id),
    ['sale', 'purchase', 'expense', 'gst']
  );

  const sale = SYSTEM_VOUCHER_TABS.find((tab) => tab.id === 'sale');
  const purchase = SYSTEM_VOUCHER_TABS.find((tab) => tab.id === 'purchase');
  const expense = SYSTEM_VOUCHER_TABS.find((tab) => tab.id === 'expense');
  const gst = SYSTEM_VOUCHER_TABS.find((tab) => tab.id === 'gst');

  assert.ok(sale && purchase && expense && gst);
  assert.equal(computeLedgerTotal(sale.entries), 148400);
  assert.equal(computeLedgerTotal(purchase.entries), 196200);
  assert.equal(computeLedgerTotal(expense.entries), -34864);
  assert.equal(computeLedgerTotal(gst.entries), 31180);
});

test('ANDROID_RELEASE, MAVO_CHANGELOG, and buildQrMatrix provide valid release & QR output', () => {
  assert.equal(ANDROID_RELEASE.version, 'v0.0.01');
  assert.equal(ANDROID_RELEASE.displayName, 'Mavo · v0.0.01');
  assert.equal(ANDROID_RELEASE.githubUrl, 'https://github.com');
  assert.equal(ANDROID_RELEASE.downloadPath, '/downloads/mavo-v0.0.01.apk');
  assert.equal(MAVO_CHANGELOG.length >= 2, true);
  assert.equal(MAVO_CHANGELOG[0].version, ANDROID_RELEASE.version);
  assert.ok(MAVO_CHANGELOG[0].highlights.length >= 6);
  assert.ok(MAVO_CHANGELOG[1].highlights.length >= 3);

  const qr = buildQrMatrix(ANDROID_RELEASE.githubUrl);
  assert.ok(qr.size >= 21);
  assert.equal(qr.cells.length, qr.size * qr.size);
  assert.ok(qr.cells.some(Boolean));
  assert.ok(qr.cells.some((c) => !c));
});

test("ABOUT_DOCUMENTS exposes Owner's Declaration, Terms & Conditions, and Privacy Policy clauses", () => {
  assert.deepEqual(
    ABOUT_DOCUMENTS.map((doc) => doc.id),
    ['owner', 'terms', 'privacy']
  );
  assert.ok(ABOUT_DOCUMENTS.every((doc) => doc.clauses.length >= 3));
});

test('getReleasedChangelog excludes upcoming plans for the Change Log modal', () => {
  const released = getReleasedChangelog();
  assert.ok(released.length >= 1);
  assert.ok(
    released.every(
      (entry) =>
        entry.version.toLowerCase() !== 'upcoming' &&
        entry.tag.toLowerCase() !== 'coming soon'
    )
  );
});

test('validateContactInput accepts valid emails and Indian mobile numbers', () => {
  const emailRes = validateContactInput('  Seller@Mavo.in ');
  assert.equal(emailRes.valid, true);
  assert.equal(emailRes.kind, 'email');
  assert.equal(emailRes.normalized, 'seller@mavo.in');

  const phoneRes = validateContactInput('+91 98765 43210');
  assert.equal(phoneRes.valid, true);
  assert.equal(phoneRes.kind, 'phone');
  assert.equal(phoneRes.normalized, '+91 98765 43210');

  const emptyRes = validateContactInput('   ');
  assert.equal(emptyRes.valid, false);
  assert.ok(emptyRes.error);

  const badRes = validateContactInput('12345');
  assert.equal(badRes.valid, false);
  assert.ok(badRes.error);
});

test('HOW_IT_WORKS_STEPS provides four clean counter onboarding steps with 10+ voucher types copy', () => {
  assert.equal(HOW_IT_WORKS_STEPS.length, 4);
  const ids = new Set(HOW_IT_WORKS_STEPS.map((s) => s.id));
  assert.equal(ids.size, 4);
  assert.ok(
    HOW_IT_WORKS_STEPS.every(
      (s) => s.title.trim().length > 0 && s.description.trim().length > 0
    )
  );
  assert.equal(
    HOW_IT_WORKS_STEPS[0].description,
    'Download the Android APK. Pick your shop and open your books right away.'
  );
  assert.ok(HOW_IT_WORKS_STEPS[1].description.includes('10+ voucher types'));
  assert.ok(HOW_IT_WORKS_STEPS.every((s) => !s.description.includes('19 voucher')));
});

test('MAVO_FAQS provides grounded Q&A entries with unique ids', () => {
  assert.ok(MAVO_FAQS.length >= 6);
  const ids = new Set(MAVO_FAQS.map((item) => item.id));
  assert.equal(ids.size, MAVO_FAQS.length);
  assert.ok(
    MAVO_FAQS.every(
      (item) => item.question.trim().endsWith('?') && item.answer.trim().length >= 30
    )
  );
  assert.ok(MAVO_FAQS.some((item) => item.id === 'offline-first'));
  assert.ok(MAVO_FAQS.some((item) => item.id === 'data-privacy'));
  assert.ok(MAVO_FAQS.every((item) => !item.answer.includes('19 voucher')));
});
