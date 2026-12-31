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
  computeCardPointerMetrics,
  computeLedgerTotal,
  formatINR,
  getWebsiteChangelog,
  parseLatestAndroidRelease,
  getShowcaseStages,
  isKnownScreenId,
  resolveShowcaseStage,
  validateContactInput,
} from './config';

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
  assert.equal(ANDROID_RELEASE.githubUrl, 'https://github.com/sourish-dutta-sugo/Mavo');
  assert.equal(
    ANDROID_RELEASE.latestReleaseApiUrl,
    'https://api.github.com/repos/sourish-dutta-sugo/Mavo/releases/latest'
  );
  assert.equal(
    ANDROID_RELEASE.latestDownloadUrl,
    'https://github.com/sourish-dutta-sugo/Mavo/releases/latest/download/Mavo.apk'
  );
  assert.equal(ANDROID_RELEASE.channel, 'Released');
  assert.equal(MAVO_CHANGELOG.length, 3);
  assert.equal(MAVO_CHANGELOG[0].version, 'Unreleased');
  assert.equal(MAVO_CHANGELOG[1].version, ANDROID_RELEASE.version);
  assert.ok(MAVO_CHANGELOG[1].highlights.length >= 6);
  assert.ok(MAVO_CHANGELOG[2].highlights.length >= 3);

  const qr = buildQrMatrix(ANDROID_RELEASE.latestDownloadUrl);
  assert.ok(qr.size >= 21);
  assert.equal(qr.cells.length, qr.size * qr.size);
  assert.ok(qr.cells.some(Boolean));
  assert.ok(qr.cells.some((c) => !c));
});

test('parseLatestAndroidRelease selects the current Mavo APK and rejects unsafe URLs', () => {
  const url =
    'https://github.com/sourish-dutta-sugo/Mavo/releases/download/New/Mavo.apk';
  assert.deepEqual(
    parseLatestAndroidRelease({
      tag_name: 'New',
      assets: [{ name: 'Mavo.apk', browser_download_url: url }],
    }),
    { version: 'New', displayName: 'Mavo · New', downloadUrl: url }
  );
  assert.equal(
    parseLatestAndroidRelease({
      tag_name: 'New',
      assets: [{ name: 'Mavo.apk', browser_download_url: 'https://example.com/Mavo.apk' }],
    }),
    null
  );
});

test("ABOUT_DOCUMENTS exposes Owner's Declaration pointers, Terms & Conditions, and Privacy Policy clauses", () => {
  assert.deepEqual(
    ABOUT_DOCUMENTS.map((doc) => doc.id),
    ['owner', 'terms', 'privacy']
  );
  assert.ok(ABOUT_DOCUMENTS.every((doc) => doc.clauses.length >= 3));

  const owner = ABOUT_DOCUMENTS.find((doc) => doc.id === 'owner');
  assert.ok(owner?.pointers && owner.pointers.length === 8);
  assert.match(owner.closingNote ?? '', /new India/i);

  const combined = owner.pointers.map((p) => `${p.lead ?? ''} ${p.text}`).join(' ');
  assert.match(combined, /independent/i);
  assert.match(combined, /commerce/i);
  assert.match(combined, /lightweight/i);
  assert.match(combined, /government documentation/i);
  assert.match(combined, /send feedback/i);

  const terms = ABOUT_DOCUMENTS.find((doc) => doc.id === 'terms');
  const privacy = ABOUT_DOCUMENTS.find((doc) => doc.id === 'privacy');
  assert.equal(terms?.meta, 'Effective Date: December 2026');
  assert.equal(terms?.clauses.length, 9);
  assert.equal(privacy?.meta, 'Effective Date: December 2026');
  assert.equal(privacy?.clauses.length, 10);

  assert.ok(
    ABOUT_DOCUMENTS.every(
      (doc) =>
        !doc.meta.includes('—') &&
        !(doc.intro ?? '').includes('—') &&
        !(doc.closingNote ?? '').includes('—') &&
        (doc.id !== 'owner' ||
          doc.clauses.every((c) => !c.heading.includes('—') && !c.body.includes('—'))) &&
        (doc.pointers ?? []).every((p) => !(p.lead ?? '').includes('—') && !p.text.includes('—'))
    )
  );
});

test('website Change Log mirrors app history and excludes website-only plans', () => {
  const entries = getWebsiteChangelog();
  assert.deepEqual(
    entries.map((entry) => entry.version),
    ['Unreleased', ANDROID_RELEASE.version]
  );
  assert.equal(
    entries[0].highlights[0],
    'ADDED: Godown and warehouse management now supports multi-select, bulk delete, default selection, and adding a godown from the product editor.'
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

test('HOW_IT_WORKS_STEPS provides four numbered workflow headings with bullet points and no em dashes', () => {
  assert.equal(HOW_IT_WORKS_STEPS.length, 4);
  const ids = new Set(HOW_IT_WORKS_STEPS.map((s) => s.id));
  assert.equal(ids.size, 4);
  assert.ok(
    HOW_IT_WORKS_STEPS.every(
      (s) =>
        s.title.trim().length > 0 &&
        Array.isArray(s.points) &&
        s.points.length >= 2 &&
        !s.title.includes('—') &&
        s.points.every((p) => p.text.trim().length > 0 && !p.text.includes('—'))
    )
  );
  const setupText = HOW_IT_WORKS_STEPS[0].points.map((p) => p.text).join(' ');
  assert.match(setupText, /terms and conditions/i);
  assert.match(setupText, /location access/i);
  assert.match(setupText, /bank|tax/i);
  assert.match(setupText, /welcome/i);

  const counterLabels = HOW_IT_WORKS_STEPS[1].points.map((p) => p.label);
  assert.deepEqual(counterLabels, ['Home', 'Vouchers', 'Parties']);

  const lastLabels = HOW_IT_WORKS_STEPS[3].points.map((p) => p.label);
  assert.deepEqual(lastLabels, ['Data Management', 'Settings']);
});

test('MAVO_FAQS provides six humanized Q&A entries (4 new-user, 2 existing-user) with zero em dashes', () => {
  assert.equal(MAVO_FAQS.length, 6);
  const ids = new Set(MAVO_FAQS.map((item) => item.id));
  assert.equal(ids.size, MAVO_FAQS.length);
  assert.ok(
    MAVO_FAQS.every(
      (item) =>
        item.question.trim().endsWith('?') &&
        item.answer.trim().length >= 30 &&
        !item.question.includes('—') &&
        !item.answer.includes('—')
    )
  );
  assert.ok(MAVO_FAQS.some((item) => item.id === 'offline-first'));
  assert.ok(MAVO_FAQS.some((item) => item.id === 'data-privacy'));
  assert.ok(MAVO_FAQS.some((item) => item.id === 'switch-devices'));
  assert.ok(MAVO_FAQS.some((item) => item.id === 'troubleshoot-logs'));
});
