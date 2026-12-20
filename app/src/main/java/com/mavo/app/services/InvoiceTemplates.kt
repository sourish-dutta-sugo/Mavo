package com.mavo.app.services

import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DEFAULT_TERMS_AND_CONDITIONS
import com.mavo.app.data.Party
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.services.DocumentHtmlComponents.buildBusinessHeader
import com.mavo.app.services.DocumentHtmlComponents.buildPartySection
import com.mavo.app.services.DocumentHtmlComponents.buildTermsSection
import com.mavo.app.services.DocumentHtmlComponents.escapeHtml
import com.mavo.app.services.DocumentHtmlComponents.formatMoney
import com.mavo.app.services.DocumentHtmlComponents.formatQty
import com.mavo.app.services.DocumentHtmlComponents.toFileUrl
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Enum defining all document types supported by Mavo.
 * Each document type maps to a specific voucher type and has its own template.
 */
enum class DocumentType(
    val displayName: String,
    val prefix: String,
    val voucherType: String
) {
    // Outbound Documents (issued by my business)
    TAX_INVOICE("TAX INVOICE", "SAL", "SALE"),
    QUOTATION("QUOTATION", "QUO", "QUOTATION"),
    PRO_FORMA_INVOICE("PRO FORMA INVOICE", "PFI", "PROFORMA"),
    SALES_ORDER("SALES ORDER", "SOR", "SALES_ORDER"),
    DELIVERY_CHALLAN("DELIVERY CHALLAN", "DC", "DELIVERY_CHALLAN"),
    CREDIT_NOTE("CREDIT NOTE", "CRN", "CREDIT_NOTE"),

    // Inbound Documents (received from supplier) - Not implemented yet
    PURCHASE_INVOICE("PURCHASE INVOICE", "PUR", "PURCHASE"),
    PURCHASE_ORDER("PURCHASE ORDER", "POR", "PURCHASE_ORDER"),
    GOODS_RECEIPT_NOTE("GOODS RECEIPT NOTE", "GRN", "GOODS_RECEIPT_NOTE"),
    DEBIT_NOTE("DEBIT NOTE", "DBN", "DEBIT_NOTE"),
    PURCHASE_RETURN("PURCHASE RETURN", "PRN", "PURCHASE_RETURN"),
    SALES_RETURN("SALES RETURN", "SRN", "SALE_RETURN"),

    // Internal Documents - Not implemented yet
    RECEIPT("RECEIPT", "RCP", "RECEIPT"),
    PAYMENT("PAYMENT", "PMT", "PAYMENT"),
    JOURNAL("JOURNAL", "JNL", "JOURNAL"),
    MATERIAL_TRANSFER_NOTE("MATERIAL TRANSFER NOTE", "STK", "MATERIAL_NOTE"),
    REJECTION_NOTE("REJECTION NOTE", "REJ", "REJECTION_NOTE"),
    PETTY_CASH("PETTY CASH VOUCHER", "PCV", "PETTY_CASH"),
    INCOME("INCOME", "INC", "INCOME"),
    EXPENSE("EXPENSE", "EXP", "EXPENSE"),
    BILLS_RECEIVABLE("BILLS RECEIVABLE", "VCH", "BILLS_RECEIVABLE"),
    BILLS_PAYABLE("BILLS PAYABLE", "VCH", "BILLS_PAYABLE"),
    REQUEST_FOR_QUOTATION("REQUEST FOR QUOTATION", "RFQ", "INQUIRY");

    companion object {
        private val voucherTypeToDocumentType: Map<String, DocumentType> =
            entries.associateBy { it.voucherType }

        /**
         * Resolve a DocumentType from a voucher type string.
         * Falls back to TAX_INVOICE if the voucher type is not recognized.
         */
        fun fromVoucherType(voucherType: String): DocumentType {
            return voucherTypeToDocumentType[voucherType] ?: TAX_INVOICE
        }
    }
}

/**
 * Interface for document-specific generators.
 * Each document type (Tax Invoice, Quotation, etc.) implements this interface
 * to provide its own HTML template and file naming convention.
 */
interface DocumentGenerator {

    /**
     * The document type this generator handles.
     */
    val documentType: DocumentType

    /**
     * Generate HTML for the document.
     *
     * @param voucher The voucher data
     * @param items List of voucher items
     * @param business Business profile information
     * @param party Customer/supplier party information
     * @param extras Additional voucher render extras
     * @return Complete HTML string for the document
     */
    fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras = InvoiceGenerator.VoucherRenderExtras()
    ): String

    /**
     * Generate the export file name for the document.
     *
     * @param voucher The voucher data
     * @param financialYearCode The financial year code
     * @return File name without .pdf extension
     */
    fun getExportFileName(voucher: Voucher, financialYearCode: String): String {
        val sequence = voucher.voucherNo.substringAfterLast('/').padStart(5, '0')
        val yearCode = financialYearCode.replace("/", "-")
        return "${documentType.prefix}-$yearCode-$sequence"
    }

    /**
     * Get the display title for the document.
     *
     * @param voucher The voucher data
     * @param business Business profile information
     * @return The document title to display
     */
    fun getDocumentTitle(voucher: Voucher, business: BusinessProfile): String {
        return documentType.displayName
    }
}

/**
 * Shared HTML components for document templates.
 * These components are reused across different document types.
 */
object DocumentHtmlComponents {

