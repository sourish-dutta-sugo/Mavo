import QRCode from 'qrcode';

export type ThemeMode = 'light' | 'dark';
export type DeviceMode = 'phone' | 'tablet';
export type ScreenId =
  | 'dashboard'
  | 'vouchers'
  | 'parties'
  | 'reports'
  | 'products'
  | 'counter_sale'
  | 'new_voucher'
  | 'settings';
export type BusinessTypeId = 'retail' | 'wholesale' | 'manufacture' | 'service';

export interface AppRouteMeta {
  id: ScreenId;
  label: string;
  title: string;
}

export interface ShowcaseStage {
  id: string;
  indexLabel: string;
  label: string;
  theme: ThemeMode;
  screen: ScreenId;
  device: DeviceMode;
  title: string;
  sub: string;
  metaLeft: string;
  metaRight: string;
  stageClass: string;
}

export interface BusinessEdition {
  id: BusinessTypeId;
  name: string;
  examples: string;
}

export interface BrandPosterCard {
  id: string;
  index: string;
  tone: 'paper' | 'ink' | 'lime' | 'sunken';
  title: string;
  highlight?: string;
  body: string;
  footerLeft: string;
  kind: 'statement' | 'businesses';
}

export interface ContactValidationResult {
  valid: boolean;
  kind: 'email' | 'phone' | null;
  error: string | null;
  normalized: string;
}

export const BRAND_LOGOS = {
  icon: '/brand/logo/mavo-mark.svg',
  horizontal: '/brand/logo/mavo-lockup-horizontal.svg',
  stacked: '/brand/logo/mavo-lockup-stacked.svg',
  submark: '/brand/logo/mavo-mark-alone.svg',
} as const;

export const APP_EMBED_PATH = '/mavo-app/embed.html';

export const APP_ROUTES: Record<ScreenId, AppRouteMeta> = {
  dashboard: {
    id: 'dashboard',
    label: 'Home',
    title: 'Mavo Home dashboard',
  },
  vouchers: {
    id: 'vouchers',
    label: 'Vouchers',
    title: 'Mavo Vouchers register',
  },
  parties: {
    id: 'parties',
    label: 'Parties',
    title: 'Mavo Parties ledger',
  },
  reports: {
    id: 'reports',
    label: 'Reports',
    title: 'Mavo Financial reports',
  },
  products: {
    id: 'products',
    label: 'Products',
    title: 'Mavo Products & stock',
  },
  counter_sale: {
    id: 'counter_sale',
    label: 'Quick Sale',
    title: 'Mavo Express counter billing',
  },
  new_voucher: {
    id: 'new_voucher',
    label: 'Create Voucher',
    title: 'Mavo Create new entries',
  },
  settings: {
    id: 'settings',
    label: 'Settings',
    title: 'Mavo Settings & preferences',
  },
};

export function isKnownScreenId(value: string): value is ScreenId {
  return Object.prototype.hasOwnProperty.call(APP_ROUTES, value);
}

export function buildAppEmbedUrl(
  theme: ThemeMode,
  device: DeviceMode,
  screen: ScreenId,
  interactive = true
): string {
  const params = new URLSearchParams({
    device,
    theme,
    interactive: interactive ? '1' : '0',
  });
  const hash = screen === 'dashboard' ? '' : `#${screen}`;
  return `${APP_EMBED_PATH}?${params.toString()}${hash}`;
}

