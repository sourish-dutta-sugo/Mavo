# Mavo 2027 Roadmap

> Last updated: 2026-12-30

Production launch covers core accounting, GST documents, reports and
GSTR-1/3B/HSN-summary exports. The items below are deferred to the 2027
update cycle. Do not advertise them in the launch version.

## 2027 planned

### 1. E-invoicing (IRP)
- Mandatory for registered persons whose aggregate turnover exceeded
  Rs 5 crore in any previous financial year (Notification 13/2020 series,
  Rule 48(4) CGST Rules).
- Work: IRP/GSP API client, invoice signing payload (schema v1.1),
  IRN + Acknowledgement No. + QR code printed on Tax Invoice, credit/debit
  notes and Bill of Supply where applicable, cancellation within 24 hours,
  IMS/IRN status sync. Needs a GSP or NIC IRP sandbox decision first.

### 2. E-way bill
- Generation/cancellation/extension via the e-way bill portal API
  (Rule 138 CGST Rules; generally required above Rs 50,000, with prescribed
  exceptions and cases where the threshold is waived).
- Fields already reserved in the database (`ewayBillNo`); print block on
  Delivery Challan and Tax Invoice, validity alerts, vehicle update.

### 3. Job-work compliance
- Separate Material In / Material Out / Stock Journal voucher types
  (currently combined as Material In/Out).
- Job Work Order with challan serial tracking (Rule 45), consumption
  entry on Material In, quarterly **ITC-04** return data export for
  principal manufacturers and job workers.

### 4. RCM self-invoice and reverse-charge workflows
- Section 31(3)(a) CGST Act: a registered recipient must issue a
  **self-invoice** for supplies received from an unregistered supplier
  where tax is payable under reverse charge (RCM), and a payment voucher
  on payment. Also covers import of services and GTA/RCM categories.
- Work: self-invoice document type (mirrors Tax Invoice, buyer = self),
  RCM flag on Purchase, payment-voucher print, GSTR-3B RCM table split.

### 5. Compliance depth
- Digital Signature Certificate (DSC) signing of PDFs instead of a pasted
  signature image (Rule 46 signature requirement).
- Original/Duplicate/Triplicate copy marking on print (Rule 48) for all
  document types, not only Tax Invoice.
- POS invoice type, Memorandum and Reversing Journal types, payroll.
- Batch/serial-wise stock ledger and expiry alerts (batch/expiry/serial
  fields exist on products and voucher items, and godown-wise stock exists;
  full batch stock accounting pending).
- Credit-note declaration deadline enforcement in returns (30 Nov after
  the financial year or annual-return filing date, whichever comes first;
  Sec 34(2) proviso II).

### 6. Filing integrations
- Direct GSTR-1/GSTR-3B filing connectors (current exports are offline
  CSV/JSON for the GST portal offline tool).
- TDS/TCS registers, advance-receipt liability register improvements.

## Changelog discipline before 2027 release

- Re-verify GST rates (GST 2.0 slabs: 0/5/18/40, plus 1.5/3 precious
  metals) against the latest CBIC rate notifications.
- Re-verify HSN/SAC catalogs against the CBIC classification lists.
- Re-check e-invoice turnover threshold and schema version on the IRP
  portal before shipping.
