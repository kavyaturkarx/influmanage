package com.example.data.models

import androidx.annotation.Keep
import com.example.core.common.AppPreferencesRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class GrowthSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "YouTube",
    val snapshotDate: String = "",
    val followers: Long = 0L,
    val views: Long = 0L,
    val engagementRate: Double = 0.0,
    val postsCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandDeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandName: String = "",
    val contactName: String = "",
    val contactEmail: String = "",
    val campaignTitle: String = "",
    val platform: String = "YouTube",
    val deliverables: String = "",
    val stage: String = "Inquiry",
    val currencyCode: String = "INR",
    val dealAmount: Double = 0.0,
    val amountReceived: Double = 0.0,
    val dueDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val pendingAmount: Double
        get() = (dealAmount - amountReceived).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class FinanceEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "Income",
    val title: String = "",
    val category: String = "Brand Deal",
    val amount: Double = 0.0,
    val currencyCode: String = "INR",
    val entryDate: String = "",
    val paymentStatus: String = "Received",
    val counterparty: String = "",
    val notes: String = "",
    val linkedDealId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MonthlyCashflow(
    val monthKey: String,
    val label: String,
    val income: Double,
    val expense: Double
)

object BusinessOptions {
    val dealStages = listOf(
        "Inquiry",
        "Negotiation",
        "Contract Sent",
        "Signed",
        "In Production",
        "Submitted",
        "Revision",
        "Approved",
        "Paid"
    )

    val incomeCategories = listOf(
        "Brand Deal",
        "Ad Revenue",
        "Affiliate",
        "Sponsorship",
        "Digital Product",
        "Consulting",
        "Other"
    )

    val expenseCategories = listOf(
        "Equipment",
        "Software",
        "Editing",
        "Studio & Props",
        "Travel",
        "Marketing",
        "Taxes",
        "Other"
    )

    val growthPlatforms = listOf(
        "YouTube",
        "Instagram",
        "Facebook",
        "TikTok",
        "LinkedIn",
        "Podcast",
        "Blog"
    )

    fun nextStage(current: String): String {
        val idx = dealStages.indexOf(current)
        return if (idx in 0 until dealStages.lastIndex) dealStages[idx + 1] else current
    }

    fun formatMoney(amount: Double, currencyCode: String): String {
        val symbol = AppPreferencesRepository.currencySymbol(currencyCode)
        val locale = if (currencyCode == "INR") Locale("en", "IN") else Locale.US
        val nf = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            minimumFractionDigits = 0
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${nf.format(kotlin.math.abs(amount))}"
    }

    fun formatCount(value: Long): String =
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val monthNum = parts.getOrNull(1)?.toIntOrNull() ?: return monthKey
        val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return names.getOrNull(monthNum - 1) ?: monthKey
    }

    fun buildPlainTextInvoice(
        creatorName: String,
        creatorHandle: String,
        deal: BrandDeal
    ): String = buildString {
        appendLine("INVOICE SUMMARY — INFLUMANAGE")
        appendLine("────────────────────────────────")
        appendLine("From: $creatorName (@$creatorHandle)")
        appendLine("Bill To: ${deal.brandName}")
        if (deal.contactName.isNotBlank()) appendLine("Attn: ${deal.contactName}")
        if (deal.contactEmail.isNotBlank()) appendLine("Email: ${deal.contactEmail}")
        appendLine("────────────────────────────────")
        appendLine("Campaign: ${deal.campaignTitle}")
        appendLine("Platform: ${deal.platform}")
        if (deal.deliverables.isNotBlank()) appendLine("Deliverables: ${deal.deliverables}")
        appendLine("Stage: ${deal.stage}")
        if (deal.dueDate.isNotBlank()) appendLine("Due Date: ${deal.dueDate}")
        appendLine("────────────────────────────────")
        appendLine("Total Deal Value: ${formatMoney(deal.dealAmount, deal.currencyCode)}")
        appendLine("Amount Received:  ${formatMoney(deal.amountReceived, deal.currencyCode)}")
        appendLine("Balance Due:      ${formatMoney(deal.pendingAmount, deal.currencyCode)}")
        if (deal.notes.isNotBlank()) {
            appendLine("────────────────────────────────")
            appendLine("Notes: ${deal.notes}")
        }
    }.trim()
}