export function getShowcaseStages(
  theme: ThemeMode,
  device: DeviceMode = 'phone'
): ShowcaseStage[] {
  const isLight = theme === 'light';
  const themeName = isLight ? 'Paper' : 'Obsidian';
  const deviceLabel = device === 'tablet' ? 'Tablet' : 'Phone';

  return [
    {
      id: `${theme}-dashboard-${device}-1`,
      indexLabel: '01 / 04',
      label: `${themeName} · Home (${deviceLabel})`,
      theme,
      screen: 'dashboard',
      device,
      title: 'Clear day’s work.',
      sub: isLight
        ? 'Sales, purchase, quick actions and recent bills in one glance on warm Mavo Paper.'
        : 'Sales, purchase, quick actions and recent bills in calm tonal steps on Mavo Obsidian.',
      metaLeft: 'FY 2026–27 · Offline-first',
      metaRight: isLight ? 'Paper #F9F9F6' : 'Obsidian #16181D',
      stageClass: isLight ? 'stage-paper' : 'stage-obsidian',
    },
    {
      id: `${theme}-vouchers-${device}-2`,
      indexLabel: '02 / 04',
      label: `${themeName} · Vouchers (${deviceLabel})`,
      theme,
      screen: 'vouchers',
      device,
      title: 'Every bill, in order.',
      sub: 'Switch between All, Posted and Drafts. Entries stay grouped cleanly with exact rupee totals.',
      metaLeft: '10+ voucher types',
      metaRight: 'Tabular ₹ numerals',
      stageClass: isLight ? 'stage-sunken' : 'stage-elevated',
    },
    {
      id: `${theme}-parties-${device}-3`,
      indexLabel: '03 / 04',
      label: `${themeName} · Parties (${deviceLabel})`,
      theme,
      screen: 'parties',
      device,
      title: 'Every party, settled.',
      sub: 'Track receivables, payables and overdue accounts with Dr/Cr balances and full ledger statements.',
      metaLeft: `${deviceLabel} view`,
      metaRight: 'To Collect · To Pay',
      stageClass: isLight ? 'stage-white' : 'stage-card',
    },
    {
      id: `${theme}-reports-${device}-4`,
      indexLabel: '04 / 04',
      label: `${themeName} · Reports (${deviceLabel})`,
      theme,
      screen: 'reports',
      device,
      title: 'All books, wide open.',
      sub: 'Trial Balance, Profit & Loss, Balance Sheet, GST summary and stock reports ready anytime.',
      metaLeft: 'Financials & Operations',
      metaRight: 'Signal #A8F542',
      stageClass: isLight ? 'stage-soft-lime' : 'stage-jet',
    },
  ];
}

export const BUSINESS_EDITIONS: BusinessEdition[] = [
  {
    id: 'retail',
    name: 'Retail',
    examples: 'Kirana, electronics, apparel, hardware, medical',
  },
  {
    id: 'wholesale',
    name: 'Wholesale',
    examples: 'Distributors, grain, FMCG, building material',
  },
  {
    id: 'manufacture',
    name: 'Manufacture',
    examples: 'Workshops, food units, garment, assembly',
  },
  {
    id: 'service',
    name: 'Service',
    examples: 'Repairs, transport, agencies, contractors',
  },
];

// Social & Web + Who We Serve
export const BRAND_POSTER_CARDS: BrandPosterCard[] = [
  {
    id: 'plain-card',
    index: '',
    tone: 'paper',
    title: 'Plain words, exact books.',
    body: 'No debit-credit puzzles or cryptic codes. Every entry reads like how you already talk at the shop.',
    footerLeft: 'Record. Transact. Grow.',
    kind: 'statement',
  },
  {
    id: 'counter-card',
    index: '',
    tone: 'ink',
    title: 'The counter is the',
    highlight: 'test.',
    body: 'Fast billing for the busiest hour of the day. Offline-first and calm under pressure.',
    footerLeft: 'Made in India',
    kind: 'statement',
  },
  {
    id: 'free-card',
    index: '',
    tone: 'lime',
    title: 'Free at the core.',
    body: 'Your bills, stock and books should not sit behind a paywall.',
    footerLeft: 'More features coming soon',
    kind: 'statement',
  },
  {
    id: 'businesses-card',
    index: '',
    tone: 'sunken',
    title: 'Four kinds of business.',
    body: 'Built around the shops, godowns and workshops running across India.',
    footerLeft: '10+ voucher types',
    kind: 'businesses',
  },
];

