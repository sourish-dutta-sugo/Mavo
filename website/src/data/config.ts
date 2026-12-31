import QRCode from 'qrcode';
import appChangelog from '../../../app/src/main/assets/changelog.json';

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

const BASE_URL = import.meta.env.BASE_URL;

export const BRAND_LOGOS = {
  icon: `${BASE_URL}assets/logos/favicon.svg`,
  iconLight: `${BASE_URL}assets/logos/icon-dark.svg`,
  iconDark: `${BASE_URL}assets/logos/icon-light.svg`,
  horizontal: `${BASE_URL}assets/logos/secondary.svg`,
  horizontalWhite: `${BASE_URL}assets/logos/secondary-white.svg`,
  stacked: `${BASE_URL}assets/logos/primary.svg`,
  stackedWhite: `${BASE_URL}assets/logos/primary-white.svg`,
  submark: `${BASE_URL}assets/logos/submark.svg`,
  submarkWhite: `${BASE_URL}assets/logos/submark-white.svg`,
} as const;

export const APP_EMBED_PATH = `${BASE_URL}preview/index.html`;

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

// Directly adapted from Mavo brand-book.html (Social & Web + Who We Serve)
export const BRAND_POSTER_CARDS: BrandPosterCard[] = [
  {
    id: 'plain-card',
    index: '',
    tone: 'paper',
    title: 'Actual Datas.',
    body: 'Real-world calculated comparison across growth, offline reliability, speed, value, and trust.',
    footerLeft: 'Record. Transact. Grow.',
    kind: 'statement',
  },
  {
    id: 'counter-card',
    index: '',
    tone: 'ink',
    title: 'Might.',
    body: 'Comparing Mavo idea potential and daily shop fit against realistic audience adoption.',
    footerLeft: 'Made in India',
    kind: 'statement',
  },
  {
    id: 'free-card',
    index: '',
    tone: 'lime',
    title: 'Usability.',
    body: 'Overall usability rate ratio across everyday billing, offline access, and standout interface clarity.',
    footerLeft: 'More features coming soon',
    kind: 'statement',
  },
  {
    id: 'businesses-card',
    index: '',
    tone: 'sunken',
    title: 'Domain Expansion.',
    body: 'Sample expansion headroom across Indian billing, ERP, and ledger categories.',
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
  githubUrl: 'https://github.com/sourish-dutta-sugo/Mavo',
  latestReleaseApiUrl: 'https://api.github.com/repos/sourish-dutta-sugo/Mavo/releases/latest',
  latestDownloadUrl: 'https://github.com/sourish-dutta-sugo/Mavo/releases/latest/download/Mavo.apk',
  minAndroid: 'Android 8.0+',
  channel: 'Released',
} as const;

export interface LatestAndroidRelease {
  version: string;
  displayName: string;
  downloadUrl: string;
}

export function parseLatestAndroidRelease(payload: unknown): LatestAndroidRelease | null {
  if (typeof payload !== 'object' || payload === null) return null;

  const release = payload as { tag_name?: unknown; assets?: unknown };
  const version = typeof release.tag_name === 'string' ? release.tag_name.trim() : '';
  if (!version || !Array.isArray(release.assets)) return null;

  const asset = release.assets.find((candidate) => {
    if (typeof candidate !== 'object' || candidate === null) return false;

    const item = candidate as { name?: unknown; browser_download_url?: unknown };
    if (item.name !== 'Mavo.apk' || typeof item.browser_download_url !== 'string') {
      return false;
    }

    try {
      const url = new URL(item.browser_download_url);
      return (
        url.origin === 'https://github.com' &&
        url.pathname.startsWith('/sourish-dutta-sugo/Mavo/releases/download/') &&
        url.pathname.endsWith('/Mavo.apk')
      );
    } catch {
      return false;
    }
  }) as { browser_download_url: string } | undefined;

  if (!asset) return null;
  return {
    version,
    displayName: `Mavo · ${version}`,
    downloadUrl: asset.browser_download_url,
  };
}

export interface ChangelogEntry {
  version: string;
  tag: string;
  title: string;
  summary: string;
  highlights: string[];
}

export const MAVO_CHANGELOG: ChangelogEntry[] = [
  ...appChangelog.history.map((entry) => ({
    version:
      entry.version === 'Unreleased' || entry.version.startsWith('v')
        ? entry.version
        : `v${entry.version}`,
    tag: entry.tag,
    title: entry.title,
    summary: entry.summary,
    highlights: entry.changes,
  })),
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
 * Returns app changelog entries and excludes website-only upcoming plans.
 */
export function getWebsiteChangelog(): ChangelogEntry[] {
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

export interface AboutPointer {
  lead?: string;
  text: string;
}

export interface AboutPolicyDocument {
  id: 'owner' | 'terms' | 'privacy';
  title: string;
  meta: string;
  intro?: string;
  pointers?: AboutPointer[];
  closingNote?: string;
  clauses: AboutClause[];
}

export const ABOUT_DOCUMENTS: AboutPolicyDocument[] = [
  {
    id: 'owner',
    title: "Owner's Declaration",
    meta: 'Independent product · Student-built in India',
    intro: 'A transparent note from the creator behind Mavo:',
    pointers: [
      {
        lead: 'Independent & AI-assisted',
        text: 'Mavo is an independent product and it has been built using AI.',
      },
      {
        lead: 'Kept reliable at the core',
        text: 'Important checks have been kept in mind from the start so nothing unexpected fails during your work.',
      },
      {
        lead: 'Commerce student journey',
        text: 'Building this with AI while studying as a commerce-background student has been very challenging, and every part has taken real effort.',
      },
      {
        lead: 'Getting sharper every day',
        text: 'Because we are still studying and do not yet hold complete information across every market practice, we are building Mavo more precisely day by day.',
      },
      {
        lead: 'Regular workflow ready',
        text: 'New updates will keep arriving. While some areas may not be strictly exact per every statutory law yet, you can use Mavo comfortably for your regular day-to-day workflow.',
      },
      {
        lead: 'Lightweight for real business',
        text: 'With tools becoming crowded and overpopulated with bloat these days, Mavo is built as a very lightweight application that you can genuinely implement in a real business.',
      },
      {
        lead: 'Road ahead & government documentation',
        text: 'We are moving ahead of time, focused on building Mavo much better and pursuing proper government documentation as we grow this forward.',
      },
      {
        lead: 'Updated directly from your feedback',
        text: 'Everything will be improved around your needs. You can send your questions, ideas, visual glitches, or bug reports through the Send feedback form below and we will review them.',
      },
    ],
    closingNote:
      'Have a very good day and a great time using the app. We are good to go, building everything new for the new India.',
    clauses: [
      {
        heading: 'Independent & AI-assisted product',
        body: 'Mavo is an independent product built with AI by a commerce student, refined more precisely day by day.',
      },
      {
        heading: 'Lightweight daily shop workflow',
        body: 'Built to stay reliable and lightweight enough to run inside a real business, even as formal compliance evolves through updates.',
      },
      {
        heading: 'Feedback-driven updates',
        body: 'Questions, ideas, bug reports, and visual glitches submitted through the feedback form directly guide future updates.',
      },
    ],
  },
  {
    id: 'terms',
    title: 'Terms & Conditions',
    meta: 'Effective Date: December 2026',
    clauses: [
      {
        heading: '1. Acceptance of Terms',
        body: 'By downloading, installing, or using Mavo ("the App"), you agree to these Terms & Conditions. If you do not agree, do not use the App.',
      },
      {
        heading: '2. Nature of the App',
        body: 'Mavo is a local-first business billing, inventory, party, and accounting utility designed for Indian sellers. Mavo does not operate a hosted cloud database or user-account server for your business records.',
      },
      {
        heading: '3. Not Tax, Accounting, or Legal Advice',
        body: 'Calculations, GST summaries, HSN/SAC entries, ledgers, and invoice templates generated by Mavo are provided solely as software tools. Mavo is not a Chartered Accountant, tax advisor, or legal service. You are solely responsible for verifying the accuracy of your invoices, GST rates, tax filings, and compliance with applicable Indian laws (including the CGST/SGST/IGST Acts and record-keeping requirements).',
      },
      {
        heading: '4. Your Data, Security & Backups',
        body: 'Your business records are stored locally on your device. You are responsible for maintaining device security (screen lock, OS updates, trusted devices) and keeping regular backups. Password-encrypted backups (.zip.enc) require your password to restore — lost passwords cannot be recovered by Mavo.',
      },
      {
        heading: '5. Optional Third-Party Lookups',
        body: "When you choose to verify a PIN code, IFSC code, or GSTIN, Mavo sends only that identifier to third-party public lookup services over HTTPS. Availability and accuracy of third-party services are outside Mavo's control.",
      },
      {
        heading: '6. Acceptable Use & Intellectual Property',
        body: "All rights in Mavo's software, branding, and design belong to its developer. You may not reverse-engineer, copy, redistribute, or use the App for unlawful purposes.",
      },
      {
        heading: '7. Disclaimer of Warranties & Limitation of Liability',
        body: 'Mavo is provided "AS IS" and "AS AVAILABLE" without warranties of any kind, express or implied. To the maximum extent permitted by applicable law, the developer shall not be liable for any direct, indirect, incidental, or consequential loss, including data loss, business interruption, tax penalties, or accounting discrepancies arising from use of the App.',
      },
      {
        heading: '8. Data Deletion & Uninstall',
        body: 'You may permanently delete all local business data at any time from Settings → Data Management → Delete all data. Uninstalling the App removes app-private local data (files you manually exported to Downloads or shared remain under your control).',
      },
      {
        heading: '9. Updates & Governing Law',
        body: 'These terms may be updated as the App evolves; continued use after an update indicates acceptance. These terms are governed by the laws of India.',
      },
    ],
  },
  {
    id: 'privacy',
    title: 'Privacy Policy',
    meta: 'Effective Date: December 2026',
    clauses: [
      {
        heading: '1. Local-First Data Storage',
        body: 'Mavo stores your business profile, parties, products, invoices/vouchers, expenses, incomes, ledgers, and attachments locally on your device in an on-device SQLite database (Mavo.db). Mavo does not upload your business records to any Mavo-operated server, and does not require a cloud account or login.',
      },
      {
        heading: '2. Android Auto-Backup & Transfers',
        body: 'To reduce accidental exposure of financial records, Android auto-backup is disabled (allowBackup=false) and app databases, preferences, and crash logs are excluded from cloud backups and device-to-device transfers.',
      },
      {
        heading: '3. Backups & Exports You Control',
        body: "• Database backups (.zip): Contain your local database and attachments. If you set an optional password, the backup is encrypted using AES-256-GCM (.zip.enc). Without a password, the backup is unencrypted.\n• Exports (PDF, CSV, Excel .xlsx): Plain files saved to your Downloads/Mavo folder or shared via Android's share sheet (e.g., WhatsApp, email, print) only when you tap Export, Save, Print, or Share. Once exported or shared, those files are outside Mavo's control.",
      },
      {
        heading: '4. Permissions & How They Are Used',
        body: "• Internet (INTERNET): Used only for optional PIN code, IFSC, and GSTIN lookups described below.\n• Location (ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION): Optional and requested only during setup if you choose to auto-detect your state and PIN code using your device's Geocoder. Location coordinates are not stored or sent to any Mavo server.\n• Legacy Storage (WRITE_EXTERNAL_STORAGE, Android 9 and below only): Used solely to save exported files to Downloads/Mavo on older Android versions.",
      },
      {
        heading: '5. Optional Online Lookups (Third-Party Services)',
        body: 'When you enter a valid PIN code, IFSC code, or GSTIN for auto-fill, Mavo sends only that code over HTTPS to the corresponding public lookup service:\n• PIN Code → api.postalpincode.in\n• IFSC Code → ifsc.razorpay.com\n• GSTIN → api.copreco.com\nNo invoice data, customer lists, balances, or business documents are ever sent.',
      },
      {
        heading: '6. On-Device Processing (ML Kit)',
        body: 'Receipt/text recognition features use Google ML Kit text recognition on-device.',
      },
      {
        heading: '7. Crash Logs & Diagnostics',
        body: 'If the App crashes, technical stack traces (without uploading automatically) are saved locally in app-private storage (up to the 10 most recent logs). They are never uploaded.',
      },
      {
        heading: '8. No Ads, Analytics, or Data Selling',
        body: 'Mavo contains no advertising SDKs, no behavioral analytics, no third-party trackers, and does not sell or rent your data.',
      },
      {
        heading: '9. Your Rights & Data Deletion',
        body: 'You have full control over your data on your device. You can export your records or permanently erase all business data anytime via Settings → Data Management → Delete all data, or by uninstalling the App.',
      },
      {
        heading: '10. Contact & Policy Reference',
        body: 'For privacy questions or security reports, contact the developer privately via GitHub (https://github.com/sourish-dutta-sugo).',
      },
    ],
  },
];

export interface HowItWorksPoint {
  label?: string;
  text: string;
}

export interface HowItWorksStep {
  id: string;
  title: string;
  points: HowItWorksPoint[];
}

export const HOW_IT_WORKS_STEPS: HowItWorksStep[] = [
  {
    id: 'download-setup',
    title: 'Download and finish the quick setup',
    points: [
      {
        label: 'Onboarding',
        text: 'Download the APK, open Mavo, tick the box to accept the terms and conditions, and tap Continue.',
      },
      {
        label: 'Basic details & location',
        text: 'Enter your shop details and address, then allow the location access pop-up so your state and city fill in smoothly.',
      },
      {
        label: 'Bank & tax (optional)',
        text: 'Add your bank account, UPI ID, or GSTIN on the third setup screen if you want them on invoices, or skip it and tap Continue.',
      },
      {
        label: 'Welcome pop-up',
        text: 'Choose how you want to begin on the final welcome prompt, either starting a fresh ledger or restoring an earlier backup.',
      },
    ],
  },
  {
    id: 'daily-dashboard',
    title: 'Run your daily counter from Home, Vouchers, and Parties',
    points: [
      {
        label: 'Home',
        text: 'See Sales, Purchase, Cash, Bank & UPI, Inventory, and GST at a glance, plus quick Create shortcuts and your latest bills.',
      },
      {
        label: 'Vouchers',
        text: 'Switch cleanly between All, Posted, and Drafts across Sales, Purchases, Expenses, Quotations, Receipts, and Payments.',
      },
      {
        label: 'Parties',
        text: 'Check customer and supplier accounts with To Collect and To Pay totals and live Dr/Cr balances.',
      },
    ],
  },
  {
    id: 'billing-reports',
    title: 'Ring up Quick Sales, stock, and full reports',
    points: [
      {
        label: 'Products & Quick Sale',
        text: 'Manage stock prices and quantities, and print or share counter bills in a few taps.',
      },
      {
        label: 'Reports & Ledger Books',
        text: 'Open Trial Balance, Profit & Loss, Balance Sheet, Stock Report, and GST Summary whenever you need to review numbers.',
      },
    ],
  },
  {
    id: 'backups-control',
    title: 'Keep backups safe and adjust settings anytime',
    points: [
      {
        label: 'Data Management',
        text: 'Open Settings to save a local .zip, Excel, or CSV backup, import existing records, or restore straight onto a new device.',
      },
      {
        label: 'Settings',
        text: 'Update your business profile, logo, signature, bank and tax info, theme, or check past financial years whenever needed.',
      },
    ],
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
    question: 'Is Mavo actually free, or will I hit a paywall later?',
    answer:
      'Core billing, vouchers, party ledgers, and stock tracking are free to use on Android with no forced subscription or ads getting in the way of your counter. We may offer optional paid add-ons later on, while your everyday shop books stay free.',
  },
  {
    id: 'offline-first',
    question: 'Will it work in my shop when the internet goes down?',
    answer:
      'Yes. Everything runs locally on your phone or tablet, so slow mobile data or an offline Wi-Fi router will not hold up a customer waiting for a bill. You can create vouchers, check party balances, and open reports completely offline.',
  },
  {
    id: 'data-privacy',
    question: 'Wait, where does all my shop and customer data get saved?',
    answer:
      'Your invoices, stock counts, and party records stay right on your device rather than sitting on an external server. Nothing leaves your phone unless you choose to export a bill, CSV sheet, or backup file yourself.',
  },
  {
    id: 'platforms',
    question: 'What phones or tablets can I run Mavo on right now?',
    answer:
      'Right now you can download the Android app (v0.0.01) for any phone or tablet running Android 8.0 or newer. Versions for iPhone, iPad, Windows, and Mac are next on our list.',
  },
  {
    id: 'switch-devices',
    question: 'I am switching phones or resetting my device. How do I avoid losing my books?',
    answer:
      'Before resetting or changing phones, open More, go to Data Management, and tap Backup now to save a local copy (.zip, Excel, or CSV) to your files or drive. Once you install Mavo on the new phone, tap Restore from backup in the same menu to bring everything back.',
  },
  {
    id: 'troubleshoot-logs',
    question: 'Something on my screen or export is not working right. What should I check first?',
    answer:
      'Open More, tap Data Management, and check Export crash logs to see if the app saved an error detail you can share. Then send us a quick note in the feedback form right below this section telling us which screen you were on so we can fix it.',
  },
];

export function computeLedgerTotal(entries: readonly SystemVoucherEntry[]): number {
  return entries.reduce((sum, entry) => sum + entry.amount, 0);
}

export function buildQrMatrix(text: string): { size: number; cells: boolean[] } {
  const safeText = text.trim() || 'https://sourish-dutta-sugo.github.io/Mavo/';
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
