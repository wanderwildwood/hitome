package com.wanderwildwood.hitome

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class SleepScreenTest {
    @Test fun `each app has one heading, its own or its name`() {
        val rows = SleepScreen.rows(listOf(
            Glance.Section("a", "Groceries", listOf(Glance.Line("10:00", "Dentist", false), Glance.Line(null, "and 3 more", false, more = 3))),
            Glance.Section("b", null, listOf(Glance.Line(null, "34° now", true))),
        )) { "Weather" }
        assertEquals(listOf("Groceries", null, "Weather"), rows.map { it.heading })
        assertEquals(listOf("10:00", null, null), rows.map { it.lead })
        assertEquals(listOf(1, 3, 1), rows.map { it.counts })
    }

    @Test fun `the next look is a minute past the hour, over midnight too`() {
        assertEquals(LocalDateTime.of(2026, 12, 31, 0, 1), HourReceiver.next(LocalDateTime.of(2026, 12, 30, 23, 0, 30)))
        assertEquals(LocalDateTime.of(2026, 12, 30, 11, 1), HourReceiver.next(LocalDateTime.of(2026, 12, 30, 10, 59)))
    }
}
