package com.example

import com.example.data.models.BrandDeal
import com.example.data.models.BusinessOptions
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerOptions
import com.example.data.models.StudioOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InflumanageUnitTest {

    @Test
    fun wordCountAndDurationCalculationsWork() {
        assertEquals(0L, StudioOptions.countWords("   "))
        assertEquals(5L, StudioOptions.countWords("Hook the viewer right away"))
        assertEquals(60L, StudioOptions.estimateSpeakingSeconds(140L))
        assertEquals("0s", StudioOptions.formatDuration(0L))
        assertEquals("45s", StudioOptions.formatDuration(45L))
        assertEquals("2m", StudioOptions.formatDuration(120L))
        assertEquals("2m 15s", StudioOptions.formatDuration(135L))
    }

    @Test
    fun plannerStatusProgressionCyclesCleanly() {
        assertEquals("Draft", PlannerOptions.nextStatus("Idea"))
        assertEquals("In Progress", PlannerOptions.nextStatus("Draft"))
        assertEquals("Ready", PlannerOptions.nextStatus("In Progress"))
        assertEquals("Published", PlannerOptions.nextStatus("Ready"))
        assertEquals("Idea", PlannerOptions.nextStatus("Published"))
    }

    @Test
    fun plannerDateHelpersAreConsistent() {
        val cells = PlannerDateUtils.buildMonthCells(2026, 11) // December 2026
        assertEquals(0, cells.size % 7)
        assertTrue(cells.contains("2026-12-01"))
        assertTrue(cells.contains("2026-12-31"))

        val week = PlannerDateUtils.buildWeekDates("2026-12-29")
        assertEquals(7, week.size)
        assertEquals("2026-12-28", week.first())
        assertEquals("2027-01-03", week.last())

        assertEquals("2027-01-01", PlannerDateUtils.shiftDays("2026-12-31", 1))
        assertEquals("10:30 AM", PlannerDateUtils.formatDisplayTime("10:30"))
        assertEquals("12:00 AM", PlannerDateUtils.formatDisplayTime("00:00"))
        assertEquals("6:45 PM", PlannerDateUtils.formatDisplayTime("18:45"))

        assertNotNull(PlannerDateUtils.computeTriggerMillis("2027-05-10", "14:00", 60))
        assertNull(PlannerDateUtils.computeTriggerMillis("invalid-date", "14:00", 60))
    }

    @Test
    fun brandDealPipelineAndPendingMathAreAccurate() {
        assertEquals("Negotiation", BusinessOptions.nextStage("Inquiry"))
        assertEquals("Paid", BusinessOptions.nextStage("Approved"))
        assertEquals("Paid", BusinessOptions.nextStage("Paid"))

        val deal = BrandDeal(
            brandName = "Luma Optics",
            campaignTitle = "Key Light Review",
            currencyCode = "INR",
            dealAmount = 45000.0,
            amountReceived = 15000.0,
            stage = "Signed"
        )
        assertEquals(30000.0, deal.pendingAmount, 0.001)

        val overpaid = deal.copy(amountReceived = 50000.0)
        assertEquals(0.0, overpaid.pendingAmount, 0.001)

        val invoice = BusinessOptions.buildPlainTextInvoice("Aarav Mehta", "aaravcreates", deal)
        assertTrue(invoice.contains("Luma Optics"))
        assertTrue(invoice.contains("Key Light Review"))
        assertTrue(invoice.contains("Balance Due"))
    }
}
