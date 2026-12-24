package com.example

import com.example.core.VoiceNoteHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class SocialLogicTest {

    @Test
    fun formatDuration_handlesZeroAndMinutes() {
        assertEquals("0:00", VoiceNoteHelper.formatDuration(0L))
        assertEquals("0:00", VoiceNoteHelper.formatDuration(-500L))
        assertEquals("0:09", VoiceNoteHelper.formatDuration(9_400L))
        assertEquals("1:05", VoiceNoteHelper.formatDuration(65_000L))
        assertEquals("10:00", VoiceNoteHelper.formatDuration(600_000L))
    }

    @Test
    fun deterministicPairId_isOrderIndependent() {
        fun pairId(a: String, b: String): String = if (a <= b) "${a}_${b}" else "${b}_${a}"
        assertEquals(pairId("alice_1", "bob_2"), pairId("bob_2", "alice_1"))
        assertEquals("dm_${pairId("zoe", "adam")}", "dm_${pairId("adam", "zoe")}")
    }

    @Test
    fun toggleReaction_addsRemovesAndCleansEmptyEmoji() {
        fun toggle(current: Map<String, List<String>>, emoji: String, uid: String): Map<String, List<String>> {
            val copy = current.mapValues { it.value.toMutableList() }.toMutableMap()
            val list = copy.getOrPut(emoji) { mutableListOf() }
            if (uid in list) list.remove(uid) else list.add(uid)
            if (list.isEmpty()) copy.remove(emoji)
            return copy
        }
        val step1 = toggle(emptyMap(), "🔥", "u1")
        assertEquals(listOf("u1"), step1["🔥"])
        val step2 = toggle(step1, "🔥", "u2")
        assertEquals(listOf("u1", "u2"), step2["🔥"])
        val step3 = toggle(step2, "🔥", "u1")
        assertEquals(listOf("u2"), step3["🔥"])
        val step4 = toggle(step3, "🔥", "u2")
        assertEquals(emptyMap<String, List<String>>(), step4)
    }
}
