# Mavo

[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Material 3](https://img.shields.io/badge/Material%203-6750A4?logo=materialdesign&logoColor=white)](https://m3.material.io/)

**Simple business software for Indian sellers.**

Mavo is a free, easy-to-use business app for running day-to-day operations from one place. It helps
Indian sellers, shop owners, traders, distributors, workshops, and service providers handle billing,
stock, customers/suppliers, payments, and business records without accounting jargon or complicated
setup.

This repository contains the native Android app built with Kotlin and Jetpack Compose.

## App screenshots

The eight primary app shots below show Mavo’s screens in the app. The separate moodboard is
intentionally not included.

| Home overview                                                                                                    | Create vouchers                                                                                                      |
|------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| <img src="docs/screenshots/Mavo_PlayStore_01_Home_Overview.svg" alt="Mavo home overview screenshot" width="280"> | <img src="docs/screenshots/Mavo_PlayStore_02_Create_Vouchers.svg" alt="Mavo create vouchers screenshot" width="280"> |

| Clean invoice                                                                                                    | Vouchers register                                                                                                        |
|------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------|
| <img src="docs/screenshots/Mavo_PlayStore_03_Clean_Invoice.svg" alt="Mavo clean invoice screenshot" width="280"> | <img src="docs/screenshots/Mavo_PlayStore_04_Vouchers_Register.svg" alt="Mavo vouchers register screenshot" width="280"> |

| Parties and ledgers                                                                                                      | Stock and products                                                                                                     |
|--------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| <img src="docs/screenshots/Mavo_PlayStore_05_Parties_Ledgers.svg" alt="Mavo parties and ledgers screenshot" width="280"> | <img src="docs/screenshots/Mavo_PlayStore_06_Stock_Products.svg" alt="Mavo stock and products screenshot" width="280"> |

| Business reports                                                                                                       | Settings and control                                                                                                       |
|------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------|
| <img src="docs/screenshots/Mavo_PlayStore_07_Business_Reports.svg" alt="Mavo business reports screenshot" width="280"> | <img src="docs/screenshots/Mavo_PlayStore_08_Settings_Control.svg" alt="Mavo settings and control screenshot" width="280"> |

## What is Mavo?

Mavo is a practical business companion for Indian sellers — not just an MSME ERP or GST invoicing
tool.

It is built for the real work businesses do every day:

- **Sell** products or services and create bills/invoices
- **Buy** goods and track purchases
- **Manage stock** so you know what is available, low, or out
- **Track parties** (customers/suppliers) and who owes what
- **Record payments** received and paid
- **See business health** through clear reports
- **Handle GST-ready billing** when needed, without forcing complexity on non-GST users

In plain language: Mavo helps you run your business with confidence, even if you have never used
accounting software before.

## Built for Indian sellers (not only one type of business)

Mavo is designed for Indian businesses of all shapes and sizes, including:

- **Retail shops & counters** — kirana, electronics, apparel, medical, hardware, and general stores
- **Wholesalers & distributors** — bulk orders, quotations, party balances, and delivery tracking
- **Manufacturers & workshops** — raw material inward, stock movement, and simple production-side
  tracking
- **Service businesses** — repairs, agencies, transport, contractors, and professionals who need
  clear bills and records
- **Small and growing businesses** — from a single-owner shop to a multi-counter operation

Whether you sell by piece, box, service, or order, Mavo adapts to how you work.

## How it works (by part)

### 1. Setup

- Add your business details (name, address, GST details if applicable).
- Choose the way your business works (retail, wholesale, manufacturing, services, etc.).
- Start with the basics: products/services, parties, and opening balances.

### 2. Billing & sales

- Create sales bills/invoices quickly with item, quantity, price, and tax (when needed).
- Supports multiple voucher/document types used in daily business (sale, sale return, quotation,
  delivery challan, orders, receipts, etc.).
- Print/share documents and keep a clear record of every transaction.

### 3. Purchase & stock

- Record purchases and inward goods.
- Stock updates automatically when transactions are posted.
- Track low/out-of-stock items, units, and product details in one place.

### 4. Parties & money

- Maintain customer and supplier details with running balances.
- Record money received and money paid.
- Keep track of dues, ledger entries, and party history without manual bookkeeping.

### 5. Reports & daily control

- View business summaries like sales/purchase activity, stock status, party balances, and key
  financial reports.
- Use reports to make decisions: what to reorder, who to follow up with, and how the business is
  doing.

### 6. Offline-first reliability

- Works fast on-device with local data storage.
- Built to be dependable for daily counter use, even when connectivity is not perfect.

## How it helps

- **Easy to learn:** plain words, simple screens, no accounting degree needed.
- **Saves time:** faster billing, less manual entry, fewer mistakes.
- **Keeps records organized:** bills, stock, parties, and payments stay connected.
- **Reduces daily confusion:** one place for business activity instead of scattered notebooks/apps.
- **Grows with the business:** useful for a small counter today and more complex workflows tomorrow.
- **Made for Indian workflows:** GST-ready billing, common voucher needs, and local business
  practices.

## How it is different

| Common option                        | What usually goes wrong                                               | How Mavo is different                                                                           |
|--------------------------------------|-----------------------------------------------------------------------|-------------------------------------------------------------------------------------------------|
| Heavy desktop accounting/ERP systems | Costly, complex, training-heavy, and intimidating for non-accountants | Simple, plain-language workflow built for quick daily use                                       |
| Mobile billing apps with paywalls    | Important features locked behind subscriptions or limits              | Focused on giving core business tools freely and practically                                    |
| Paper books/manual registers         | Easy to lose, hard to search, prone to calculation mistakes           | Digital, organized, searchable records with automatic calculations                              |
| Generic one-size tools               | Built for only one kind of shop or only invoicing                     | Supports selling, buying, stock, parties, payments, and reports across different business types |

No clutter. No confusing accounting terms. Just the tools Indian sellers need to run their business.

## What Mavo gives beyond basic GST invoicing

- Product/service management
- Inventory and stock tracking
- Customer/supplier (party) management
- Receipts, payments, and due tracking
- Quotations, orders, challans, returns, and other business documents
- Reports for sales, stock, and business overview
- Local, fast, offline-first Android experience
- A foundation for multi-device and cross-platform growth

## Tech (this Android app)

- **Language/UI:** Kotlin, Jetpack Compose, Material 3
- **Architecture:** MVVM + Repository, Coroutines/Flow
- **Storage:** Room (SQLite)
- **Device features:** CameraX / ML Kit (scanning/OCR), printing, background tasks

## Getting started (developers)

### Prerequisites

- Android Studio (recent version)
- JDK 17+
- Android device/emulator (API 24+)

### Build & run
```bash
git clone https://github.com/sourish-dutta-sugo/Mavo.git
cd Mavo
./gradlew assembleDebug
```

## Project docs

- Product: `docs/product/`
- Engineering: `docs/engineering/`
- Changes: `docs/changes/`

## License

This project is **source-available but restricted**. You may view the code in this repository, but
you may **not** copy, modify, redistribute, publish, sublicense, sell, or create derivative works
without prior written permission from the copyright holder.

See [LICENSE.md](./LICENSE.md) for full terms.
