package com.mavo.app.services

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.PrintResultCallbackBridge
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.mavo.app.data.AdditionalCharge
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.BusinessProfile
import com.mavo.app.data.DEFAULT_TERMS_AND_CONDITIONS
import com.mavo.app.data.Party
import com.mavo.app.data.Voucher
import com.mavo.app.data.VoucherItem
import com.mavo.app.services.DocumentHtmlComponents.escapeHtml
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

object InvoiceGenerator {
    data class VoucherRenderExtras(
        val paymentModeValue: String = "",
        val partialAmountPaid: Double = 0.0,
        val partialPaymentSubmode: String = "",
        val creditDueDate: String = "",
        val remainingCreditAmount: Double = 0.0,
        val isAdvance: Boolean = false,
        val advanceFor: String = "",
        val referenceNo: String = "",
        val otherReferences: String = "",
        val previousDue: Double = 0.0
    )

    data class InvoiceDocumentData(
        val voucher: Voucher,
        val items: List<VoucherItem>,
        val charges: List<AdditionalCharge>,
        val profile: BusinessProfile,
        val party: Party?,
        val extras: VoucherRenderExtras
    )

    data class InvoiceTotals(
        val totalQuantity: Double,
        val taxableAmount: Double,
        val cgst: Double,
        val sgst: Double,
        val igst: Double,
        val roundOff: Double,
        val netAmount: Double,
        val totalTaxAmount: Double
    )

    data class InvoiceTaxSummary(
        val hsnCode: String,
        val taxableValue: Double,
        val cgstRate: Double,
        val cgstAmount: Double,
        val sgstRate: Double,
        val sgstAmount: Double,
        val igstRate: Double,
        val igstAmount: Double,
        val totalTaxAmount: Double
    )

    data class InvoicePaymentSnapshot(
        val modeLabel: String,
        val previousDue: Double,
        val currentInvoiceAmount: Double,
        val advanceReceived: Double,
        val partPaymentReceived: Double,
        val partPaymentSubmode: String,
        val balanceDue: Double,
        val outstandingAmount: Double,
        val dueDateLabel: String,
        val summaryLabel: String
    )

    data class InvoiceDocument(
        val voucherId: String,
        val financialYearCode: String,
        val invoiceNumber: String,
        val displayTitle: String,
        val issuedAtLabel: String,
        val dueDateLabel: String,
        val business: BusinessProfile,
        val buyer: Party?,
        val voucher: Voucher,
        val items: List<VoucherItem>,
        val additionalCharges: List<AdditionalCharge>,
        val paymentSnapshot: InvoicePaymentSnapshot,
        val totals: InvoiceTotals,
        val taxSummary: List<InvoiceTaxSummary>,
        val referenceNo: String,
        val otherReferences: String,
        val amountInWords: String,
        val taxAmountInWords: String
    )

    data class InvoiceRenderBundle(
        val document: InvoiceDocument,
        val html: String,
        val exportFileName: String,
        val cacheKey: String
    )