    /**
     * Escape HTML special characters.
     */
    fun escapeHtml(value: String): String {
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    /**
     * Format a number as currency.
     */
    fun formatMoney(value: Double): String {
        // DecimalFormat is not thread-safe; create one per call. US symbols
        // keep the decimal point fixed regardless of device locale.
        return DecimalFormat(
            "#,##0.00",
            java.text.DecimalFormatSymbols(java.util.Locale.US)
        ).format(value)
    }

    /**
     * Format quantity with 3 decimal places.
     */
    fun formatQty(value: Double): String {
        return String.format(java.util.Locale.ENGLISH, "%.3f", value)
    }

    /**
     * Convert file path to file URL for WebView.
     */
    fun toFileUrl(path: String): String {
        return if (path.startsWith("/")) "file://$path" else "file:///$path"
    }

    /**
     * Build the business header box with optional logo.
     */
    fun buildBusinessHeader(
        business: BusinessProfile,
        showLogo: Boolean,
        inlineName: Boolean = false
    ): String {
        val detailsHtml = buildString {
            if (inlineName) {
                append(
                    "<div style='font-size:13px;font-weight:bold;margin-bottom:4px;'>${
                        escapeHtml(
                            business.businessName
                        )
                    }</div>"
                )
            } else {
                append("<div class='company-name'>${escapeHtml(business.businessName)}</div>")
            }
            if (business.address.isNotBlank()) {
                append("<div>${escapeHtml(business.address).replace("\n", "<br/>")}</div>")
            }
            if (business.city.isNotBlank() || business.pin.isNotBlank()) {
                append(
                    "<div>${escapeHtml(business.city)}${
                        if (business.pin.isNotBlank()) " - ${
                            escapeHtml(
                                business.pin
                            )
                        }" else ""
                    }</div>"
                )
            }
            if (business.gstin.isNotBlank()) {
                append("<div>GSTIN: ${escapeHtml(business.gstin)}</div>")
            }
        }

        return if (showLogo) {
            """
            <table class='seller-grid' style='border:1px solid #000;'>
              <tr>
                <td class='seller-logo' style='border-right:1px solid #000;padding:8px;'><img src='${
                toFileUrl(
                    business.logoPath!!
                )
            }'/></td>
                <td style='padding:8px;vertical-align:top;'>$detailsHtml</td>
              </tr>
            </table>
            """.trimIndent()
        } else {
            """
            <div style='border:1px solid #000;padding:8px;'>
              $detailsHtml
            </div>
            """.trimIndent()
        }
    }

    /**
     * Build the party block (To: / Consignee:).
     */
    fun buildPartySection(
        party: Party?,
        label: String = "To:",
        emptyText: String = "Cash / Walk-in Customer"
    ): String = buildString {
        append("<div style='margin-bottom:4px;'><strong>${escapeHtml(label)}</strong></div>")
        if (party != null) {
            append("<div><strong>${escapeHtml(party.name)}</strong></div>")
            if (party.address.isNotBlank()) {
                append("<div>${escapeHtml(party.address).replace("\n", "<br/>")}</div>")
            }
            if (party.city.isNotBlank() || party.pin.isNotBlank()) {
                append(
                    "<div>${escapeHtml(party.city)}${
                        if (party.pin.isNotBlank()) " - ${
                            escapeHtml(
                                party.pin
                            )
                        }" else ""
                    }</div>"
                )
            }
        } else {
            append("<div>$emptyText</div>")
        }
    }

    /**
     * Build the terms and conditions block.
     */
    fun buildTermsLines(rawTerms: String): String =
        rawTerms.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { index, line ->
                val prefix = if (line.first().isDigit()) "" else "${index + 1}. "
                "<span class='terms-line'>$prefix${escapeHtml(line)}</span>"
            }
            .joinToString("")

    fun buildTermsSection(rawTerms: String): String {
        if (rawTerms.isBlank()) return ""

        val termsLines = buildTermsLines(rawTerms)

        return """
        <div style='margin:16px 0;'>
          <strong>Terms & Conditions:</strong>
          <div style='margin-top:8px;'>
            $termsLines
          </div>
        </div>
        """.trimIndent()
    }

    /**
     * Base CSS shared by every generated A4 document. Document-specific rules
     * (title, tables, signatures) stay in each generator.
     */
    fun buildBaseStyles(): String = """
        * { margin:0; padding:0; box-sizing:border-box; }
        body { font-family:Arial,Helvetica,sans-serif; font-size:11px; color:#111; background:#fff; }
        @page { size: A4 portrait; margin: 10mm 12mm; }
        .page { width:100%; max-width:794px; margin:0 auto; padding:14px 18px; background:#fff; }
        .center { text-align:center; }
        .right { text-align:right; }
        .bold { font-weight:700; }
        .small-label { font-size:9px; color:#666; margin-bottom:4px; }
        .meta-value { font-size:11px; font-weight:700; margin-top:2px; }
        .section-body { line-height:1.45; font-size:11px; }
        .company-name { font-size:14px; font-weight:700; color:#000; display:block; margin-bottom:4px; }
        .buyer-name { font-size:12px; font-weight:700; margin-bottom:3px; }
        .seller-head { font-size:9px; color:#666; margin-bottom:6px; }
        .seller-grid { width:100%; border-collapse:collapse; table-layout:fixed; }
        .seller-grid td { border:none; padding:0; vertical-align:top; }
        .seller-logo { width:86px; padding-right:8px; }
        .seller-logo img { max-width:80px; max-height:80px; object-fit:contain; display:block; }
        .page-break { page-break-before:always; }
        .no-break-inside { page-break-inside:avoid; }
        .continuation-header { border-bottom:1px solid #000; padding:4px 0; margin-bottom:8px; font-size:10px; }
        .page-number { text-align:center; font-size:9px; color:#666; margin-top:8px; }
        @media print {
            body { -webkit-print-color-adjust:exact; }
            .page-break { page-break-before:always; }
            .no-break-inside { page-break-inside:avoid; }
        }
    """.trimIndent()

    /**
     * Build a continuation page header for multi-page documents.
     * Shows business name, document title, and document number.
     */
    fun buildContinuationHeader(
        businessName: String,
        documentTitle: String,
        documentNumber: String
    ): String {
        return """
        <div class='continuation-header'>
            <table style='width:100%;border-collapse:collapse;'>
                <tr>
                    <td style='border:none;padding:2px 0;width:40%;'><strong>${
            escapeHtml(
                businessName
            )
        }</strong></td>
                    <td style='border:none;padding:2px 0;width:30%;text-align:center;'>${
            escapeHtml(
                documentTitle
            )
        }</td>
                    <td style='border:none;padding:2px 0;width:30%;text-align:right;'>${
            escapeHtml(
                documentNumber
            )
        }</td>
                </tr>
            </table>
        </div>
        """.trimIndent()
    }

    /**
     * Build page number display.
     */
    fun buildPageNumber(currentPage: Int, totalPages: Int): String {
        return if (totalPages > 1) {
            "<div class='page-number'>Page $currentPage of $totalPages</div>"
        } else {
            ""
        }
    }
}

/**
 * Registry for document generators.
 * Provides access to the appropriate generator for each document type.
 */
object DocumentGeneratorRegistry {

    private val generators: Map<DocumentType, DocumentGenerator> = mapOf(
        // Outbound documents (implemented)
        DocumentType.TAX_INVOICE to TaxInvoiceGenerator(),
        DocumentType.QUOTATION to QuotationGenerator(),
        DocumentType.PRO_FORMA_INVOICE to ProFormaInvoiceGenerator(),
        DocumentType.SALES_ORDER to SalesOrderGenerator(),
        DocumentType.DELIVERY_CHALLAN to DeliveryChallanGenerator(),
        DocumentType.CREDIT_NOTE to CreditNoteGenerator()

        // Inbound documents - to be implemented later
        // DocumentType.PURCHASE_INVOICE to PurchaseInvoiceGenerator(),
        // DocumentType.PURCHASE_ORDER to PurchaseOrderGenerator(),
        // DocumentType.GOODS_RECEIPT_NOTE to GoodsReceiptNoteGenerator(),
        // DocumentType.DEBIT_NOTE to DebitNoteGenerator(),
        // DocumentType.PURCHASE_RETURN to PurchaseReturnGenerator(),
        // DocumentType.SALES_RETURN to SalesReturnGenerator(),

        // Internal documents - to be implemented later
        // DocumentType.RECEIPT to ReceiptGenerator(),
        // DocumentType.PAYMENT to PaymentGenerator(),
        // DocumentType.JOURNAL to JournalGenerator(),
        // DocumentType.MATERIAL_TRANSFER_NOTE to MaterialNoteGenerator(),
        // DocumentType.REJECTION_NOTE to RejectionNoteGenerator(),
        // DocumentType.PETTY_CASH to PettyCashGenerator(),
        // DocumentType.INCOME to IncomeGenerator(),
        // DocumentType.EXPENSE to ExpenseGenerator(),
        // DocumentType.BILLS_RECEIVABLE to BillsReceivableGenerator(),
        // DocumentType.BILLS_PAYABLE to BillsPayableGenerator(),
        // DocumentType.REQUEST_FOR_QUOTATION to InquiryGenerator()
    )

    /**
     * Get the generator for a specific document type.
     *
     * @param documentType The document type to get generator for
     * @return The DocumentGenerator for the specified type
     * @throws IllegalArgumentException if no generator is registered for the type
     */
    fun getGenerator(documentType: DocumentType): DocumentGenerator {
        return generators[documentType]
            ?: throw IllegalArgumentException("No generator registered for document type: $documentType")
    }

    /**
     * Check if a generator is registered for the given document type.
     */
    fun hasGenerator(documentType: DocumentType): Boolean {
        return generators.containsKey(documentType)
    }
}

/**
 * Generator for Credit Note documents.
 *
 * Reference design characteristics:
 * - Large "CREDIT NOTE" title at top in bordered box
 * - "Issued under Section 34 of CGST Act, 2017" subtitle
 * - Business header with logo and address
 * - Credit Note No. and Date on right side
 * - Original Tax Invoice No. and Date below
 * - Item table with: Reason for issuance, Description of Goods/Services, Original Taxable Value, Revised Taxable Value, Difference (CGST, SGST)
 * - Totals section with CGST, SGST, Total Credit
 * - Authorized Signature at bottom
 */
class CreditNoteGenerator : DocumentGenerator {

    override val documentType = DocumentType.CREDIT_NOTE

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String {
        val title = documentType.displayName
        val dateStr = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(voucher.date))
        val showLogo = business.showLogo && !business.logoPath.isNullOrBlank()
                && java.io.File(business.logoPath!!).exists()
        val showSignature = business.showSignature && !business.signaturePath.isNullOrBlank()
                && java.io.File(business.signaturePath!!).exists()

