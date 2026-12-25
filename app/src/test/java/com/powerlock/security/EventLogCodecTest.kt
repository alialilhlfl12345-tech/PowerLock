package com.powerlock.security

import com.powerlock.security.core.EventLogCodec
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.SecurityEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventLogCodecTest {

    @Test
    fun roundTripPreservesEventsSortedNewestFirst() {
        val events = listOf(
            SecurityEvent("1", 1000L, EventCategory.SYSTEM, EventSeverity.INFO, "BOOT_COMPLETED", "old"),
            SecurityEvent("2", 5000L, EventCategory.AUTH, EventSeverity.WARNING, "AUTH_FAILED", "bad pin"),
            SecurityEvent("3", 3000L, EventCategory.PROTECTION, EventSeverity.SUCCESS, "PROTECTION_ENABLED", "")
        )

        val encoded = EventLogCodec.encode(events)
        val decoded = EventLogCodec.decode(encoded)

        assertEquals(3, decoded.size)
        assertEquals("2", decoded[0].id)
        assertEquals("3", decoded[1].id)
        assertEquals("1", decoded[2].id)
        assertEquals(EventSeverity.WARNING, decoded[0].severity)
    }

    @Test
    fun decodeHandlesCorruptedJsonGracefully() {
        assertTrue(EventLogCodec.decode("not-json{{{").isEmpty())
        assertTrue(EventLogCodec.decode("").isEmpty())
        assertTrue(EventLogCodec.decode(null).isEmpty())
    }

    @Test
    fun encodeCapsToMaximumEventsLimit() {
        val oversized = (1..300).map { i ->
            SecurityEvent("id-$i", i.toLong() * 10L, EventCategory.SYSTEM, EventSeverity.INFO, "TEST", "")
        }
        val encoded = EventLogCodec.encode(oversized)
        val decoded = EventLogCodec.decode(encoded)
        assertEquals(EventLogCodec.MAX_EVENTS, decoded.size)
    }
}