export const SAMPLE_INVOICE_ROWS = [
  {
    party: 'Agarwal Distributors',
    meta: 'Sale · SAL/2026-27/0004',
    amount: 140000,
  },
  {
    party: 'TechBridge Refurbishers',
    meta: 'Income · INC-2026-1013',
    amount: 47200,
  },
  {
    party: 'Bengal Digital Hub',
    meta: 'Credit Note · CN-2026-1013',
    amount: -22408.2,
  },
  {
    party: 'BlueDart Express Logistics',
    meta: 'Expense · EXP-2026-1013',
    amount: -5664,
  },
] as const;

export interface SystemVoucherEntry {
  label: string;
  meta: string;
  amount: number;
  showPlus?: boolean;
}

export type SystemVoucherTabId = 'sale' | 'purchase' | 'expense' | 'gst';

export interface SystemVoucherTab {
  id: SystemVoucherTabId;
  label: string;
  eyebrow: string;
  party: string;
  totalLabel: string;
  entries: SystemVoucherEntry[];
}

export const SYSTEM_VOUCHER_TABS: SystemVoucherTab[] = [
  {
    id: 'sale',
    label: 'Sale',
    eyebrow: 'Tax Invoice · SAL/2026-27/0004',
    party: 'Agarwal Distributors',
    totalLabel: 'Net invoice value',
    entries: [
      {
        label: 'Basmati Rice 25kg × 40',
        meta: 'HSN 1006 · ₹2,450.00 / bag',
        amount: 98000,
      },
      {
        label: 'Kachi Ghani Mustard Oil × 25',
        meta: 'HSN 1514 · ₹1,680.00 / tin',
        amount: 42000,
      },
      {
        label: 'CGST + SGST (5%)',
        meta: 'CGST ₹3,500.00 · SGST ₹3,500.00',
        amount: 7000,
        showPlus: true,
      },
      {
        label: 'Freight & Loading',
        meta: 'Direct godown dispatch',
        amount: 1400,
        showPlus: true,
      },
    ],
  },
  {
    id: 'purchase',
    label: 'Purchase',
    eyebrow: 'Purchase Bill · PUR/2026-27/0318',
    party: 'Patel Traders',
    totalLabel: 'Net payable bill',
    entries: [
      {
        label: 'Refined Soyabean Oil × 60',
        meta: 'HSN 1507 · ₹1,850.00 / tin',
        amount: 111000,
      },
      {
        label: 'Toor Dal 50kg × 18',
        meta: 'HSN 0713 · ₹4,200.00 / bag',
        amount: 75600,
      },
      {
        label: 'Input GST Credit (5%)',
        meta: 'ITC eligible · CGST + SGST',
        amount: 9330,
        showPlus: true,
      },
      {
        label: 'Supplier Cartage',
        meta: 'Unloading at main counter',
        amount: 270,
        showPlus: true,
      },
    ],
  },
  {
    id: 'expense',
    label: 'Expense',
    eyebrow: 'Operating Expense · EXP/2026-27/1013',
    party: 'Counter & Godown',
    totalLabel: 'Total operating expense',
    entries: [
      {
        label: 'BlueDart Express Logistics',
        meta: 'Courier & parcel dispatch · UPI',
        amount: -5664,
      },
      {
        label: 'Godown Rent · December',
        meta: 'NEFT · Sector 4 storage',
        amount: -22000,
      },
      {
        label: 'Shop Electricity · MSEB',
        meta: 'Meter 4092 · Cash ledger',
        amount: -4850,
      },
      {
        label: 'Thermal Billing Rolls',
        meta: '80mm counter paper pack',
        amount: -2350,
      },
    ],
  },
  {
    id: 'gst',
    label: 'GST',
    eyebrow: 'GST Summary · Q3 2026–27',
    party: 'GSTR-3B Ready Ledger',
    totalLabel: 'Net GST payable',
    entries: [
      {
        label: 'Output CGST Collected',
        meta: 'Sales & debit adjustments',
        amount: 27420,
        showPlus: true,
      },
      {
        label: 'Output SGST Collected',
        meta: 'Sales & debit adjustments',
        amount: 27420,
        showPlus: true,
      },
      {
        label: 'Less: Input CGST Credit',
        meta: 'Verified purchase bills',
        amount: -11830,
      },
      {
        label: 'Less: Input SGST Credit',
        meta: 'Verified purchase bills',
        amount: -11830,
      },
    ],
  },
];