    private val invoiceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val invoiceDateFormat = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    private val pdfResolution = PrintAttributes.Resolution("mavo", "mavo", 300, 300)
    private val ones = arrayOf(
        "", "One", "Two", "Three", "Four", "Five",
        "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen",
        "Fifteen", "Sixteen", "Seventeen", "Eighteen",
        "Nineteen"
    )
    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty",
        "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun parseAdditionalCharges(json: String?): List<AdditionalCharge> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                AdditionalCharge(
                    label = obj.optString("label", "Other Charge"),
                    amount = obj.optDouble("amount", 0.0),
                    isTaxable = obj.optBoolean("is_taxable", false),
                    gstRate = obj.optDouble("gst_rate", 0.0),
                    gstAmount = obj.optDouble("gst_amount", 0.0)
                )
            }
        } catch (e: Exception) {
            Log.w("InvoiceGenerator", "Malformed additional charges JSON: ${e.message}")
            emptyList()
        }
    }

    fun additionalChargesToJson(charges: List<AdditionalCharge>): String {
        val array = JSONArray()
        charges.forEach { charge ->
            array.put(
                JSONObject().apply {
                    put("label", charge.label)
                    put("amount", charge.amount)
                    put("is_taxable", charge.isTaxable)
                    put("gst_rate", charge.gstRate)
                    put("gst_amount", charge.gstAmount)
                }
            )
        }
        return array.toString()
    }


    suspend fun loadInvoiceDocumentData(
        context: Context,
        voucherId: String
    ): InvoiceDocumentData? {
        val db = AppDatabase.getDatabase(context)
        val voucher = db.voucherDao().getVoucherById(voucherId) ?: return null
        val profile = db.businessProfileDao().getProfileSync() ?: return null
        val storedItems = db.voucherItemDao().getItemsForVoucherSync(voucherId)
        val items = storedItems.ifEmpty { summaryItemFor(voucher)?.let(::listOf).orEmpty() }
        val party = voucher.partyId?.let { db.partyDao().getPartyById(it) }
        val charges = parseAdditionalCharges(voucher.additionalChargesJson)
        val rawExtras = loadVoucherExtras(db, voucherId)
        val previousDue = if (party != null) {
            val fyBalance = db.partyFinancialYearBalanceDao()
                .getBalance(party.id, voucher.financialYearCode)
            val openingBal = fyBalance?.openingBalance ?: party.openingBalance
            val balType = fyBalance?.balanceType ?: party.balanceType
            val signedOpening =
                if (balType.equals("CR", ignoreCase = true)) -openingBal else openingBal
            val netBefore = signedOpening + db.ledgerDao().sumPartyBalanceUpTo(
                partyId = party.id,
                excludeVoucherId = voucher.id,
                date = voucher.date,
                financialYearCode = voucher.financialYearCode
            )
            netBefore.coerceAtLeast(0.0)
        } else {
            0.0
        }
        val extras = rawExtras.copy(previousDue = previousDue)
        return InvoiceDocumentData(
            voucher = voucher,
            items = items,
            charges = charges,
            profile = profile,
            party = party,
            extras = extras
        )
    }

    suspend fun buildRenderBundleWithTypeAware(
        context: Context,
        voucherId: String
    ): InvoiceRenderBundle? {
        val documentData = loadInvoiceDocumentData(context, voucherId) ?: return null
        val renderProfile = materializeProfileImagesForRender(context, documentData.profile)
        val effectiveData = documentData.copy(profile = renderProfile)
        val document = buildInvoiceDocument(effectiveData)
        validateInvoiceDocument(document)

        val documentType = DocumentType.fromVoucherType(effectiveData.voucher.type)

        if (DocumentGeneratorRegistry.hasGenerator(documentType)) {
            val generator = DocumentGeneratorRegistry.getGenerator(documentType)
            val html = generator.generateHtml(
                voucher = effectiveData.voucher,
                items = effectiveData.items,
                business = effectiveData.profile,
                party = effectiveData.party,
                extras = effectiveData.extras
            )
            val fileName = generator.getExportFileName(
                effectiveData.voucher,
                effectiveData.voucher.financialYearCode
            )
            val cacheKey = sha256("${document.voucherId}|${document.invoiceNumber}|$html")

            return InvoiceRenderBundle(
                document = document.copy(
                    displayTitle = generator.getDocumentTitle(
                        effectiveData.voucher,
                        effectiveData.profile
                    )
                ),
                html = html,
                exportFileName = "$fileName.pdf",
                cacheKey = cacheKey
            )
        } else {
            val html = buildInvoiceHtml(document)
            val fileName = "${buildInvoiceFileStem(document)}.pdf"
            val cacheKey = sha256("${document.voucherId}|${document.invoiceNumber}|$html")
            return InvoiceRenderBundle(
                document = document,
                html = html,
                exportFileName = fileName,
                cacheKey = cacheKey
            )
        }
    }

    fun buildInvoiceHtml(
        voucher: Voucher,
        items: List<VoucherItem>,
        business: BusinessProfile,
        party: Party?,
        additionalCharges: List<AdditionalCharge> = emptyList(),
        renderExtras: VoucherRenderExtras = VoucherRenderExtras()
    ): String {
        val documentType = DocumentType.fromVoucherType(voucher.type)
        if (DocumentGeneratorRegistry.hasGenerator(documentType)) {
            val generator = DocumentGeneratorRegistry.getGenerator(documentType)
            return generator.generateHtml(voucher, items, business, party, renderExtras)
        }

        val totals = InvoiceTotals(
            totalQuantity = items.sumOf { it.qty },
            taxableAmount = voucher.taxableAmount,
            cgst = voucher.cgst,
            sgst = voucher.sgst,
            igst = voucher.igst,
            roundOff = voucher.roundOff,
            netAmount = voucher.netAmount,
            totalTaxAmount = voucher.cgst + voucher.sgst + voucher.igst
        )
        val paymentSnapshot = InvoicePaymentSnapshot(
            modeLabel = resolvePaymentLabel(voucher, renderExtras),
            previousDue = renderExtras.previousDue,
            currentInvoiceAmount = voucher.netAmount,
            advanceReceived = if (renderExtras.isAdvance) voucher.netAmount else 0.0,
            partPaymentReceived = renderExtras.partialAmountPaid.coerceAtLeast(0.0),
            partPaymentSubmode = renderExtras.partialPaymentSubmode,
            balanceDue = when (voucher.paymentMode.normalizedPaymentMode()) {
                "PART PAYMENT" -> renderExtras.remainingCreditAmount.coerceAtLeast(0.0)
                "CREDIT" -> voucher.outstandingAmount.takeIf { it > 0.0 } ?: voucher.netAmount
                else -> voucher.outstandingAmount.coerceAtLeast(0.0)
            },
            outstandingAmount = when (voucher.paymentMode.normalizedPaymentMode()) {
                "PART PAYMENT" -> renderExtras.remainingCreditAmount.coerceAtLeast(0.0)
                "CREDIT" -> voucher.outstandingAmount.takeIf { it > 0.0 } ?: voucher.netAmount
                else -> voucher.outstandingAmount.coerceAtLeast(0.0)
            },
            dueDateLabel = if (
                voucher.type == "SALE" &&
                voucher.paymentMode.normalizedPaymentMode() in setOf("CREDIT", "PART PAYMENT") &&
                renderExtras.creditDueDate.isNotBlank()
            ) formatDueDateText(renderExtras.creditDueDate) else "",
            summaryLabel = buildPaymentSummaryLabel(voucher, renderExtras)
        )
        val document = InvoiceDocument(
            voucherId = voucher.id,
            financialYearCode = voucher.financialYearCode,
            invoiceNumber = voucher.voucherNo,
            displayTitle = when {
                voucher.documentType.equals("PROFORMA", ignoreCase = true) -> "PROFORMA INVOICE"
                voucher.type == "RECEIPT" -> "RECEIPT"
                voucher.type == "PAYMENT" -> "PAYMENT"
                else -> DocumentType.fromVoucherType(voucher.type).displayName
            },
            issuedAtLabel = invoiceDateFormat.format(
                Instant.ofEpochMilli(voucher.date).atZone(ZoneId.systemDefault())
            ),
            dueDateLabel = paymentSnapshot.dueDateLabel,
            business = business,
            buyer = party,
            voucher = voucher,
            items = items,
            additionalCharges = additionalCharges,
            paymentSnapshot = paymentSnapshot,
            totals = totals,
            taxSummary = buildTaxSummary(items, voucher),
            referenceNo = renderExtras.referenceNo.ifBlank { voucher.referenceNo },
            otherReferences = renderExtras.otherReferences.ifBlank { voucher.dispatchDocNo },
            amountInWords = amountInWords(voucher.netAmount),
            taxAmountInWords = amountInWords(totals.totalTaxAmount)
        )
        return buildInvoiceHtml(document)
    }

    internal fun materializeProfileImagesForRender(
        context: Context,
        profile: BusinessProfile
    ): BusinessProfile {
        val logo = profile.logoPath?.let { path ->
            com.mavo.app.data.storage.EncryptedFileVault.materializeToCacheFile(
                context = context,
                pathOrToken = path,
                cacheSubDir = "mavo-invoice-render",
                fileNameHint = "render_logo"
            )?.absolutePath ?: path
        }
        val sig = profile.signaturePath?.let { path ->
            com.mavo.app.data.storage.EncryptedFileVault.materializeToCacheFile(
                context = context,
                pathOrToken = path,
                cacheSubDir = "mavo-invoice-render",
                fileNameHint = "render_signature"
            )?.absolutePath ?: path
        }
        return profile.copy(logoPath = logo, signaturePath = sig)
    }

    internal fun cleanupDecryptedRenderImages(context: Context) {
        val cacheDir = File(context.cacheDir, "mavo-invoice-render")
        if (!cacheDir.exists()) return
        cacheDir.listFiles { f ->
            f.isFile && (f.name.startsWith("render_logo") || f.name.startsWith("render_signature") || f.name.startsWith(
                "blob_"
            ))
        }?.forEach { it.delete() }
    }

    suspend fun renderBundleToPdf(
        context: Context,
        bundle: InvoiceRenderBundle
    ): File {
        val cacheDir = File(context.cacheDir, "mavo-invoice-render")
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val pdfFile = File(cacheDir, "${bundle.cacheKey}.pdf")
        if (pdfFile.exists() && runCatching { validatePdfFile(pdfFile, bundle) }.isSuccess) {
            pdfFile.setLastModified(System.currentTimeMillis())
            return pdfFile
        }
        val tmpFile = File(cacheDir, "${bundle.cacheKey}.${UUID.randomUUID()}.tmp")
        try {
            renderHtmlToPdf(context, bundle.html, bundle.document.invoiceNumber, tmpFile)
            validatePdfFile(tmpFile, bundle)
            if (pdfFile.exists()) pdfFile.delete()
            if (!tmpFile.renameTo(pdfFile)) {
                tmpFile.copyTo(pdfFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        } finally {
            cleanupDecryptedRenderImages(context)
        }
        cacheDir.listFiles { f -> f.isFile && f.extension == "pdf" }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(20)
            ?.forEach { it.delete() }
        return pdfFile
    }

    private fun buildInvoiceDocument(source: InvoiceDocumentData): InvoiceDocument {
        val taxSummary = buildTaxSummary(source.items, source.voucher)
        val totals = InvoiceTotals(
            totalQuantity = source.items.sumOf { it.qty },
            taxableAmount = source.voucher.taxableAmount,
            cgst = source.voucher.cgst,
            sgst = source.voucher.sgst,
            igst = source.voucher.igst,
            roundOff = source.voucher.roundOff,
            netAmount = source.voucher.netAmount,
            totalTaxAmount = source.voucher.cgst + source.voucher.sgst + source.voucher.igst
        )
        val normalizedPaymentMode = source.voucher.paymentMode.normalizedPaymentMode()
        val dueDateLabel = if (
            source.voucher.type == "SALE" &&
            normalizedPaymentMode in setOf("CREDIT", "PART PAYMENT") &&
            source.extras.creditDueDate.isNotBlank()
        ) {
            formatDueDateText(source.extras.creditDueDate)
        } else {
            ""
        }
        val partPaymentReceived = source.extras.partialAmountPaid.coerceAtLeast(0.0)
        val advanceReceived = if (source.extras.isAdvance) source.voucher.netAmount else 0.0
        val balanceDue = when {
            normalizedPaymentMode == "PART PAYMENT" -> source.extras.remainingCreditAmount.coerceAtLeast(
                0.0
            )

            normalizedPaymentMode == "CREDIT" -> source.voucher.outstandingAmount
                .takeIf { it > 0.0 }
                ?.coerceAtLeast(0.0)
                ?: source.voucher.netAmount.coerceAtLeast(0.0)

            else -> source.voucher.outstandingAmount.coerceAtLeast(0.0)
        }
        val paymentSnapshot = InvoicePaymentSnapshot(
            modeLabel = resolvePaymentLabel(source.voucher, source.extras),
            previousDue = source.extras.previousDue,
            currentInvoiceAmount = source.voucher.netAmount,
            advanceReceived = advanceReceived,
            partPaymentReceived = partPaymentReceived,
            partPaymentSubmode = source.extras.partialPaymentSubmode,
            balanceDue = balanceDue,
            outstandingAmount = balanceDue,
            dueDateLabel = dueDateLabel,
            summaryLabel = buildPaymentSummaryLabel(source.voucher, source.extras)
        )
        val title = when {
            source.voucher.documentType.equals("PROFORMA", ignoreCase = true) -> "PROFORMA INVOICE"
            source.extras.isAdvance && source.voucher.type == "RECEIPT" -> "ADVANCE RECEIPT"
            source.voucher.type == "PURCHASE" -> "PURCHASE INVOICE"
            source.voucher.type == "QUOTATION" -> "QUOTATION"
            source.voucher.type == "DELIVERY_CHALLAN" -> "DELIVERY CHALLAN"
            source.voucher.type == "SALE_RETURN" -> "SALES RETURN"
            source.voucher.type == "PURCHASE_RETURN" -> "PURCHASE RETURN"
            source.voucher.type == "CREDIT_NOTE" -> "CREDIT NOTE"
            source.voucher.type == "DEBIT_NOTE" -> "DEBIT NOTE"
            source.voucher.type == "PAYMENT" && source.extras.isAdvance -> "ADVANCE PAYMENT"
            source.voucher.type == "SALES_ORDER" -> "SALES ORDER"
            source.voucher.type == "PURCHASE_ORDER" -> "PURCHASE ORDER"
            source.voucher.type == "GOODS_RECEIPT_NOTE" -> "GOODS RECEIPT NOTE"
            source.voucher.type == "INQUIRY" -> "REQUEST FOR QUOTATION"
            source.voucher.type == "MATERIAL_NOTE" -> "MATERIAL TRANSFER NOTE"
            source.voucher.type == "REJECTION_NOTE" -> "REJECTION NOTE"
            source.voucher.type == "PETTY_CASH" -> "PETTY CASH VOUCHER"
            source.voucher.type == "PROFORMA" -> "PROFORMA INVOICE"
            source.voucher.type == "RECEIPT" -> "RECEIPT"
            source.voucher.type == "PAYMENT" -> "PAYMENT"
            source.voucher.type == "JOURNAL" -> "JOURNAL"
            source.voucher.type == "CONTRA" -> "CONTRA"
            source.voucher.type == "INCOME" -> "INCOME"
            source.voucher.type == "EXPENSE" -> "EXPENSE"
            else -> if (source.profile.gstin.isNotBlank() && !source.profile.compositionScheme) "TAX INVOICE" else "BILL OF SUPPLY"
        }
        return InvoiceDocument(
            voucherId = source.voucher.id,
            financialYearCode = source.voucher.financialYearCode,
            invoiceNumber = source.voucher.voucherNo,
            displayTitle = title,
            issuedAtLabel = invoiceDateFormat.format(
                Instant.ofEpochMilli(source.voucher.date).atZone(ZoneId.systemDefault())
            ),
            dueDateLabel = dueDateLabel,
            business = source.profile,
            buyer = source.party,
            voucher = source.voucher,
            items = source.items,
            additionalCharges = source.charges,
            paymentSnapshot = paymentSnapshot,
            totals = totals,
            taxSummary = taxSummary,
            referenceNo = source.extras.referenceNo.trim(),
            otherReferences = source.extras.otherReferences.trim(),
            amountInWords = amountInWords(source.voucher.netAmount),
            taxAmountInWords = amountInWords(totals.totalTaxAmount)
        )
    }

    private fun summaryItemFor(voucher: Voucher): VoucherItem? {
        val itemlessTypes =
            setOf("RECEIPT", "PAYMENT", "JOURNAL", "INCOME", "EXPENSE", "PETTY_CASH", "INQUIRY")
        if (voucher.type in itemlessTypes) return null
        if (voucher.netAmount == 0.0 && voucher.taxableAmount == 0.0) return null
        return VoucherItem(
            id = "summary-${voucher.id}",
            voucherId = voucher.id,
            productId = "",
            productName = voucher.narration.ifBlank { "As per invoice" },
            hsnCode = "",
            qty = 1.0,
            unit = "",
            rate = voucher.taxableAmount,
            discount = 0.0,
            discountType = "AMOUNT",
            taxableAmount = voucher.taxableAmount,
            gstRate = if (voucher.taxableAmount > 0.0) {
                (voucher.cgst + voucher.sgst + voucher.igst) / voucher.taxableAmount * 100.0
            } else 0.0,
            cgstAmount = voucher.cgst,
            sgstAmount = voucher.sgst,
            igstAmount = voucher.igst,
            totalAmount = voucher.netAmount
        )
    }

    private suspend fun validateInvoiceDocument(document: InvoiceDocument) {
        check(document.invoiceNumber.isNotBlank()) { "Invoice number is missing." }
        check(document.business.businessName.isNotBlank()) { "Business name is missing." }
    }

    private fun buildInvoiceHtml(document: InvoiceDocument): String {
        val business = document.business
        val buyer = document.buyer
        val voucher = document.voucher
        val totals = document.totals
        val isQuotation = voucher.type.equals("QUOTATION", ignoreCase = true)
        val isChallan = voucher.type.equals("DELIVERY_CHALLAN", ignoreCase = true)
        val isDraftDocument = isQuotation || isChallan
        val isItemless = voucher.type in setOf(
            "RECEIPT",
            "PAYMENT",
            "INCOME",
            "EXPENSE",
            "JOURNAL",
            "PETTY_CASH",
            "CONTRA"
        )
        val showSignature =
            !business.signaturePath.isNullOrBlank() && File(business.signaturePath).exists()
        val isIntrastate = !voucher.isIgst
        val showLogo =
            business.showLogo && !business.logoPath.isNullOrBlank() && File(business.logoPath).exists()
        val dueDateValue = document.dueDateLabel.ifBlank { "-" }
        val referenceValue = document.referenceNo.ifBlank { "-" }
        val otherReferencesValue = document.otherReferences.ifBlank { "-" }
        val heading = document.displayTitle
        val copyMarking = when (voucher.type) {
            "SALE", "PURCHASE" -> "ORIGINAL FOR RECIPIENT"
            "DELIVERY_CHALLAN", "GOODS_RECEIPT_NOTE" -> "CONSIGNEE / RECEIVER COPY"
            else -> ""
        }
        val signatureHtml = if (showSignature) {
            "<img src='${toFileUrl(business.signaturePath)}' style='max-height:62px;max-width:180px;object-fit:contain;display:block;margin-left:auto;'/>"
        } else {
            "<div style='height:62px;'></div>"
        }
        val sellerDetailsHtml = buildSellerBlock(business, showLogo)
        val buyerDetailsHtml = buildBuyerBlock(buyer, business)
        val transportDetailsHtml = if (business.showTransportDetails) {
            buildTransportDeliveryPaymentHtml(voucher, document, business, isDraftDocument)
        } else ""
        val modeTermsSubDetailsHtml = buildModeTermsSubDetailsHtml(document)
        val showHsn = business.showHsnColumn
        fun hsnCell(item: VoucherItem) =
            if (showHsn) "<td class='center num'>${escapeHtml(item.hsnCode)}</td>" else ""
        val itemRows = if (isItemless) "" else document.items.mapIndexed { index, item ->
            if (isChallan) {
                """
                <tr>
                  <td class='center num'>${index + 1}</td>
                  <td>${escapeHtml(item.productName)}</td>
                  ${hsnCell(item)}
                  <td class='center num'>${formatQty(item.qty)}</td>
                  <td class='center'>${escapeHtml(item.unit)}</td>
                </tr>
                """.trimIndent()
            } else {
                """
                <tr>
                  <td class='center num'>${index + 1}</td>
                  <td>${escapeHtml(item.productName)}</td>
                  ${hsnCell(item)}
                  <td class='center num'>${formatQty(item.qty)}</td>
                  <td class='center'>${escapeHtml(item.unit)}</td>
                  <td class='right num'>${formatMoney(item.rate)}</td>
                  <td class='right num'>${formatMoney(item.taxableAmount)}</td>
                </tr>
                """.trimIndent()
            }
        }.joinToString("\n")
        val additionalChargeRows = if (isDraftDocument || isItemless) "" else {
            document.additionalCharges.joinToString("\n") { charge ->
                """
                <tr>
                  <td></td>
                  <td></td>
                  <td></td>
                  <td></td>
                  <td></td>
                  <td class='right bold'>${escapeHtml(charge.label.ifBlank { "Additional Charge" })}</td>
                  <td class='right num'>${formatMoney(charge.amount)}</td>
                </tr>
                """.trimIndent()
            }
        }
        val gstRows =
            if (isDraftDocument || isItemless || !business.showGstBreakup) "" else buildItemGstRows(
                document,
                isIntrastate
            )
        val declarationHtml =
            if (isItemless) "" else DocumentHtmlComponents.buildTermsLines(business.termsAndConditions.ifBlank { DEFAULT_TERMS_AND_CONDITIONS })
        val itemHeaderHtml = if (isItemless) {
            ""
        } else if (isChallan) {
            """
              <tr class='items-header'>
                <th style='width:6%;'>Sl No.</th>
                <th style='width:46%; text-align:left;'>Description of Goods</th>
                ${if (showHsn) "<th style='width:14%;'>HSN/SAC</th>" else ""}
                <th style='width:18%;'>Quantity</th>
                <th style='width:16%;'>Unit</th>
              </tr>
            """.trimIndent()
        } else {
            """
              <tr class='items-header'>
                <th style='width:6%;'>Sl No.</th>
                <th style='width:34%; text-align:left;'>Description of Goods</th>
                ${if (showHsn) "<th style='width:10%;'>HSN/SAC</th>" else ""}
                <th style='width:11%;'>Quantity</th>
                <th style='width:8%;'>Unit</th>
                <th style='width:11%;'>Rate</th>
                <th style='width:20%;'>Taxable Amount</th>
              </tr>
            """.trimIndent()
        }
        val summarySectionHtml = if (isDraftDocument) {
            ""
        } else if (isItemless) {
            // Receipt/payment/journal-style vouchers: amount + narration only, no invoice/tax tables.
            """
            <table style='width:100%;border-collapse:collapse;margin-top:8px;'>
              <tr>
                <td style='width:50%;border:1px solid #000000;padding:5px 6px;vertical-align:top;' class='amount-words'>
                  <div class='small-label'>Amount (in words)</div>
                  <span class='value'>${if (business.showAmountInWords) escapeHtml(document.amountInWords) else ""}</span>
                </td>
                <td style='width:50%;border:1px solid #000000;padding:5px 6px;vertical-align:top;'>
                  <div class='small-label'>Amount</div>
                  <div style='text-align:right;font-weight:bold;'>${formatMoney(voucher.netAmount)}</div>
                  ${
                if (voucher.narration.isNotBlank()) "<div style='margin-top:6px;'>${
                    escapeHtml(
                        voucher.narration
                    )
                }</div>" else ""
            }
                </td>
              </tr>
            </table>
            """.trimIndent()
        } else {
            """
            <table style='width:100%;border-collapse:collapse;margin-top:0;'>
              <tr>
                <td style='width:50%;border:1px solid #000000;padding:5px 6px;vertical-align:top;' class='amount-words'>
                  <div class='small-label'>Amount Chargeable (in words)</div>
                  <span class='value'>${if (business.showAmountInWords) escapeHtml(document.amountInWords) else ""}</span>
                </td>
                <td style='width:50%;border:1px solid #000000;padding:0;vertical-align:top;' class='summary-wrap'>${
                buildChargeSummaryHtml(
                    document,
                    isQuotation
                )
            }</td>
              </tr>
            </table>
            ${
                buildGstBreakupHtml(
                    document,
                    business.gstin.isNotBlank() && business.showGstBreakup,
                    isIntrastate,
                    isDraftDocument
                )
            }
            <table style='width:100%;border-collapse:collapse;margin-top:0;'>
              <tr>
                <td style='width:50%;border:1px solid #000000;padding:5px 6px;vertical-align:top;' class='amount-words'>
                  <div class='small-label'>Tax Amount (in words)</div>
                  <span class='value'>${if (business.showTaxAmountInWords) escapeHtml(document.taxAmountInWords) else ""}</span>
                </td>
                <td style='width:50%;border:1px solid #000000;padding:0;vertical-align:top;' class='summary-wrap'>${
                buildBalanceSnapshotHtml(
                    document,
                    isQuotation
                )
            }</td>
              </tr>
            </table>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset='UTF-8'/>
          <meta name='viewport' content='width=device-width, initial-scale=1.0'/>
          <style>
            ${DocumentHtmlComponents.buildBaseStyles()}
            .page { width:100%; max-width:794px; margin:0 auto; padding:14px 18px 18px 18px; background:#ffffff; }
            table { width:100%; border-collapse:collapse; table-layout:fixed; }
            td, th { border:1px solid #000000; padding:5px 6px; vertical-align:top; overflow-wrap:anywhere; word-break:break-word; }
            .title { text-align:center; font-size:15px; font-weight:700; letter-spacing:0.5px; padding:4px 0 12px 0; }
            .num { white-space:nowrap; overflow-wrap:normal; word-break:normal; font-size:9.4px; }
            .meta-subtext { font-size:9px; color:#444444; margin-top:3px; line-height:1.35; }
            .company-name { font-size:15px; font-weight:700; color:#000000; display:block; margin-bottom:4px; }
            .buyer-name { font-size:12px; font-weight:700; margin-bottom:3px; }
            .items-header th { background:#f1f3f5; font-size:9.5px; font-weight:700; text-align:center; }
            .amount-words .value { display:block; font-size:11px; font-weight:700; margin-top:4px; line-height:1.45; }
            .snapshot-table td, .gst-table td, .gst-table th, .meta-table td, .meta-table th { font-size:10px; line-height:1.25; }
            .snapshot-table .grand { background:#f1f3f5; font-weight:700; }
            .snapshot-table .heading { background:#f8f9fa; font-weight:700; }
            .gst-table th { background:#e9ecef; font-size:10px; font-weight:700; text-align:center; }
            .meta-table { width:100%; border-collapse:collapse; table-layout:fixed; }
            .meta-table td, .meta-table th { border:1px solid #000000; padding:6px 8px; vertical-align:top; }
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
            <div class='title'>$heading</div>
            ${
            if (copyMarking.isNotBlank()) "<div style='text-align:right;font-size:9px;font-weight:bold;margin:-8px 0 8px;'>${
                escapeHtml(
                    copyMarking
                )
            }</div>" else ""
        }
            <table>
              <tr>
                <td style='width:58%;'><div class='section-body'>$sellerDetailsHtml</div></td>
                <td style='width:42%; padding:0;'>
                  <table class='meta-table' style='width:100%;border-collapse:collapse;'>
                    <tr>
                      <td><div class='small-label'>Invoice No.</div><div class='meta-value'>${
            escapeHtml(
                document.invoiceNumber
            )
        }</div></td>
                      <td><div class='small-label'>Dated</div><div class='meta-value'>${
            escapeHtml(
                document.issuedAtLabel
            )
        }</div></td>
                    </tr>
                    <tr>
                      <td><div class='small-label'>Mode / Terms of Payment</div><div class='meta-value'>${
            escapeHtml(
                buildModeTermsValue(document)
            )
        }</div>$modeTermsSubDetailsHtml</td>
                      <td><div class='small-label'>Due Date</div><div class='meta-value'>${
            escapeHtml(
                dueDateValue
            )
        }</div></td>
                    </tr>
                    <tr>
                      <td class='wrap-cell'><div class='small-label'>Reference No. &amp; Date</div><div class='meta-value'>${
            escapeHtml(
                referenceValue
            )
        }</div></td>
                      <td class='wrap-cell'><div class='small-label'>Other References</div><div class='meta-value'>${
            escapeHtml(
                otherReferencesValue
            )
        }</div></td>
                    </tr>
                  </table>
                </td>
              </tr>
              <tr>
                <td style='width:58%;'><div class='section-body'>$buyerDetailsHtml</div></td>
                <td style='width:42%; padding:6px 8px;'><div class='section-body'>$transportDetailsHtml</div></td>
              </tr>
            </table>
            <table>
              $itemHeaderHtml
              $itemRows
              $additionalChargeRows
              $gstRows
            </table>
            $summarySectionHtml
            <table>
              <tr>
                <td style='width:58%; border:1px solid #000000; vertical-align:top; padding:8px;'>
                  <div class='small-label'>Declaration / Terms &amp; Conditions</div>
                  $declarationHtml
                </td>
                <td style='width:42%; border:1px solid #000000; vertical-align:bottom; text-align:right; padding:8px; height:80px;' class='signatory'>
                  <div class='for-line'>for ${escapeHtml(business.businessName)}</div>
                  $signatureHtml
                  <div>Authorised Signatory</div>
                </td>
              </tr>
            </table>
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
        if (!showLogo) return detailsHtml
        return """
        <table class='seller-grid'>
          <tr>
            <td class='seller-logo'><img src='${toFileUrl(business.logoPath!!)}'/></td>
            <td>$detailsHtml</td>
          </tr>
        </table>
        """.trimIndent()
    }

    private fun buildBuyerBlock(buyer: Party?, business: BusinessProfile): String = buildString {
        append("<div class='small-label'>Buyer (Bill to)</div>")
        append("<div class='buyer-name'>${escapeHtml(buyer?.name ?: "Cash / Walk-in Customer")}</div>")
        if (!buyer?.address.isNullOrBlank()) append(
            "<div>${
                escapeHtml(buyer.address).replace(
                    "\n",
                    "<br/>"
                )
            }</div>"
        )
        if (!buyer?.city.isNullOrBlank() || !buyer?.pin.isNullOrBlank()) {
            append(
                "<div>${escapeHtml(buyer.city.orEmpty())}${
                    if (!buyer.pin.isNullOrBlank()) " - ${
                        escapeHtml(
                            buyer.pin
                        )
                    }" else ""
                }</div>"
            )
        }
        if (!buyer?.phone.isNullOrBlank()) append("<div>Phone: ${escapeHtml(buyer.phone)}</div>")
        if (!buyer?.gstin.isNullOrBlank()) append("<div>GSTIN/UIN: ${escapeHtml(buyer.gstin)}</div>")
        append("<div>Place of Supply: ${escapeHtml(buyer?.state?.ifBlank { business.state } ?: business.state)}</div>")
        append("<div>State Code: ${escapeHtml(buyer?.stateCode?.ifBlank { business.stateCode } ?: business.stateCode)}</div>")
    }

    private fun buildModeTermsValue(document: InvoiceDocument): String =
        when (document.voucher.paymentMode.normalizedPaymentMode()) {
            "PART PAYMENT" -> "PART PAYMENT"
            "CREDIT" -> "CREDIT"
            "BANK" -> "BANK"
            "UPI" -> "UPI"
            "CHEQUE" -> "CHEQUE"
            "CASH" -> "CASH"
            else -> document.paymentSnapshot.modeLabel.ifBlank { "-" }
        }

    private fun buildModeTermsSubDetailsHtml(document: InvoiceDocument): String {
        val detail = when (document.voucher.paymentMode.normalizedPaymentMode()) {
            "PART PAYMENT" -> document.paymentSnapshot.partPaymentSubmode.ifBlank { document.paymentSnapshot.summaryLabel }
            "CREDIT" -> if (document.paymentSnapshot.dueDateLabel.isNotBlank()) "Due on ${document.paymentSnapshot.dueDateLabel}" else ""
            else -> document.paymentSnapshot.summaryLabel
        }.trim()
        return if (detail.isBlank() || detail.equals(
                buildModeTermsValue(document),
                ignoreCase = true
            )
        ) "" else {
            "<div class='meta-subtext'>${escapeHtml(detail)}</div>"
        }
    }

    private fun buildTransportDeliveryPaymentHtml(
        voucher: Voucher,
        document: InvoiceDocument,
        business: BusinessProfile,
        isDraftDocument: Boolean
    ): String {
        val transportLines = buildList {
            if (voucher.transporterName.isNotBlank()) add("Transport: ${escapeHtml(voucher.transporterName)}")
            if (voucher.vehicleNo.isNotBlank()) add("Vehicle No.: ${escapeHtml(voucher.vehicleNo)}")
            if (voucher.lrNo.isNotBlank()) add("LR / GR No.: ${escapeHtml(voucher.lrNo)}")
            if (voucher.destination.isNotBlank()) add("Destination: ${escapeHtml(voucher.destination)}")
            if (voucher.ewayBillNo.isNotBlank()) add("E-Way Bill No.: ${escapeHtml(voucher.ewayBillNo)}")
            if (voucher.type == "CONTRA") {
                add("Transfer from: ${escapeHtml(voucher.paymentMode)}")
                add("Transfer to: ${escapeHtml(voucher.bankNameDetail.orEmpty())}")
            }
        }
        val paymentLine = if (isDraftDocument) {
            ""
        } else {
            when (voucher.paymentMode.normalizedPaymentMode()) {
                "PART PAYMENT" -> "Part payment received: ${formatMoney(document.paymentSnapshot.partPaymentReceived)}<br/>Outstanding due: ${
                    formatMoney(
                        document.paymentSnapshot.balanceDue
                    )
                }"

                "CREDIT" -> "Full amount on credit."
                "BANK" -> "Payment through bank transfer."
                "UPI" -> "Payment through UPI."
                "CHEQUE" -> "Payment through cheque."
                "CASH" -> "Payment received in cash."
                else -> escapeHtml(document.paymentSnapshot.summaryLabel.ifBlank { "-" })
            }
        }
        val bankLines = buildList {
            if (!business.showBankDetails) return@buildList
            if (business.bankName.isNotBlank()) add("Seller's bank details")
            if (business.bankName.isNotBlank()) add("Bank: ${escapeHtml(business.bankName)}")
            if (business.accountNo.isNotBlank()) add("A/C No: ${escapeHtml(business.accountNo)}")
            if (business.ifsc.isNotBlank()) add("IFSC: ${escapeHtml(business.ifsc)}")
            if (business.branchName.isNotBlank()) add("Branch: ${escapeHtml(business.branchName)}")
        }
        return """
        <div class='small-label'>Transport / Delivery / Payment</div>
        <div>${transportLines.joinToString("<br/>").ifBlank { "-" }}</div>
        ${if (paymentLine.isNotBlank()) "<div style='height:8px;'></div><div>$paymentLine</div>" else ""}
        ${
            if (!isDraftDocument && bankLines.isNotEmpty()) "<div style='height:8px;'></div><div><span class='bold'>${bankLines.first()}</span>${
                bankLines.drop(
                    1
                ).joinToString(prefix = "<br/>", separator = "<br/>")
            }</div>" else ""
        }
        """.trimIndent()
    }

    private fun buildItemGstRows(document: InvoiceDocument, isIntrastate: Boolean): String {
        val rows = mutableListOf<String>()
        if (document.voucher.cgst > 0.0 && isIntrastate) rows += "<tr><td></td><td></td><td></td><td></td><td></td><td style='text-align:right;font-weight:bold;border:1px solid #000000;'>CGST</td><td style='text-align:right;border:1px solid #000000;'>${
            formatMoney(
                document.voucher.cgst
            )
        }</td></tr>"
        if (document.voucher.sgst > 0.0 && isIntrastate) rows += "<tr><td></td><td></td><td></td><td></td><td></td><td style='text-align:right;font-weight:bold;border:1px solid #000000;'>SGST</td><td style='text-align:right;border:1px solid #000000;'>${
            formatMoney(
                document.voucher.sgst
            )
        }</td></tr>"
        if (document.voucher.igst > 0.0 && !isIntrastate) rows += "<tr><td></td><td></td><td></td><td></td><td></td><td style='text-align:right;font-weight:bold;border:1px solid #000000;'>IGST</td><td style='text-align:right;border:1px solid #000000;'>${
            formatMoney(
                document.voucher.igst
            )
        }</td></tr>"
        return rows.joinToString("\n")
    }

    private fun buildChargeSummaryHtml(document: InvoiceDocument, isQuotation: Boolean): String {
        val totals = document.totals
        val isInterstate = document.voucher.isIgst
        val cgstRow = if (!isInterstate && totals.cgst > 0.0) {
            "<tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>CGST</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.cgst
                )
            }</td></tr>"
        } else ""
        val sgstRow = if (!isInterstate && totals.sgst > 0.0) {
            "<tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>SGST</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.sgst
                )
            }</td></tr>"
        } else ""
        val igstRow = if (isInterstate && totals.igst > 0.0) {
            "<tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>IGST</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.igst
                )
            }</td></tr>"
        } else ""
        val taxableLabel = if (isQuotation) "Quoted Amount" else "Taxable Amount"
        val totalLabel = if (isQuotation) "Quoted Total" else "Grand Total"
        val isItemless = document.voucher.type in setOf(
            "RECEIPT",
            "PAYMENT",
            "INCOME",
            "EXPENSE",
            "JOURNAL",
            "PETTY_CASH"
        )
        val discountTotal = document.items.sumOf { item ->
            if (item.discountType == "AMOUNT") item.discount else item.qty * item.rate * item.discount / 100.0
        }
        val amountLabel = when (document.voucher.type) {
            "RECEIPT" -> "Amount Received"
            "PAYMENT" -> "Amount Paid"
            "EXPENSE" -> "Expense Amount"
            "INCOME" -> "Income Amount"
            else -> "Amount"
        }
        val taxableRows = if (isItemless) {
            """
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>$amountLabel</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.netAmount
                )
            }</td></tr>
            """.trimIndent()
        } else if (discountTotal > 0.0) {
            """
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>Items Quantity</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatQty(
                    totals.totalQuantity
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>Subtotal (before discount)</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.taxableAmount + discountTotal
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>Discount</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>-${
                formatMoney(
                    discountTotal
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>$taxableLabel</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.taxableAmount
                )
            }</td></tr>
            """.trimIndent()
        } else {
            """
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>Items Quantity</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatQty(
                    totals.totalQuantity
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>$taxableLabel</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                formatMoney(
                    totals.taxableAmount
                )
            }</td></tr>
            """.trimIndent()
        }
        return """
        <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          $taxableRows
          $cgstRow
          $sgstRow
          $igstRow
          ${
            document.additionalCharges.joinToString("") {
                "<tr><td style='border:1px solid #000000;padding:3px 5px;font-size:10px;'>${
                    escapeHtml(
                        it.label.ifBlank { "Other" })
                }</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-size:10px;' class='num'>${
                    formatMoney(
                        it.amount
                    )
                }</td></tr>"
            }
        }
          <tr><td style='border:1px solid #000000;padding:4px 5px;font-weight:bold;font-size:11px;'>$totalLabel</td><td style='border:1px solid #000000;padding:4px 5px;text-align:right;font-weight:bold;font-size:13px;' class='num'>${
            formatMoney(
                totals.netAmount
            )
        }</td></tr>
        </table>
        """.trimIndent()
    }

    private fun buildBalanceSnapshotHtml(document: InvoiceDocument, isQuotation: Boolean): String {
        val snapshot = document.paymentSnapshot
        if (isQuotation) return "<div style='height:100%;min-height:40px;'></div>"
        return when (document.voucher.paymentMode.normalizedPaymentMode()) {
            "CREDIT" -> """
        <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          <tr><td colspan='2' style='border:1px solid #000000;padding:3px 5px;font-weight:bold;background:#f8f9fa;'>Balance Snapshot</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Previous Due</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.previousDue
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Current Invoice</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.currentInvoiceAmount
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Advance Received</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.advanceReceived
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Part Payment</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.partPaymentReceived
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-weight:bold;'>Outstanding</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-weight:bold;' class='num'>${
                formatMoney(
                    snapshot.outstandingAmount
                )
            }</td></tr>
        </table>
            """.trimIndent()

            "PART PAYMENT" -> """
        <table style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Previous Due</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.previousDue
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Current Invoice</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.currentInvoiceAmount
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Part Payment</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.partPaymentReceived
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;'>Outstanding / Due</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;' class='num'>${
                formatMoney(
                    snapshot.balanceDue
                )
            }</td></tr>
          <tr><td style='border:1px solid #000000;padding:3px 5px;font-weight:bold;'>Total Invoice</td><td style='border:1px solid #000000;padding:3px 5px;text-align:right;font-weight:bold;' class='num'>${
                formatMoney(
                    snapshot.currentInvoiceAmount
                )
            }</td></tr>
        </table>
            """.trimIndent()

            else -> "<div style='height:100%;min-height:40px;'></div>"
        }
    }

    private fun buildGstBreakupHtml(
        document: InvoiceDocument,
        isGst: Boolean,
        isIntrastate: Boolean,
        isDraftDocument: Boolean
    ): String {
        if (!isGst || document.totals.totalTaxAmount <= 0.0 || isDraftDocument) return ""
        val taxRows = document.taxSummary.joinToString("") { summary ->
            """
            <tr>
              <td class='center num'>${escapeHtml(summary.hsnCode)}</td>
              <td class='right num'>${formatMoney(summary.taxableValue)}</td>
              <td class='center num'>${rateLabel(summary.cgstRate)}</td>
              <td class='right num'>${formatMoney(summary.cgstAmount)}</td>
              <td class='center num'>${rateLabel(summary.sgstRate)}</td>
              <td class='right num'>${formatMoney(summary.sgstAmount)}</td>
              <td class='center num'>${rateLabel(summary.igstRate)}</td>
              <td class='right num'>${formatMoney(summary.igstAmount)}</td>
              <td class='right num'>${formatMoney(summary.totalTaxAmount)}</td>
            </tr>
            """.trimIndent()
        }
        return """
        <table class='gst-table' style='width:100%;border-collapse:collapse;table-layout:fixed;'>
          <tr>
            <th style='width:10%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>HSN/SAC</th>
            <th style='width:14%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>Taxable Value</th>
            <th style='width:7%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>CGST Rate</th>
            <th style='width:10%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>CGST Amount</th>
            <th style='width:7%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>SGST Rate</th>
            <th style='width:10%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>SGST Amount</th>
            <th style='width:7%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>IGST Rate</th>
            <th style='width:10%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>IGST Amount</th>
            <th style='width:15%;background:#e9ecef;border:1px solid #000000;text-align:center;font-size:10px;'>Total Tax Amount</th>
          </tr>
          $taxRows
          <tr>
            <td class='right bold' style='border:1px solid #000000;padding:3px 4px;'>Total</td>
            <td class='right bold num' style='border:1px solid #000000;padding:3px 4px;'>${
            formatMoney(
                document.totals.taxableAmount
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000000;padding:3px 4px;'>${
            formatMoney(
                document.totals.cgst
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000000;padding:3px 4px;'>${
            formatMoney(
                document.totals.sgst
            )
        }</td>
            <td class='center bold num' style='border:1px solid #000000;padding:3px 4px;'></td>
            <td class='right bold num' style='border:1px solid #000000;padding:3px 4px;'>${
            formatMoney(
                document.totals.igst
            )
        }</td>
            <td class='right bold num' style='border:1px solid #000000;padding:3px 4px;'>${
            formatMoney(
                document.totals.totalTaxAmount
            )
        }</td>
          </tr>
        </table>
        """.trimIndent()
    }

    private suspend fun renderHtmlToPdf(
        context: Context,
        html: String,
        jobName: String,
        outputFile: File
    ) {
        withContext(Dispatchers.Main) {
            val webView = createConfiguredWebView(context)
            try {
                withTimeout(15_000L) {
                    loadHtmlIntoWebView(webView, html)
                    writePrintAdapterToFile(webView, jobName, outputFile)
                }
            } finally {
                runCatching { webView.stopLoading() }
                webView.destroy()
            }
        }
    }

    private fun createConfiguredWebView(context: Context): WebView =
        WebView(context).apply {
            configureInvoiceWebView(this)
        }

    private suspend fun loadHtmlIntoWebView(webView: WebView, html: String) {
        suspendCancellableCoroutine<Unit> { continuation ->
            continuation.invokeOnCancellation { runCatching { webView.stopLoading() } }
            webView.webViewClient = object : RestrictedInvoiceWebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    val target = view ?: return
                    target.postVisualStateCallback(
                        System.currentTimeMillis(),
                        object : WebView.VisualStateCallback() {
                            override fun onComplete(requestId: Long) {
                                if (continuation.isActive) {
                                    continuation.resume(Unit)
                                }
                            }
                        }
                    )
                }
            }
            webView.loadDataWithBaseURL("file:///", html, "text/html", "UTF-8", null)
        }
    }

    private suspend fun writePrintAdapterToFile(
        webView: WebView,
        jobName: String,
        outputFile: File
    ) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val adapter = webView.createPrintDocumentAdapter(jobName)
            adapter.onLayout(
                null,
                buildPrintAttributes(),
                null,
                object : PrintResultCallbackBridge.Layout() {
                    override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                        try {
                            val descriptor = ParcelFileDescriptor.open(
                                outputFile,
                                ParcelFileDescriptor.MODE_CREATE or
                                        ParcelFileDescriptor.MODE_TRUNCATE or
                                        ParcelFileDescriptor.MODE_READ_WRITE
                            )
                            adapter.onWrite(
                                arrayOf(PageRange.ALL_PAGES),
                                descriptor,
                                CancellationSignal(),
                                object : PrintResultCallbackBridge.Write() {
                                    override fun onWriteFinished(pages: Array<out PageRange>?) {
                                        runCatching { descriptor.close() }
                                        if (continuation.isActive) continuation.resume(Unit)
                                    }

                                    override fun onWriteFailed(error: CharSequence?) {
                                        runCatching { descriptor.close() }
                                        if (continuation.isActive) {
                                            continuation.resumeWithException(
                                                IllegalStateException(
                                                    error?.toString() ?: "PDF write failed."
                                                )
                                            )
                                        }
                                    }

                                    override fun onWriteCancelled() {
                                        runCatching { descriptor.close() }
                                        if (continuation.isActive) {
                                            continuation.resumeWithException(IllegalStateException("PDF write cancelled."))
                                        }
                                    }
                                }
                            )
                        } catch (error: Exception) {
                            if (continuation.isActive) continuation.resumeWithException(error)
                        }
                    }

                    override fun onLayoutFailed(error: CharSequence?) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                IllegalStateException(error?.toString() ?: "PDF layout failed.")
                            )
                        }
                    }

                    override fun onLayoutCancelled() {
                        if (continuation.isActive) {
                            continuation.resumeWithException(IllegalStateException("PDF layout cancelled."))
                        }
                    }
                },
                null
            )
        }
    }

    private fun buildPrintAttributes(): PrintAttributes =
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(pdfResolution)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

    private suspend fun validatePdfFile(file: File, bundle: InvoiceRenderBundle) {
        check(file.exists()) { "PDF file was not created." }
        check(file.length() > 128L) { "PDF file is blank." }
        val header = file.inputStream().use { input ->
            ByteArray(4).also { input.read(it) }.toString(Charsets.US_ASCII)
        }
        check(header.startsWith("%PDF")) { "Generated file is not a valid PDF." }
        check(bundle.document.invoiceNumber.isNotBlank()) { "Invoice identity missing." }
    }

    private fun buildTaxSummary(
        items: List<VoucherItem>,
        voucher: Voucher
    ): List<InvoiceTaxSummary> {
        return items.groupBy { "${it.hsnCode}|${it.gstRate}" }
            .entries
            .sortedBy { it.key }
            .map { (_, groupedItems) ->
                val first = groupedItems.first()
                val taxableValue = groupedItems.sumOf { it.taxableAmount }
                val cgstAmount = groupedItems.sumOf { it.cgstAmount }
                val sgstAmount = groupedItems.sumOf { it.sgstAmount }
                val igstAmount = groupedItems.sumOf { it.igstAmount }
                InvoiceTaxSummary(
                    hsnCode = first.hsnCode,
                    taxableValue = taxableValue,
                    cgstRate = if (!voucher.isIgst) first.gstRate / 2.0 else 0.0,
                    cgstAmount = cgstAmount,
                    sgstRate = if (!voucher.isIgst) first.gstRate / 2.0 else 0.0,
                    sgstAmount = sgstAmount,
                    igstRate = if (voucher.isIgst) first.gstRate else 0.0,
                    igstAmount = igstAmount,
                    totalTaxAmount = cgstAmount + sgstAmount + igstAmount
                )
            }
    }

    private fun resolvePaymentLabel(voucher: Voucher, extras: VoucherRenderExtras): String {
        return when {
            extras.isAdvance && voucher.type == "RECEIPT" -> "ADVANCE RECEIVED"
            extras.isAdvance && voucher.type == "PAYMENT" -> "ADVANCE PAID"
            voucher.paymentMode.normalizedPaymentMode() == "PART PAYMENT" -> "PART PAYMENT"
            voucher.paymentMode.normalizedPaymentMode() == "CREDIT" -> "CREDIT"
            else -> voucher.paymentMode.normalizedPaymentMode()
        }
    }

    private fun buildPaymentSummaryLabel(voucher: Voucher, extras: VoucherRenderExtras): String {
        return when {
            extras.isAdvance -> "Advance amount recorded for future adjustment."
            voucher.paymentMode.normalizedPaymentMode() == "PART PAYMENT" -> {
                val dueText =
                    extras.creditDueDate.takeIf { it.isNotBlank() }?.let(::formatDueDateText)
                "Part payment received: ${formatMoney(extras.partialAmountPaid)}. Balance due: ${
                    formatMoney(
                        extras.remainingCreditAmount
                    )
                }${dueText?.let { " by $it" } ?: ""}."
            }

            voucher.paymentMode.normalizedPaymentMode() == "CREDIT" -> {
                val dueText =
                    extras.creditDueDate.takeIf { it.isNotBlank() }?.let(::formatDueDateText)
                "Full amount on credit${dueText?.let { " due by $it" } ?: ""}."
            }

            else -> "Payment captured through ${resolvePaymentLabel(voucher, extras)}."
        }
    }

    private fun buildInvoiceFileStem(document: InvoiceDocument): String {
        val sequence = document.invoiceNumber.substringAfterLast('/').padStart(5, '0')
        val yearCode = document.financialYearCode.replace("/", "-")
        val prefix = when (document.voucher.type) {
            "PURCHASE" -> "PUR"
            "SALE_RETURN" -> "SRN"
            "PURCHASE_RETURN" -> "PRN"
            "PAYMENT" -> "PMT"
            "RECEIPT" -> "RCP"
            else -> "INV"
        }
        return "$prefix-$yearCode-$sequence"
    }

    fun shareInvoicePdf(
        context: Context,
        pdfFile: File
    ) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", pdfFile)
        ExportStorageManager.shareFile(
            context,
            ExportStorageManager.ExportResult(
                fileName = pdfFile.name,
                locationLabel = pdfFile.absolutePath,
                uri = uri,
                mimeType = "application/pdf"
            )
        )
    }

    fun shareInvoicePdfToWhatsApp(
        context: Context,
        pdfFile: File
    ) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            context.startActivity(
                Intent.createChooser(
                    intent.apply { setPackage(null) },
                    "Share Invoice"
                )
            )
        }
    }

    fun emailInvoicePdf(
        context: Context,
        pdfFile: File,
        recipient: String?,
        subject: String,
        body: String
    ) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(
                Intent.EXTRA_EMAIL,
                recipient?.takeIf { it.isNotBlank() }?.let { arrayOf(it) } ?: emptyArray<String>())
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(
                Intent.createChooser(intent, "Send Invoice Email")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: ActivityNotFoundException) {
            android.widget.Toast.makeText(
                context,
                "No email application found on this device.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    fun amountInWords(amount: Double): String {
        val isNegative = amount < -0.005
        val totalPaise = kotlin.math.round(abs(amount) * 100).toLong()
        val rupees = totalPaise / 100
        val paise = (totalPaise % 100).toInt()
        val prefix = if (isNegative) "INR Minus " else "INR "
        var result = "$prefix${numToWords(rupees).trim().ifBlank { "Zero" }}"
        if (paise > 0) {
            result += " and ${numToWords(paise.toLong()).trim()} Paise"
        }
        return "$result Only"
    }

    private fun loadVoucherExtras(db: AppDatabase, voucherId: String): VoucherRenderExtras {
        val cursor = db.openHelper.readableDatabase.query(
            """
            SELECT payment_mode, partial_amount_paid, partial_payment_submode, credit_due_date,
                   remaining_credit_amount, is_advance, advance_for,
                   COALESCE(NULLIF(reference_no, ''), NULLIF(referenceNo, ''), ''),
                   COALESCE(NULLIF(other_references, ''), '')
            FROM vouchers WHERE id = ?
            """.trimIndent(),
            arrayOf(voucherId)
        )
        cursor.use {
            return if (it.moveToFirst()) {
                VoucherRenderExtras(
                    paymentModeValue = it.getString(0).orEmpty(),
                    partialAmountPaid = it.getDouble(1),
                    partialPaymentSubmode = it.getString(2).orEmpty(),
                    creditDueDate = it.getString(3).orEmpty(),
                    remainingCreditAmount = it.getDouble(4),
                    isAdvance = it.getInt(5) == 1,
                    advanceFor = it.getString(6).orEmpty(),
                    referenceNo = it.getString(7).orEmpty(),
                    otherReferences = it.getString(8).orEmpty()
                )
            } else {
                VoucherRenderExtras()
            }
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun numToWords(n: Long): String {
        if (n == 0L) return ""
        return when {
            n < 20 -> ones[n.toInt()] + " "
            n < 100 -> tens[(n / 10).toInt()] + " " + numToWords(n % 10)
            n < 1000 -> ones[(n / 100).toInt()] + " Hundred " + numToWords(n % 100)
            n < 100000 -> numToWords(n / 1000) + "Thousand " + numToWords(n % 1000)
            n < 10000000 -> numToWords(n / 100000) + "Lakh " + numToWords(n % 100000)
            else -> numToWords(n / 10000000) + "Crore " + numToWords(n % 10000000)
        }
    }
}

fun configureInvoiceWebView(webView: WebView) {
    webView.settings.apply {
        allowFileAccess = true
        allowContentAccess = false
        @Suppress("DEPRECATION")
        allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        allowUniversalAccessFromFileURLs = false
        javaScriptEnabled = false
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        loadWithOverviewMode = true
        useWideViewPort = true
    }
}

open class RestrictedInvoiceWebViewClient : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: android.webkit.WebResourceRequest?
    ): Boolean = true

    @Deprecated("Deprecated in Java")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean = true
}

fun printInvoice(
    context: Context,
    pdfFile: File,
    voucherNo: String
) {
    val safeName = voucherNo.replace("/", "-")
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    printManager.print(
        safeName,
        PdfFilePrintAdapter(context.applicationContext, pdfFile, safeName),
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
    )
}

private class PdfFilePrintAdapter(
    private val context: Context,
    private val pdfFile: File,
    private val jobName: String
) : PrintDocumentAdapter() {

    private var lastAttributes: PrintAttributes? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        signal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: android.os.Bundle?
    ) {
        if (signal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        lastAttributes = newAttributes
        val pageCount = ParcelFileDescriptor.open(
            pdfFile,
            ParcelFileDescriptor.MODE_READ_ONLY
        ).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
        val info = PrintDocumentInfo.Builder(jobName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<PageRange>,
        destination: ParcelFileDescriptor,
        signal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        try {
            val isAllPages = pages.isEmpty() || pages.any {
                it.start == PageRange.ALL_PAGES.start && it.end == PageRange.ALL_PAGES.end
            }
            if (isAllPages) {
                ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                    pdfFile.inputStream().use { input -> input.copyTo(output) }
                }
                callback.onWriteFinished(pages)
                return
            }

            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val selectedIndices = (0 until renderer.pageCount).filter { idx ->
                        pages.any { range -> idx in range.start..range.end }
                    }
                    if (selectedIndices.isEmpty() || selectedIndices.size == renderer.pageCount) {
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                            pdfFile.inputStream().use { input -> input.copyTo(output) }
                        }
                        callback.onWriteFinished(pages)
                        return
                    }
                    val attrs = lastAttributes ?: PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    val outDoc = PrintedPdfDocument(context, attrs)
                    try {
                        selectedIndices.forEach { pageIndex ->
                            if (signal?.isCanceled == true) {
                                callback.onWriteCancelled()
                                return
                            }
                            renderer.openPage(pageIndex).use { page ->
                                val outPage = outDoc.startPage(pageIndex)
                                val bmp = Bitmap.createBitmap(
                                    outPage.info.pageWidth.coerceAtLeast(1),
                                    outPage.info.pageHeight.coerceAtLeast(1),
                                    Bitmap.Config.ARGB_8888
                                )
                                try {
                                    Canvas(bmp).drawColor(Color.WHITE)
                                    page.render(
                                        bmp,
                                        null,
                                        null,
                                        PdfRenderer.Page.RENDER_MODE_FOR_PRINT
                                    )
                                    outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                                } finally {
                                    bmp.recycle()
                                }
                                outDoc.finishPage(outPage)
                            }
                        }
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                            outDoc.writeTo(output)
                        }
                        callback.onWriteFinished(pages)
                    } finally {
                        outDoc.close()
                    }
                }
            }
        } catch (error: Exception) {
            callback.onWriteFailed(error.message)
        }
    }
}

fun shareInvoicePdf(
    context: Context,
    pdfFile: File
) = InvoiceGenerator.shareInvoicePdf(context, pdfFile)

fun shareInvoicePdfToWhatsApp(
    context: Context,
    pdfFile: File
) = InvoiceGenerator.shareInvoicePdfToWhatsApp(context, pdfFile)

private fun toFileUrl(path: String): String =
    if (path.startsWith("/")) "file://$path" else "file:///$path"

private fun formatMoney(value: Double): String =
    DecimalFormat("#,##0.00", java.text.DecimalFormatSymbols(Locale.US)).format(value)

private fun formatQty(value: Double): String =
    String.format(Locale.ENGLISH, "%.3f", value)

private fun String.normalizedPaymentMode(): String =
    trim().replace('_', ' ').uppercase(Locale.ENGLISH)

private fun rateLabel(value: Double): String =
    if (value <= 0.0) "" else if (value % 1.0 == 0.0) String.format(
        Locale.ENGLISH,
        "%.0f%%",
        value
    ) else String.format(Locale.ENGLISH, "%.2f%%", value)

private val dueDateInputFormatters = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE,
    DateTimeFormatter.ofPattern("dd-MM-uuuu"),
    DateTimeFormatter.ofPattern("dd/MM/uuuu"),
    DateTimeFormatter.ofPattern("d/M/uuuu"),
    DateTimeFormatter.ofPattern("dd-MMM-uuuu"),
    DateTimeFormatter.ofPattern("dd-MMM-uu"),
    DateTimeFormatter.ofPattern("dd MMM uuuu")
).map { it.withResolverStyle(ResolverStyle.STRICT) }

private val dueDateOutputFormatter = DateTimeFormatter.ofPattern("dd-MMM-yy", Locale.ENGLISH)

internal fun formatDueDateText(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    trimmed.toDoubleOrNull()?.let { num ->
        val date = when {
            num in 20000.0..80000.0 -> LocalDate.of(1899, 12, 30).plusDays(num.toLong())
            num > 1_000_000_000_000.0 -> Instant.ofEpochMilli(num.toLong())
                .atZone(ZoneId.systemDefault()).toLocalDate()

            num in 1_000_000_000.0..10_000_000_000.0 -> Instant.ofEpochMilli((num * 1000).toLong())
                .atZone(ZoneId.systemDefault()).toLocalDate()

            else -> null
        }
        if (date != null) return dueDateOutputFormatter.format(date)
    }
    for (formatter in dueDateInputFormatters) {
        val parsed = runCatching { LocalDate.parse(trimmed, formatter) }.getOrNull()
        if (parsed != null) return dueDateOutputFormatter.format(parsed)
    }
    return trimmed
}