        // Calculate totals
        val totalTaxableAmount =
            items.sumOf { it.taxableAmount }.takeIf { it != 0.0 } ?: voucher.taxableAmount
        val totalCgst = items.sumOf { it.cgstAmount }.takeIf { it != 0.0 } ?: voucher.cgst
        val totalSgst = items.sumOf { it.sgstAmount }.takeIf { it != 0.0 } ?: voucher.sgst
        val totalIgst = items.sumOf { it.igstAmount }.takeIf { it != 0.0 } ?: voucher.igst
        val isInterstate = voucher.isIgst || totalIgst > 0.0
        val totalCredit = voucher.netAmount

        // Build item rows
        val itemRows = items.mapIndexed { _, item ->
            val taxColumns = if (isInterstate) {
                "<td class='right'>${formatMoney(item.igstAmount)}</td>"
            } else {
                "<td class='right'>${formatMoney(item.cgstAmount)}</td><td class='right'>${
                    formatMoney(
                        item.sgstAmount
                    )
                }</td>"
            }
            """
            <tbody class='no-break-inside'>
            <tr>
              <td>${escapeHtml(voucher.narration.ifBlank { "Sales Return" })}</td>
              <td>${escapeHtml(item.productName)}</td>
              <td class='right'>${formatMoney(item.taxableAmount)}</td>
              $taxColumns
            </tr>
            </tbody>
            """.trimIndent()
        }.joinToString("\n")

        // Build business header
        val businessHeaderHtml = buildBusinessHeader(business, showLogo)

        // Signature html
        val signatureHtml = if (showSignature) {
            "<img src='${toFileUrl(business.signaturePath!!)}' style='max-height:62px;max-width:180px;object-fit:contain;display:block;margin-left:auto;'/>"
        } else {
            "<div style='height:62px;'></div>"
        }

        // Get original invoice reference from extras
        val originalInvoiceRef =
            extras.referenceNo.ifBlank { extras.otherReferences.ifBlank { "" } }
        val originalInvoiceBlock = if (originalInvoiceRef.isNotBlank()) {
            """
            <table style='width:100%;border-collapse:collapse;margin:8px 0;'>
              <tr>
                <td style='border:none;padding:2px 0;'><strong>Original Tax Invoice No.:</strong> ${
                escapeHtml(
                    originalInvoiceRef
                )
            }</td>
              </tr>
            </table>
            """.trimIndent()
        } else ""

        val itemTaxHeaders = if (isInterstate) {
            "<th style='width:18%;'>IGST</th>"
        } else {
            "<th style='width:12%;'>CGST</th><th style='width:12%;'>SGST</th>"
        }
        val itemTotalTaxCells = if (isInterstate) {
            "<td style='border:1px solid #000;padding:4px 8px;text-align:right;'>${
                formatMoney(
                    totalIgst
                )
            }</td>"
        } else {
            "<td style='border:1px solid #000;padding:4px 8px;text-align:right;'>${
                formatMoney(
                    totalCgst
                )
            }</td>" +
                    "<td style='border:1px solid #000;padding:4px 8px;text-align:right;'>${
                        formatMoney(
                            totalSgst
                        )
                    }</td>"
        }
        val summaryTaxRows = if (isInterstate) {
            """
              <tr>
                <td style='border:none;padding:4px 8px;text-align:right;'><strong>IGST</strong></td>
                <td style='border:none;padding:4px 8px;text-align:right;'>${formatMoney(totalIgst)}</td>
              </tr>
            """.trimIndent()
        } else {
            """
              <tr>
                <td style='border:none;padding:4px 8px;text-align:right;'><strong>CGST</strong></td>
                <td style='border:none;padding:4px 8px;text-align:right;'>${formatMoney(totalCgst)}</td>
              </tr>
              <tr>
                <td style='border:none;padding:4px 8px;text-align:right;'><strong>SGST</strong></td>
                <td style='border:none;padding:4px 8px;text-align:right;'>${formatMoney(totalSgst)}</td>
              </tr>
            """.trimIndent()
        }
        val roundOffRow = if (voucher.roundOff != 0.0) {
            """
              <tr>
                <td style='border:none;padding:4px 8px;text-align:right;'><strong>Round Off</strong></td>
                <td style='border:none;padding:4px 8px;text-align:right;'>${formatMoney(voucher.roundOff)}</td>
              </tr>
            """.trimIndent()
        } else ""

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset='UTF-8'/>
          <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
          <style>
            ${DocumentHtmlComponents.buildBaseStyles()}
            table { width:100%; border-collapse:collapse; }
            td, th { border:1px solid #000; padding:6px 8px; vertical-align:top; word-wrap:break-word; overflow-wrap:break-word; }
            .title { text-align:center; font-size:18px; font-weight:700; letter-spacing:0.5px; padding:8px 0; border:2px solid #000; margin-bottom:4px; }
            .subtitle { text-align:center; font-size:10px; margin-bottom:8px; }
            .items-header th { background:#f1f3f5; font-size:10px; font-weight:700; text-align:center; border:1px solid #000; }
            .totals-table { width:50%; margin-left:auto; }
            .totals-table td { padding:4px 8px; }
            .signature { margin-top:40px; text-align:right; }
          </style>
        </head>
        <body>
          <div class='page'>
            <div class='title'>$title</div>
            <div class='subtitle'>Issued under Section 34 of CGST Act, 2017</div>
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr>
                <td style='width:50%;border:none;vertical-align:top;'>
                  $businessHeaderHtml
                </td>
                <td style='width:50%;border:none;vertical-align:top;'>
                  <table style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Credit Note No.</strong></td>
                      <td style='border:none;padding:2px 0;'>: ${escapeHtml(voucher.voucherNo)}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Date</strong></td>
                      <td style='border:none;padding:2px 0;'>: ${escapeHtml(dateStr)}</td>
                    </tr>
                  </table>
                </td>
              </tr>
            </table>
            
            $originalInvoiceBlock
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr class='items-header'>
                <th style='width:24%;'>Reason for issuance</th>
                <th style='width:34%; text-align:left;'>Description of Goods/Services</th>
                <th style='width:18%;'>Taxable Value</th>
                $itemTaxHeaders
              </tr>
              $itemRows
            </table>
            
            <table class='totals-table' style='margin:12px 0;'>
              <tr>
                <td style='border:1px solid #000;padding:4px 8px;text-align:right;'><strong>Total</strong></td>
                <td style='border:1px solid #000;padding:4px 8px;text-align:right;'>${
            formatMoney(
                totalTaxableAmount
            )
        }</td>
                $itemTotalTaxCells
              </tr>
            </table>
            
            <table class='totals-table' style='margin:12px 0;'>
              <tr>
                <td style='border:none;padding:4px 8px;text-align:right;'><strong>Taxable Value</strong></td>
                <td style='border:none;padding:4px 8px;text-align:right;'>${
            formatMoney(
                totalTaxableAmount
            )
        }</td>
              </tr>
              $summaryTaxRows
              $roundOffRow
              <tr>
                <td style='border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'><strong>Total Credit</strong></td>
                <td style='border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'>${
            formatMoney(
                totalCredit
            )
        }</td>
              </tr>
            </table>
            
            <div class='signature'>
              <div class='sig-line'></div>
              <div style='margin-top:4px;'>Authorized Signature</div>
              $signatureHtml
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

}

/**
 * Generator for Delivery Challan documents.
 *
 * Reference design characteristics:
 * - Large "DELIVERY CHALLAN" title at top in bordered box
 * - Business header with logo and address
 * - "DELIVERY CHALLAN" subtitle
 * - "Issued under Rule 55 of CGST Rules, 2017"
 * - "THIS IS NOT A TAX INVOICE" notice
 * - Challan No., Date, Consignee, Vehicle No., GSTIN, Place of Supply
 * - Item table with: Description of Goods, HSN Code, Quantity, UOM
 * - Purpose of Supply checkboxes (Sale, Job Work, Own Use, etc.)
 * - Consignor Signature and Received in good condition by Signature sections
 */
class DeliveryChallanGenerator : DocumentGenerator {

    override val documentType = DocumentType.DELIVERY_CHALLAN

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String {
        val title = documentType.displayName
        val dateStr = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(voucher.date))
        val showLogo = business.showLogo && !business.logoPath.isNullOrBlank()
                && java.io.File(business.logoPath!!).exists()
        val showSignature = business.showSignature && !business.signaturePath.isNullOrBlank()
                && java.io.File(business.signaturePath!!).exists()

        // Build item rows
        val itemRows = items.mapIndexed { index, item ->
            """
            <tbody class='no-break-inside'>
            <tr>
              <td>${escapeHtml(item.productName)}</td>
              <td class='center'>${escapeHtml(item.hsnCode)}</td>
              <td class='center'>${formatQty(item.qty)}</td>
              <td class='center'>${escapeHtml(item.unit)}</td>
            </tr>
            </tbody>
            """.trimIndent()
        }.joinToString("\n")

        // Build business header
        val businessHeaderHtml = buildBusinessHeader(business, showLogo, inlineName = true)

        // Build consignee section
        val consigneeHtml = buildPartySection(party, label = "Consignee:", emptyText = "N/A")

        // Signature html
        val signatureHtml = if (showSignature) {
            "<img src='${toFileUrl(business.signaturePath!!)}' style='max-height:62px;max-width:180px;object-fit:contain;display:block;margin-left:auto;'/>"
        } else {
            "<div style='height:62px;'></div>"
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset='UTF-8'/>
          <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
          <style>
            ${DocumentHtmlComponents.buildBaseStyles()}
            table { width:100%; border-collapse:collapse; }
            td, th { border:1px solid #000; padding:6px 8px; vertical-align:top; word-wrap:break-word; overflow-wrap:break-word; }
            .title { text-align:center; font-size:18px; font-weight:700; letter-spacing:0.5px; padding:8px 0; border:2px solid #000; margin-bottom:8px; }
            .subtitle { text-align:center; font-size:12px; font-weight:700; margin-bottom:4px; }
            .notice { text-align:center; font-size:11px; font-weight:bold; text-decoration:underline; margin:8px 0; }
            .items-header th { background:#f1f3f5; font-size:10px; font-weight:700; text-align:center; border:1px solid #000; }
            .purpose-section { margin:12px 0; }
            .purpose-label { font-weight:bold; margin-bottom:6px; }
            .checkbox-group { display:flex; gap:16px; flex-wrap:wrap; }
            .checkbox-item { display:flex; align-items:center; gap:4px; }
            .checkbox { width:12px; height:12px; border:1px solid #000; display:inline-block; }
            .signature-section { display:flex; justify-content:space-between; margin-top:40px; }
            .consignor-sig { text-align:left; }
            .receiver-sig { text-align:right; }
            .sig-line { border-top:1px solid #000; width:200px; display:inline-block; margin-top:60px; }
          </style>
        </head>
        <body>
          <div class='page'>
            <div class='title'>$title</div>
            $businessHeaderHtml
            
            <div class='subtitle'>$title</div>
            <div style='text-align:center;font-size:10px;margin-bottom:8px;'>Issued under Rule 55 of CGST Rules, 2017</div>
            <div class='notice'>THIS IS NOT A TAX INVOICE</div>
            
            <table style='width:100%;border-collapse:collapse;margin:8px 0;'>
              <tr>
                <td style='width:50%;border:none;vertical-align:top;'>
                  <table style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td style='border:none;padding:2px 0;width:100px;'><strong>Challan No.:</strong></td>
                      <td style='border:none;padding:2px 0;'>${escapeHtml(voucher.voucherNo)}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Consignee:</strong></td>
                      <td style='border:none;padding:2px 0;'>${escapeHtml(party?.name ?: "N/A")}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>GSTIN :</strong></td>
                      <td style='border:none;padding:2px 0;'>${
            escapeHtml(
                party?.gstin.orEmpty().ifBlank { "-" })
        }</td>
                    </tr>
                  </table>
                </td>
                <td style='width:50%;border:none;vertical-align:top;'>
                  <table style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td style='border:none;padding:2px 0;width:100px;'><strong>Date:</strong></td>
                      <td style='border:none;padding:2px 0;'>${escapeHtml(dateStr)}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Vehicle No.:</strong></td>
                      <td style='border:none;padding:2px 0;'>${escapeHtml(voucher.vehicleNo.ifBlank { "-" })}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Place of Supply:</strong></td>
                      <td style='border:none;padding:2px 0;'>${escapeHtml(party?.state?.ifBlank { business.state } ?: business.state)}</td>
                    </tr>
                  </table>
                </td>
              </tr>
            </table>
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr class='items-header'>
                <th style='width:40%; text-align:left;'>Description of Goods</th>
                <th style='width:20%;'>HSN Code</th>
                <th style='width:20%;'>Quantity</th>
                <th style='width:20%;'>UOM</th>
              </tr>
              $itemRows
            </table>
            
            <div class='purpose-section'>
              <div class='purpose-label'>Purpose of Supply:</div>
              <div class='checkbox-group'>
                <div class='checkbox-item'><span class='checkbox'></span> Sale</div>
                <div class='checkbox-item'><span class='checkbox'></span> Job Work</div>
                <div class='checkbox-item'><span class='checkbox'></span> Own Use</div>
                <div class='checkbox-item'><span class='checkbox'></span> Others</div>
              </div>
            </div>
            
            <div class='signature-section'>
              <div class='consignor-sig'>
                <div class='sig-line'></div>
                <div style='margin-top:4px;'>Consignor Signature</div>
                $signatureHtml
              </div>
              <div class='receiver-sig'>
                <div>Received in good condition by</div>
                <div class='sig-line'></div>
                <div style='margin-top:4px;'>Signature and stamp</div>
              </div>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

}

/**
 * Generator for Pro Forma Invoice documents.
 *
 * Reference design characteristics (bordered title, business header, items table,
 * terms, signature) are shared with [QuotationGenerator] via [quotationFamilyHtml];
 * "THIS IS NOT A TAX INVOICE" notice box (no Valid Until row).
 */
class ProFormaInvoiceGenerator : DocumentGenerator {

    override val documentType = DocumentType.PRO_FORMA_INVOICE

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String = quotationFamilyHtml(
        voucher = voucher,
        items = items,
        business = business,
        party = party,
        title = documentType.displayName,
        taxLabelPrefix = "Estimated ",
        noticeHtml = "<div class='notice'>THIS IS NOT A TAX INVOICE. For advance payment only.</div>",
        validUntil = null
    )
}

/**
 * Generator for Quotation documents.
 *
 * Reference design characteristics:
 * - Large "QUOTATION" title at top in bordered box
 * - Business header with logo and address
 * - To: (customer details) on left
 * - Date, Quotation Number, Valid Until on right
 * - Item table with: No., Item Description, Qty, Unit Price, Total
 * - Sub-Total, CGST, SGST, Grand Total
 * - Terms & Conditions section
 * - Authorized Signature at bottom right
 */
class QuotationGenerator : DocumentGenerator {

    override val documentType = DocumentType.QUOTATION

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String = quotationFamilyHtml(
        voucher = voucher,
        items = items,
        business = business,
        party = party,
        title = documentType.displayName,
        taxLabelPrefix = "",
        noticeHtml = "",
        validUntil = extras.creditDueDate
    )
}

/**
 * Shared body for the Quotation / Pro Forma Invoice family: same layout, with
 * per-document title, tax labels, optional notice box and Valid-Until row.
 *
 * `taxLabelPrefix` ("Estimated ") is prepended to CGST/IGST labels;
 * `validUntil` blank renders "-" but null removes the row.
 */
internal fun quotationFamilyHtml(
    voucher: Voucher,
    items: List<VoucherItem>,
    business: BusinessProfile,
    party: Party?,
    title: String,
    taxLabelPrefix: String,
    noticeHtml: String,
    validUntil: String?
): String {
    val dateStr = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(voucher.date))
    val showLogo = business.showLogo && !business.logoPath.isNullOrBlank()
            && java.io.File(business.logoPath!!).exists()
    val showSignature = business.showSignature && !business.signaturePath.isNullOrBlank()
            && java.io.File(business.signaturePath!!).exists()

    // Calculate totals
    val totalTaxableAmount = items.sumOf { it.taxableAmount }
    val totalCgst = items.sumOf { it.cgstAmount }
    val totalSgst = items.sumOf { it.sgstAmount }
    val totalIgst = items.sumOf { it.igstAmount }
    val grandTotal = totalTaxableAmount + totalCgst + totalSgst + totalIgst

    // Build item rows
    val itemRows = items.mapIndexed { index, item ->
        val total = item.taxableAmount + item.cgstAmount + item.sgstAmount + item.igstAmount
        """
        <tbody class='no-break-inside'>
        <tr>
          <td class='center'>${index + 1}</td>
          <td>${escapeHtml(item.productName)}</td>
          <td class='center'>${formatQty(item.qty)}</td>
          <td class='right'>${formatMoney(item.rate)}</td>
          <td class='right'>${formatMoney(total)}</td>
        </tr>
        </tbody>
        """.trimIndent()
    }.joinToString("\n")

    // Build business header
    val businessHeaderHtml = buildBusinessHeader(business, showLogo)

    // Build party section
    val partyHtml = buildPartySection(party)

    // Build terms section
    val termsHtml = buildTermsSection(business.termsAndConditions)

    // Signature html
    val signatureHtml = if (showSignature) {
        "<img src='${toFileUrl(business.signaturePath!!)}' style='max-height:62px;max-width:180px;object-fit:contain;display:block;margin-left:auto;'/>"
    } else {
        "<div style='height:62px;'></div>"
    }

    val validUntilRow = validUntil?.let {
        """
            <tr>
              <td style='border:none;padding:2px 0;'><strong>Valid Until</strong></td>
              <td style='border:none;padding:2px 0;'>: ${escapeHtml(it.ifBlank { "-" })}</td>
            </tr>
        """.trimIndent()
    } ?: ""

    return """
    <!DOCTYPE html>
    <html>
    <head>
      <meta charset='UTF-8'/>
      <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
      <style>
        ${DocumentHtmlComponents.buildBaseStyles()}
        table { width:100%; border-collapse:collapse; }
        td, th { border:1px solid #000; padding:6px 8px; vertical-align:top; word-wrap:break-word; overflow-wrap:break-word; }
        .title { text-align:center; font-size:18px; font-weight:700; letter-spacing:0.5px; padding:8px 0; border:2px solid #000; margin-bottom:12px; }
        .notice { text-align:center; font-size:11px; font-weight:bold; color:#000; margin:8px 0; padding:4px; border:1px solid #000; }
        .items-header th { background:#f1f3f5; font-size:10px; font-weight:700; text-align:center; border:1px solid #000; }
        .terms-line { display:block; line-height:1.5; font-size:10px; }
        .signature { margin-top:40px; text-align:right; }
        .signature-line { border-top:1px solid #000; width:200px; display:inline-block; margin-top:60px; }
      </style>
    </head>
    <body>
      <div class='page'>
        <div class='title'>$title</div>
        $businessHeaderHtml

        <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
          <tr>
            <td style='width:50%;border:none;vertical-align:top;'>
              $partyHtml
            </td>
            <td style='width:50%;border:none;vertical-align:top;'>
              <table style='width:100%;border-collapse:collapse;'>
                <tr>
                  <td style='border:none;padding:2px 0;'><strong>Date</strong></td>
                  <td style='border:none;padding:2px 0;'>: ${escapeHtml(dateStr)}</td>
                </tr>
                <tr>
                  <td style='border:none;padding:2px 0;'><strong>Quotation Number</strong></td>
                  <td style='border:none;padding:2px 0;'>: ${escapeHtml(voucher.voucherNo)}</td>
                </tr>
                $validUntilRow
              </table>
            </td>
          </tr>
        </table>

        $noticeHtml
        <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
          <tr class='items-header'>
            <th style='width:6%;'>No.</th>
            <th style='width:40%; text-align:left;'>Item Description</th>
            <th style='width:14%;'>Qty</th>
            <th style='width:18%;'>Unit Price</th>
            <th style='width:22%;'>Total</th>
          </tr>
          $itemRows
        </table>

        <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
          <tr>
            <td style='width:60%;border:none;'></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'><strong>Sub-Total</strong></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${
        formatMoney(
            totalTaxableAmount
        )
    }</td>
          </tr>
          ${
        if (totalCgst > 0) """
          <tr>
            <td style='border:none;'></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${taxLabelPrefix}CGST</td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${
            formatMoney(
                totalCgst
            )
        }</td>
          </tr>
          """ else ""
    }
          ${
        if (totalSgst > 0) """
          <tr>
            <td style='border:none;'></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${taxLabelPrefix}SGST</td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${
            formatMoney(
                totalSgst
            )
        }</td>
          </tr>
          """ else ""
    }
          ${
        if (totalIgst > 0) """
          <tr>
            <td style='border:none;'></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${taxLabelPrefix}IGST</td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;'>${
            formatMoney(
                totalIgst
            )
        }</td>
          </tr>
          """ else ""
    }
          <tr>
            <td style='border:none;'></td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'>Grand Total</td>
            <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'>${
        formatMoney(
            grandTotal
        )
    }</td>
          </tr>
        </table>

        $termsHtml

        <div class='signature'>
          <div>Authorized Signature</div>
          $signatureHtml
        </div>
      </div>
    </body>
    </html>
    """.trimIndent()
}

/**
 * Generator for Sales Order documents.
 *
 * Reference design characteristics:
 * - Large "SALES ORDER" title at top in bordered box
 * - Business header with logo and address
 * - To: (customer details) on left
 * - Order Number, Date, Customer PO Number on right
 * - "Confirm this order your order." text
 * - Item table with: No., Item Description, Qty, Ordered, Total
 * - Sub-Total at bottom
 * - "To accept this signature's order." text
 * - Buyer signature line on left
 * - Authorized Signature (Business Name) at bottom right
 */
class SalesOrderGenerator : DocumentGenerator {

    override val documentType = DocumentType.SALES_ORDER

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String {
        val title = documentType.displayName
        val dateStr = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(voucher.date))
        val showLogo = business.showLogo && !business.logoPath.isNullOrBlank()
                && java.io.File(business.logoPath!!).exists()

        // Calculate totals
        val grandTotal = items.sumOf { it.totalAmount }

        // Build item rows
        val itemRows = items.mapIndexed { index, item ->
            """
            <tbody class='no-break-inside'>
            <tr>
              <td class='center'>${index + 1}</td>
              <td>${escapeHtml(item.productName)}</td>
              <td class='center'>${formatQty(item.qty)}</td>
              <td class='right'>${formatMoney(item.rate)}</td>
              <td class='right'>${formatMoney(item.totalAmount)}</td>
            </tr>
            </tbody>
            """.trimIndent()
        }.joinToString("\n")

        // Build business header
        val businessHeaderHtml = buildBusinessHeader(business, showLogo)

        // Build party section
        val partyHtml = buildPartySection(party)

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset='UTF-8'/>
          <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
          <style>
            ${DocumentHtmlComponents.buildBaseStyles()}
            table { width:100%; border-collapse:collapse; }
            td, th { border:1px solid #000; padding:6px 8px; vertical-align:top; word-wrap:break-word; overflow-wrap:break-word; }
            .title { text-align:center; font-size:18px; font-weight:700; letter-spacing:0.5px; padding:8px 0; border:2px solid #000; margin-bottom:12px; }
            .items-header th { background:#f1f3f5; font-size:10px; font-weight:700; text-align:center; border:1px solid #000; }
            .confirm-text { font-size:11px; font-weight:bold; margin:12px 0; }
            .accept-text { font-size:11px; margin:12px 0; }
            .signature-section { display:flex; justify-content:space-between; margin-top:60px; }
            .buyer-sig { text-align:left; }
            .seller-sig { text-align:right; }
            .sig-line { border-top:1px solid #000; width:200px; display:inline-block; margin-top:60px; }
          </style>
        </head>
        <body>
          <div class='page'>
            <div class='title'>$title</div>
            $businessHeaderHtml
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr>
                <td style='width:50%;border:none;vertical-align:top;'>
                  $partyHtml
                </td>
                <td style='width:50%;border:none;vertical-align:top;'>
                  <table style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Order Number</strong></td>
                      <td style='border:none;padding:2px 0;'>: ${escapeHtml(voucher.voucherNo)}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Date</strong></td>
                      <td style='border:none;padding:2px 0;'>: ${escapeHtml(dateStr)}</td>
                    </tr>
                    <tr>
                      <td style='border:none;padding:2px 0;'><strong>Customer PO Number</strong></td>
                      <td style='border:none;padding:2px 0;'>: ${escapeHtml(extras.referenceNo.ifBlank { "-" })}</td>
                    </tr>
                  </table>
                </td>
              </tr>
            </table>
            
            <div class='confirm-text'>Confirm this order your order.</div>
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr class='items-header'>
                <th style='width:6%;'>No.</th>
                <th style='width:40%; text-align:left;'>Item Description</th>
                <th style='width:14%;'>Qty</th>
                <th style='width:18%;'>Rate</th>
                <th style='width:22%;'>Total</th>
              </tr>
              $itemRows
            </table>
            
            <table style='width:100%;border-collapse:collapse;margin:12px 0;'>
              <tr>
                <td style='width:60%;border:none;'></td>
                <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'>Sub-Total</td>
                <td style='width:20%;border:1px solid #000;padding:4px 8px;text-align:right;font-weight:bold;'>${
            formatMoney(
                grandTotal
            )
        }</td>
              </tr>
            </table>
            
            <div class='accept-text'>To accept this signature's order.</div>
            
            <div class='signature-section'>
              <div class='buyer-sig'>
                <div class='sig-line'></div>
                <div style='margin-top:4px;'>Buyer</div>
              </div>
              <div class='seller-sig'>
                <div style='margin-bottom:4px;'>Authorized Signature</div>
                <div style='font-weight:bold;'>( ${escapeHtml(business.businessName)} )</div>
              </div>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

}

/**
 * Generator for Tax Invoice / Sales Invoice documents.
 *
 * Reference design characteristics:
 * - Large "TAX INVOICE" or "SALES INVOICE" title at top
 * - Business header with logo and address in bordered box
 * - Seller and Buyer information blocks
 * - Invoice number and date
 * - Item table with full details (Description, HSN, Qty, Unit, Rate, Taxable Amount)
 * - GST breakup table (CGST/SGST or IGST)
 * - Amount in words
 * - Balance snapshot for credit/part payment
 * - Bank details for payment
 * - Terms and conditions
 * - Authorized signature with optional signature image
 */
class TaxInvoiceGenerator : DocumentGenerator {

    override val documentType = DocumentType.TAX_INVOICE

    override fun getDocumentTitle(voucher: Voucher, business: BusinessProfile): String {
        return if (business.gstin.isNotBlank()) "TAX INVOICE" else "INVOICE"
    }

    override fun generateHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String {
        val title = getDocumentTitle(voucher, business)
        val isIntrastate = !voucher.isIgst
        val showLogo = business.showLogo && !business.logoPath.isNullOrBlank()
                && java.io.File(business.logoPath!!).exists()
        val showSignature = business.showSignature && !business.signaturePath.isNullOrBlank()
                && java.io.File(business.signaturePath!!).exists()

        val dateStr = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH).format(Date(voucher.date))

        // Calculate totals
        val totalQuantity = items.sumOf { it.qty }
        val totalTaxAmount = voucher.cgst + voucher.sgst + voucher.igst

        // Build item rows
        val itemRows = items.mapIndexed { index, item ->
            """
            <tbody class='no-break-inside'>
            <tr>
              <td class='center num'>${index + 1}</td>
              <td>${escapeHtml(item.productName)}</td>
              <td class='center num'>${escapeHtml(item.hsnCode)}</td>
              <td class='center num'>${formatQty(item.qty)}</td>
              <td class='center'>${escapeHtml(item.unit)}</td>
              <td class='right num'>${formatMoney(item.rate)}</td>
              <td class='right num'>${formatMoney(item.taxableAmount)}</td>
            </tr>
            </tbody>
            """.trimIndent()
        }.joinToString("\n")

        // Build GST rows
        val gstRows = buildString {
            if (voucher.cgst > 0.0 && isIntrastate) {
                append(
                    "<tr><td></td><td></td><td></td><td></td><td></td><td class='right bold'>CGST</td><td class='right num'>${
                        formatMoney(
                            voucher.cgst
                        )
                    }</td></tr>"
                )
            }
            if (voucher.sgst > 0.0 && isIntrastate) {
                append(
                    "<tr><td></td><td></td><td></td><td></td><td></td><td class='right bold'>SGST</td><td class='right num'>${
                        formatMoney(
                            voucher.sgst
                        )
                    }</td></tr>"
                )
            }
            if (voucher.igst > 0.0 && !isIntrastate) {
                append(
                    "<tr><td></td><td></td><td></td><td></td><td></td><td class='right bold'>IGST</td><td class='right num'>${
                        formatMoney(
                            voucher.igst
                        )
                    }</td></tr>"
                )
            }
        }

        // Build tax summary table
        val taxSummaryHtml = buildTaxSummaryHtml(items, voucher, isIntrastate)

        // Build balance snapshot
        val balanceHtml = buildBalanceSnapshotHtml(voucher, extras)

        // Build seller block
        val sellerHtml = buildSellerBlock(business, showLogo)

        // Build buyer block
        val buyerHtml = buildBuyerBlock(party, business)

        // Build transport details
        val transportHtml = buildTransportDetails(voucher, business)

        // Build declaration/terms
        val declarationHtml = DocumentHtmlComponents.buildTermsLines(
            business.termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS }
        )

        // Signature html
        val signatureHtml = if (showSignature) {
            "<img src='${toFileUrl(business.signaturePath!!)}' style='max-height:62px;max-width:180px;object-fit:contain;display:block;margin-left:auto;'/>"
        } else {
            "<div style='height:62px;'></div>"
        }

        // Amount in words
        val amountInWords = InvoiceGenerator.amountInWords(voucher.netAmount)
        val taxAmountInWords = InvoiceGenerator.amountInWords(totalTaxAmount)

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset='UTF-8'/>
          <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
          <style>
            ${DocumentHtmlComponents.buildBaseStyles()}
            table { width:100%; border-collapse:collapse; table-layout:fixed; }
            td, th { border:1px solid #000; padding:5px 6px; vertical-align:top; word-wrap:break-word; overflow-wrap:break-word; }
            .title { text-align:center; font-size:16px; font-weight:700; letter-spacing:0.5px; padding:4px 0 12px 0; }
            .num { white-space:nowrap; font-size:10px; }
            .meta-subtext { font-size:9px; color:#444; margin-top:3px; line-height:1.35; }
            .items-header th { background:#f1f3f5; font-size:10px; font-weight:700; text-align:center; }
            .amount-words .value { display:block; font-size:11px; font-weight:700; margin-top:4px; line-height:1.45; }
            .snapshot-table td, .gst-table td, .gst-table th, .meta-table td, .meta-table th { font-size:10px; line-height:1.25; }
            .snapshot-table .grand { background:#f1f3f5; font-weight:700; }
            .snapshot-table .heading { background:#f8f9fa; font-weight:700; }
            .gst-table th { background:#e9ecef; font-size:10px; font-weight:700; text-align:center; }
            .meta-table { width:100%; border-collapse:collapse; table-layout:fixed; }
            .meta-table td, .meta-table th { border:1px solid #000; padding:6px 8px; vertical-align:top; }
            .meta-table .wrap-cell { word-wrap:break-word; overflow-wrap:break-word; }
            .terms-line { display:block; line-height:1.5; }
            .signatory { vertical-align:bottom; text-align:right; min-height:80px; }
            .signatory .for-line { font-size:11px; font-weight:700; margin-bottom:22px; }
            .summary-wrap { padding:0; }
            .summary-wrap > table { width:100%; border-collapse:collapse; table-layout:fixed; }
          </style>
        </head>
        <body>
          <div class='page'>
            <div class='title'>$title</div>
            <table>
              <tr>
                <td style='width:58%;'><div class='section-body'>$sellerHtml</div></td>
                <td style='width:42%; padding:0;'>
                  <table class='meta-table' style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td><div class='small-label'>Invoice No.</div><div class='meta-value'>${
            escapeHtml(
                voucher.voucherNo
            )
        }</div></td>
                      <td><div class='small-label'>Dated</div><div class='meta-value'>${
            escapeHtml(
                dateStr
            )
        }</div></td>
                    </tr>
                    <tr>
                      <td><div class='small-label'>Mode / Terms of Payment</div><div class='meta-value'>${
            escapeHtml(
                voucher.paymentMode
            )
        }</div></td>
                      <td><div class='small-label'>Due Date</div><div class='meta-value'>${
            escapeHtml(
                formatDueDateText(extras.creditDueDate).ifBlank { "-" }
            )
        }</div></td>
                    </tr>
                    <tr>
                      <td class='wrap-cell'><div class='small-label'>Reference No. &amp; Date</div><div class='meta-value'>${
            escapeHtml(
                extras.referenceNo.ifBlank { "-" })
        }</div></td>
                      <td class='wrap-cell'><div class='small-label'>Other References</div><div class='meta-value'>${
            escapeHtml(
                extras.otherReferences.ifBlank { "-" })
        }</div></td>
                    </tr>
                  </table>
                </td>
              </tr>
              <tr>
                <td style='width:58%;'><div class='section-body'>$buyerHtml</div></td>
                <td style='width:42%; padding:6px 8px;'><div class='section-body'>$transportHtml</div></td>
              </tr>
            </table>
            <table>
              <tr class='items-header'>
                <th style='width:4%;'>Sl No.</th>
                <th style='width:30%; text-align:left;'>Description of Goods</th>
                <th style='width:8%;'>HSN/SAC</th>
                <th style='width:10%;'>Quantity</th>
                <th style='width:6%;'>Unit</th>
                <th style='width:8%;'>Rate</th>
                <th style='width:14%;'>Taxable Amount</th>
              </tr>
              $itemRows
              $gstRows
            </table>
            <div class='no-break-inside'>
            <table style='width:100%;border-collapse:collapse;margin-top:0;'>
              <tr>
                <td style='width:50%;border:1px solid #000;padding:5px 6px;vertical-align:top;' class='amount-words'>
                  <div class='small-label'>Amount Chargeable (in words)</div>
                  <span class='value'>${escapeHtml(amountInWords)}</span>
                </td>
                <td style='width:50%;border:1px solid #000;padding:0;vertical-align:top;' class='summary-wrap'>
                  ${buildChargeSummaryHtml(voucher, totalQuantity)}
                </td>
              </tr>
            </table>
            $taxSummaryHtml
            <table style='width:100%;border-collapse:collapse;margin-top:0;'>
              <tr>
                <td style='width:50%;border:1px solid #000;padding:5px 6px;vertical-align:top;' class='amount-words'>
                  <div class='small-label'>Tax Amount (in words)</div>
                  <span class='value'>${escapeHtml(taxAmountInWords)}</span>
                </td>
                <td style='width:50%;border:1px solid #000;padding:0;vertical-align:top;' class='summary-wrap'>
                  $balanceHtml
                </td>
              </tr>
            </table>
            </div>
            <div class='no-break-inside'>
            <table>
              <tr>
                <td style='width:58%; border:1px solid #000; vertical-align:top; padding:8px;'>
                  <div class='small-label'>Declaration / Terms &amp; Conditions</div>
                  $declarationHtml
                </td>
                <td style='width:42%; border:1px solid #000; vertical-align:bottom; text-align:right; padding:8px; height:80px;' class='signatory'>
                  <div class='for-line'>for ${escapeHtml(business.businessName)}</div>
                  $signatureHtml
                  <div>Authorised Signatory</div>
                </td>
              </tr>
            </table>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun buildSellerBlock(business: BusinessProfile, showLogo: Boolean): String {
        val detailsHtml = buildString {
            append("<div class='seller-head'>Seller</div>")
            append("<div class='company-name'>${escapeHtml(business.businessName)}</div>")
            if (business.address.isNotBlank()) append(
                "<div>${
                    escapeHtml(business.address).replace(
                        "\n",
                        "<br/>"
                    )
                }</div>"
            )
            append(
                "<div>${
                    escapeHtml(
                        listOfNotNull(
                            business.city.takeIf { it.isNotBlank() },
                            business.pin.takeIf { it.isNotBlank() }).joinToString(" - ")
                    )
                }</div>"
            )
            if (business.pan.isNotBlank()) append("<div>PAN: ${escapeHtml(business.pan)}</div>")
            if (business.phone.isNotBlank()) append("<div>Ph: ${escapeHtml(business.phone)}</div>")
            if (business.gstin.isNotBlank()) append("<div>GSTIN/UIN: ${escapeHtml(business.gstin)}</div>")
            if (business.state.isNotBlank()) append(
                "<div>State Name: ${escapeHtml(business.state)}, Code: ${
                    escapeHtml(
                        business.stateCode
                    )
                }</div>"
            )
            if (business.email.isNotBlank()) append("<div>E-Mail: ${escapeHtml(business.email)}</div>")
        }

        return if (showLogo) {
            """
            <table class='seller-grid'>
              <tr>
                <td class='seller-logo'><img src='${toFileUrl(business.logoPath!!)}'/></td>
                <td>$detailsHtml</td>
              </tr>
            </table>
            """.trimIndent()
        } else {
            detailsHtml
        }
    }

    private fun buildBuyerBlock(party: Party?, business: BusinessProfile): String = buildString {
        append("<div class='small-label'>Buyer (Bill to)</div>")
        append("<div class='buyer-name'>${escapeHtml(party?.name ?: "Cash / Walk-in Customer")}</div>")
        if (!party?.address.isNullOrBlank()) append(
            "<div>${
                escapeHtml(party!!.address).replace(
                    "\n",
                    "<br/>"
                )
            }</div>"
        )
        if (!party?.city.isNullOrBlank() || !party?.pin.isNullOrBlank()) {
            append(
                "<div>${escapeHtml(party?.city.orEmpty())}${
                    if (!party?.pin.isNullOrBlank()) " - ${
                        escapeHtml(
                            party!!.pin
                        )
                    }" else ""
                }</div>"
            )
        }
        if (!party?.phone.isNullOrBlank()) append("<div>Phone: ${escapeHtml(party!!.phone)}</div>")
        append("<div>Place of Supply: ${escapeHtml(party?.state?.ifBlank { business.state } ?: business.state)}</div>")
        append("<div>State Code: ${escapeHtml(party?.stateCode?.ifBlank { business.stateCode } ?: business.stateCode)}</div>")
    }

    private fun buildTransportDetails(voucher: Voucher, business: BusinessProfile): String =
        buildString {
            append("<div class='small-label'>Transport / Delivery / Payment</div>")
            val transportLines = buildList {
                if (voucher.transporterName.isNotBlank()) add("Transport: ${escapeHtml(voucher.transporterName)}")
                if (voucher.vehicleNo.isNotBlank()) add("Vehicle No.: ${escapeHtml(voucher.vehicleNo)}")
                if (voucher.lrNo.isNotBlank()) add("LR / GR No.: ${escapeHtml(voucher.lrNo)}")
                if (voucher.destination.isNotBlank()) add("Destination: ${escapeHtml(voucher.destination)}")
            }
            append(transportLines.joinToString("<br/>").ifBlank { "-" })

            // Bank details
            if (business.bankName.isNotBlank()) {
                append("<div style='height:8px;'></div>")
                append("<div><strong>Seller's bank details</strong></div>")
                append("<div>Bank: ${escapeHtml(business.bankName)}</div>")
                if (business.accountNo.isNotBlank()) append("<div>A/C No: ${escapeHtml(business.accountNo)}</div>")
                if (business.ifsc.isNotBlank()) append("<div>IFSC: ${escapeHtml(business.ifsc)}</div>")
                if (business.branchName.isNotBlank()) append("<div>Branch: ${escapeHtml(business.branchName)}</div>")
            }
        }

    private fun buildChargeSummaryHtml(voucher: Voucher, totalQuantity: Double): String {
        val isInterstate = voucher.isIgst
        return """
        <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          <tr><td style='border:1px solid #000;padding:3px 5px;font-size:10px;'>Items Quantity</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
            formatQty(
                totalQuantity
            )
        }</td></tr>
          <tr><td style='border:1px solid #000;padding:3px 5px;font-size:10px;'>Taxable Amount</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
            formatMoney(
                voucher.taxableAmount
            )
        }</td></tr>
          ${
            if (!isInterstate) "<tr><td style='border:1px solid #000;padding:3px 5px;font-size:10px;'>CGST</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    voucher.cgst
                )
            }</td></tr>" else ""
        }
          ${
            if (!isInterstate) "<tr><td style='border:1px solid #000;padding:3px 5px;font-size:10px;'>SGST</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    voucher.sgst
                )
            }</td></tr>" else ""
        }
          ${
            if (isInterstate) "<tr><td style='border:1px solid #000;padding:3px 5px;font-size:10px;'>IGST</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    voucher.igst
                )
            }</td></tr>" else ""
        }
          <tr><td style='border:1px solid #000;padding:4px 5px;font-weight:bold;font-size:11px;'>Grand Total</td><td style='border:1px solid #000;padding:4px 5px;text-align:right;font-weight:bold;font-size:13px;' class='num'>${
            formatMoney(
                voucher.netAmount
            )
        }</td></tr>
        </table>
        """.trimIndent()
    }

    private fun buildTaxSummaryHtml(
        items: List<VoucherItem>,
        voucher: Voucher,
        isIntrastate: Boolean
    ): String {
        // Group items by HSN and GST rate
        data class TaxSummaryRow(
            val hsnCode: String,
            val gstRate: Double,
            val taxableValue: Double,
            val cgstAmount: Double,
            val sgstAmount: Double,
            val igstAmount: Double
        )

        val taxSummaries = items.groupBy { "${it.hsnCode}|${it.gstRate}" }
            .entries
            .sortedBy { it.key }
            .map { (_, groupedItems) ->
                val firstItem = groupedItems.first()
                val taxableValue = groupedItems.sumOf { it.taxableAmount }
                val cgstAmount = groupedItems.sumOf { it.cgstAmount }
                val sgstAmount = groupedItems.sumOf { it.sgstAmount }
                val igstAmount = groupedItems.sumOf { it.igstAmount }
                TaxSummaryRow(
                    firstItem.hsnCode,
                    firstItem.gstRate,
                    taxableValue,
                    cgstAmount,
                    sgstAmount,
                    igstAmount
                )
            }

        if (taxSummaries.isEmpty() || (voucher.cgst + voucher.sgst + voucher.igst) <= 0.0) {
            return ""
        }

        val taxRows = taxSummaries.joinToString("") { row ->
            """
            <tr>
              <td class='center num'>${escapeHtml(row.hsnCode)}</td>
              <td class='right num'>${formatMoney(row.taxableValue)}</td>
              <td class='center num'>${rateLabel(if (!voucher.isIgst) row.gstRate / 2.0 else 0.0)}</td>
              <td class='right num'>${formatMoney(row.cgstAmount)}</td>
              <td class='center num'>${rateLabel(if (!voucher.isIgst) row.gstRate / 2.0 else 0.0)}</td>
              <td class='right num'>${formatMoney(row.sgstAmount)}</td>
              <td class='center num'>${rateLabel(if (voucher.isIgst) row.gstRate else 0.0)}</td>
              <td class='right num'>${formatMoney(row.igstAmount)}</td>
              <td class='right num'>${formatMoney(row.cgstAmount + row.sgstAmount + row.igstAmount)}</td>
            </tr>
            """.trimIndent()
        }

        return """
        <table class='gst-table' style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          <tr>
            <th style='width:10%;'>HSN/SAC</th>
            <th style='width:14%;'>Taxable Value</th>
            <th style='width:7%;'>CGST Rate</th>
            <th style='width:10%;'>CGST Amount</th>
            <th style='width:7%;'>SGST Rate</th>
            <th style='width:10%;'>SGST Amount</th>
            <th style='width:7%;'>IGST Rate</th>
            <th style='width:10%;'>IGST Amount</th>
            <th style='width:15%;'>Total Tax Amount</th>
          </tr>
          $taxRows
          <tr>
            <td class='right bold' style='border:1px solid #000;padding:3px 4px;'>Total</td>
            <td class='right bold num' style='border:1px solid #000;padding:3px 4px;'>${
            formatMoney(
                voucher.taxableAmount
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000;padding:3px 4px;'>${
            formatMoney(
                voucher.cgst
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000;padding:3px 4px;'>${
            formatMoney(
                voucher.sgst
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000;padding:3px 4px;'>${
            formatMoney(
                voucher.igst
            )
        }</td>
            <td class='right bold num' style='border:1px solid #000;padding:3px 4px;'>${
            formatMoney(
                voucher.cgst + voucher.sgst + voucher.igst
            )
        }</td>
          </tr>
        </table>
        """.trimIndent()
    }

    private fun buildBalanceSnapshotHtml(
        voucher: Voucher,
        extras: InvoiceGenerator.VoucherRenderExtras
    ): String {
        val paymentMode = extras.paymentModeValue.trim().replace('_', ' ').uppercase(Locale.ENGLISH)

        return when (paymentMode) {
            "CREDIT" -> """
            <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
              <tr><td colspan='2' style='border:1px solid #000;padding:3px 5px;font-weight:bold;background:#f8f9fa;'>Balance Snapshot</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Previous Due</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    extras.previousDue
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Current Invoice</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    voucher.netAmount
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Advance Received</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    if (extras.isAdvance) voucher.netAmount else 0.0
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Part Payment</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    extras.partialAmountPaid.coerceAtLeast(0.0)
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;font-weight:bold;'>Outstanding</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-weight:bold;' class='num'>${
                formatMoney(
                    voucher.outstandingAmount.coerceAtLeast(0.0)
                )
            }</td></tr>
            </table>
            """.trimIndent()

            "PART PAYMENT" -> """
            <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Previous Due</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    extras.previousDue
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Current Invoice</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    voucher.netAmount
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Part Payment</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    extras.partialAmountPaid.coerceAtLeast(0.0)
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;'>Outstanding / Due</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    extras.remainingCreditAmount.coerceAtLeast(0.0)
                )
            }</td></tr>
              <tr><td style='border:1px solid #000;padding:3px 5px;font-weight:bold;'>Total Invoice</td><td style='border:1px solid #000;padding:3px 5px;text-align:right;font-weight:bold;' class='num'>${
                formatMoney(
                    voucher.netAmount
                )
            }</td></tr>
            </table>
            """.trimIndent()

            else -> "<div style='height:100%;min-height:40px;'></div>"
        }
    }

    private fun rateLabel(value: Double): String {
        return if (value <= 0.0) ""
        else if (value % 1.0 == 0.0) String.format(Locale.ENGLISH, "%.0f%%", value)
        else String.format(Locale.ENGLISH, "%.2f%%", value)
    }
}