export const ANDROID_RELEASE = {
  version: 'v0.0.01',
  displayName: 'Mavo · v0.0.01',
  githubUrl: 'https://github.com',
  fileName: 'Mavo-v0.0.01.apk',
  downloadPath: '/downloads/mavo-v0.0.01.apk',
  minAndroid: 'Android 8.0+',
  channel: 'In production',
} as const;

export interface ChangelogEntry {
  version: string;
  tag: string;
  title: string;
  summary: string;
  highlights: string[];
}

export const MAVO_CHANGELOG: ChangelogEntry[] = [
  {
    version: 'v0.0.01',
    tag: 'In production',
    title: 'Android preview build & live app suite',
    summary:
      'Complete offline-first shop accounting across Home, Vouchers, Parties, Products, Quick Sale, and Reports.',
    highlights: [
      'Home dashboard with KPI strip, quick actions & recent voucher stream',
      '10+ voucher types across All, Posted, and Drafts tabs with search & filters',
      'Parties ledger tracking To Collect, To Pay, and Dr/Cr account balances',
      'Products catalog and Quick Sale express counter billing workflow',
      'Trial Balance, Profit & Loss, Balance Sheet, Stock & GST Summary reports',
      'Dual Day Paper and night Obsidian themes tuned for phone and tablet screens',
      'Interactive live device preview, theme comparison slider & System ledger card',
      'Direct Android APK download drawer with GitHub release QR code',
    ],
  },
  {
    version: 'Upcoming',
    tag: 'Coming soon',
    title: 'iOS, Desktop & Counter Print Suite',
    summary:
      'Same plain-word Paper and Obsidian ledger experience expanding natively to iPhone, iPad, Mac, and Windows counters.',
    highlights: [
      'Native iOS app for iPhone and iPad counters',
      'Desktop companion for Windows and macOS billing desks',
      'Direct 2-inch & 3-inch thermal receipt and GST invoice print layouts',
      'Unified encrypted backup & restore format across all devices',
    ],
  },
];

/**
 * Returns only shipped releases for the Change Log modal (excludes upcoming plans).
 */
export function getReleasedChangelog(): ChangelogEntry[] {
  return MAVO_CHANGELOG.filter(
    (entry) =>
      entry.version.toLowerCase() !== 'upcoming' &&
      entry.tag.toLowerCase() !== 'coming soon'
  );
}

export interface AboutClause {
  heading: string;
  body: string;
}

export interface AboutPolicyDocument {
  id: 'owner' | 'terms' | 'privacy';
  title: string;
  meta: string;
  clauses: AboutClause[];
}

