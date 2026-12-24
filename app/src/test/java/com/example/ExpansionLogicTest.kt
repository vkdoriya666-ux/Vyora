package com.example

import com.example.data.model.MysteryCase
import com.example.data.model.MysteryGameplayEngine
import com.example.data.model.VyoraCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpansionLogicTest {

    @Test
    fun buildClues_respectsMinimumAndMaximumClueCount() {
        val lowCase = MysteryCase(id = "c1", title = "Signal Zero", clueCount = 1L)
        assertEquals(2, MysteryGameplayEngine.buildClues(lowCase).size)

        val midCase = MysteryCase(id = "c2", title = "Echo Station", clueCount = 4L)
        val midClues = MysteryGameplayEngine.buildClues(midCase)
        assertEquals(4, midClues.size)
        assertEquals(0L, midClues.first().index)
        assertEquals(3L, midClues.last().index)

        val highCase = MysteryCase(id = "c3", title = "Deep Archive", clueCount = 99L)
        assertEquals(6, MysteryGameplayEngine.buildClues(highCase).size)
    }

    @Test
    fun buildHypotheses_alwaysHasSingleCorrectAnswer() {
        val mystery = MysteryCase(id = "case_alpha", title = "Orbital Vault", difficulty = "VANGUARD")
        val hypotheses = MysteryGameplayEngine.buildHypotheses(mystery)
        assertTrue(hypotheses.size >= 3)
        assertEquals(1, hypotheses.count { it.isCorrect })
    }

    @Test
    fun calculateComboBonus_scalesWithStreakAndCapsSafely() {
        assertEquals(1L, MysteryGameplayEngine.calculateComboBonus(streak = 0))
        assertEquals(2L, MysteryGameplayEngine.calculateComboBonus(streak = 3))
        assertEquals(3L, MysteryGameplayEngine.calculateComboBonus(streak = 5))
        assertEquals(4L, MysteryGameplayEngine.calculateComboBonus(streak = 50))
    }

    @Test
    fun catalog_hasValidMembershipPlansAndCreditPacks() {
        assertEquals(3, VyoraCatalog.membershipPlans.size)
        assertTrue(VyoraCatalog.membershipPlans.all { it.amountCents > 0L && it.perks.isNotEmpty() })
        assertEquals(3, VyoraCatalog.creditPacks.size)
        assertTrue(VyoraCatalog.creditPacks.all { it.credits > 0L && it.amountCents > 0L })
    }

    @Test
    fun orderFulfillmentHelper_resolvesTiersCreditsAndBalanceSafely() {
        assertEquals("NOVA", com.example.data.model.OrderFulfillmentHelper.resolveMembershipTier("tier_nova"))
        assertEquals("COSMIC", com.example.data.model.OrderFulfillmentHelper.resolveMembershipTier("tier_cosmic"))
        assertEquals("FOUNDER", com.example.data.model.OrderFulfillmentHelper.resolveMembershipTier("tier_founder"))
        assertEquals("NOVA", com.example.data.model.OrderFulfillmentHelper.resolveMembershipTier("tier_unknown"))

        val packOrder = com.example.data.model.OrderRequest(kind = "CREDITS", itemId = "pack_1200", priceCredits = 0L)
        assertEquals(1200L, com.example.data.model.OrderFulfillmentHelper.resolveCreditsToGrant(packOrder))

        assertEquals(750L, com.example.data.model.OrderFulfillmentHelper.computeNewCreditsAfterPurchase(1000L, 250L))
        assertEquals(null, com.example.data.model.OrderFulfillmentHelper.computeNewCreditsAfterPurchase(100L, 250L))
        assertEquals(50L, com.example.data.model.OrderFulfillmentHelper.computeNewCreditsAfterPurchase(50L, 0L))
    }

    @Test
    fun mediaChunking_splitsAndReassemblesLosslessly() {
        val small = "ABCD".repeat(100)
        assertTrue(com.example.core.MediaHelper.splitBase64IntoChunks(small).isEmpty())

        val large = "0123456789ABCDEF".repeat(25_000) // 400,000 chars
        val chunks = com.example.core.MediaHelper.splitBase64IntoChunks(large, chunkSize = 180_000)
        assertEquals(3, chunks.size)
        // Reassemble out of order to prove index sorting works
        val shuffled = listOf(2 to chunks[2], 0 to chunks[0], 1 to chunks[1])
        assertEquals(large, com.example.core.MediaHelper.reassembleBase64Chunks(shuffled))
    }
}