export const ABOUT_DOCUMENTS: AboutPolicyDocument[] = [
  {
    id: 'owner',
    title: "Owner's Declaration",
    meta: 'Independent product · Built in India',
    clauses: [
      {
        heading: 'Independent ownership',
        body: 'Mavo is independently conceived, designed, and maintained as plain-language business accounting software for Indian shops and counters.',
      },
      {
        heading: 'Honest preview notice',
        body: 'Sample party names, invoices, and rupee totals shown on this website are demonstration records only and do not represent live customer accounts.',
      },
      {
        heading: 'No hidden traps',
        body: 'Core billing, stock, and party ledger features are declared free to use without dark patterns, forced ad walls, or resale of your business records.',
      },
    ],
  },
  {
    id: 'terms',
    title: 'Terms & Conditions',
    meta: 'Effective Dec 2026 · Indian shop software',
    clauses: [
      {
        heading: 'Free core license',
        body: 'Core billing, stock, and party ledger tools are free on supported Android devices without mandatory subscription lock-ins.',
      },
      {
        heading: 'Counter accuracy',
        body: 'You verify GST rates, voucher entries, and ledger summaries on your books prior to statutory tax filing.',
      },
      {
        heading: 'Local backup care',
        body: 'Keep regular ledger exports before resetting, changing devices, or uninstalling the app.',
      },
    ],
  },
  {
    id: 'privacy',
    title: 'Privacy Policy',
    meta: 'Local-first · Zero ad tracking',
    clauses: [
      {
        heading: 'On-device storage',
        body: 'Party names, balances, stock counts, and daily invoices remain locally on your phone or tablet.',
      },
      {
        heading: 'Zero ad or analytics SDKs',
        body: 'Mavo never embeds advertising trackers or reads your turnover data in the background.',
      },
      {
        heading: 'User-initiated exports',
        body: 'Invoices, statements, and backup files leave your device only when you choose to share them.',
      },
    ],
  },
];

export interface HowItWorksStep {
  id: string;
  title: string;
  description: string;
}

export const HOW_IT_WORKS_STEPS: HowItWorksStep[] = [
  {
    id: 'install-setup',
    title: 'Install & set up your shop',
    description:
      'Download the Android APK. Pick your shop and open your books right away.',
  },
  {
    id: 'record-vouchers',
    title: 'Record bills in plain words',
    description:
      'Switch between Quick Sale and 10+ voucher types across Sale, Purchase, Expense, Receipt, Payment, and GST in everyday shop language.',
  },
  {
    id: 'track-offline',
    title: 'Track parties, stock & cash',
    description:
      'Keep To Collect, To Pay, Dr/Cr balances, and product counts up to date offline with exact Indian rupee grouping on your device.',
  },
  {
    id: 'reports-backup',
    title: 'Check reports & export backups',
    description:
      'Review Trial Balance, Profit & Loss, Balance Sheet, Stock, and GST Summary reports, then share or back up files only when you choose.',
  },
];

export interface FaqItem {
  id: string;
  question: string;
  answer: string;
}

export const MAVO_FAQS: FaqItem[] = [
  {
    id: 'free-core',
    question: 'Is Mavo really free at the core?',
    answer:
      'Yes. Core billing, stock tracking, and party ledger tools are free on supported Android devices with no mandatory subscription lock-in, dark patterns, or forced ad walls.',
  },
  {
    id: 'offline-first',
    question: 'Does Mavo work offline?',
    answer:
      'Yes. Mavo is built offline-first for daily Indian counters, so your Home dashboard, vouchers, party balances, products, and reports work without depending on a constant internet connection.',
  },
  {
    id: 'data-privacy',
    question: 'Where is my business data stored?',
    answer:
      'Your party names, balances, stock counts, and daily invoices stay locally on your phone or tablet. Mavo never embeds ad or analytics trackers, and exports leave your device only when you choose to share them. Keep regular ledger backups before resetting or switching phones.',
  },
  {
    id: 'platforms',
    question: 'Which devices are supported right now?',
    answer:
      'The Android build (v0.0.01 for Android 8.0+) is in production today with both phone and tablet layouts. Native iOS (iPhone and iPad) and Desktop (Windows and macOS) editions are planned next.',
  },
  {
    id: 'business-vouchers',
    question: 'What business types and vouchers does Mavo support?',
    answer:
      'Mavo is built for Indian retail, wholesale, manufacturing, and service businesses. It includes 10+ voucher types across All, Posted, and Drafts tabs, plus Quick Sale counter billing and GST Summary reports.',
  },
  {
    id: 'demo-preview',
    question: 'Is the interactive preview on this page a real account?',
    answer:
      'No. All party names, invoices, and rupee totals shown in the live website preview and System ledger card are sample demonstration records only and do not represent real customer accounts.',
  },
];

export function computeLedgerTotal(entries: readonly SystemVoucherEntry[]): number {
  return entries.reduce((sum, entry) => sum + entry.amount, 0);
}

export function buildQrMatrix(text: string): { size: number; cells: boolean[] } {
  const safeText = text.trim() || 'https://mavo.app';
  const qr = QRCode.create(safeText, { errorCorrectionLevel: 'M' });
  const size = qr.modules.size;
  const cells: boolean[] = new Array(size * size);
  for (let i = 0; i < size * size; i += 1) {
    cells[i] = Boolean(qr.modules.data[i]);
  }
  return { size, cells };
}

export interface CardPointerMetrics {
  mxPct: string;
  myPct: string;
  shadowX: number;
  shadowY: number;
  tiltX: number;
  tiltY: number;
}

export function clampSplitPercentage(pct: number): number {
  if (!Number.isFinite(pct)) return 50;
  return Math.max(0, Math.min(100, pct));
}

export function computeCardPointerMetrics(
  clientX: number,
  clientY: number,
  rect: { left: number; top: number; width: number; height: number }
): CardPointerMetrics {
  const safeW = rect.width > 0 ? rect.width : 1;
  const safeH = rect.height > 0 ? rect.height : 1;
  const px = Math.max(0, Math.min(1, (clientX - rect.left) / safeW));
  const py = Math.max(0, Math.min(1, (clientY - rect.top) / safeH));
  const nx = (px - 0.5) * 2;
  const ny = (py - 0.5) * 2;

  return {
    mxPct: `${(px * 100).toFixed(2)}%`,
    myPct: `${(py * 100).toFixed(2)}%`,
    shadowX: Number((nx * 8).toFixed(2)),
    shadowY: Number((ny * 8).toFixed(2)),
    tiltX: Number((-ny * 1.1).toFixed(2)),
    tiltY: Number((nx * 1.1).toFixed(2)),
  };
}

export function resolveShowcaseStage(progress: number): number {
  const clamped = Math.max(0, Math.min(1, Number.isFinite(progress) ? progress : 0));
  const t = clamped * 3.5;
  if (t >= 3.07) return 3;
  if (t >= 2.02) return 2;
  if (t >= 0.97) return 1;
  return 0;
}

export function formatINR(amount: number, showPlus = false): string {
  const isNegative = amount < 0;
  const abs = Math.abs(amount);
  const formatted = new Intl.NumberFormat('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(abs);
  if (isNegative) return `−₹${formatted}`;
  if (showPlus && abs > 0) return `+₹${formatted}`;
  return `₹${formatted}`;
}

export function validateContactInput(raw: string): ContactValidationResult {
  const value = raw.trim();
  if (!value) {
    return {
      valid: false,
      kind: null,
      error: 'Enter an email address or 10-digit mobile number.',
      normalized: '',
    };
  }

  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
  if (emailPattern.test(value)) {
    return {
      valid: true,
      kind: 'email',
      error: null,
      normalized: value.toLowerCase(),
    };
  }

  const digits = value.replace(/[\s\-()+]/g, '');
  const indianPhone = digits.length === 12 && digits.startsWith('91')
    ? digits.slice(2)
    : digits;

  if (/^[6-9]\d{9}$/.test(indianPhone)) {
    return {
      valid: true,
      kind: 'phone',
      error: null,
      normalized: `+91 ${indianPhone.slice(0, 5)} ${indianPhone.slice(5)}`,
    };
  }

  return {
    valid: false,
    kind: null,
    error: 'Use a valid email or 10-digit Indian mobile number.',
    normalized: '',
  };
}
