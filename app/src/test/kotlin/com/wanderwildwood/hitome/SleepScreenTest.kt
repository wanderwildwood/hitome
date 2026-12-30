package com.wanderwildwood.hitome

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class SleepScreenTest {
    @Test fun `each app starts with a rule, and a heading is not counted`() {
        val rows = SleepScreen.rows(listOf(
            Glance.Section("a", "Today", listOf(Glance.Line("10:00", "Dentist", false), Glance.Line(null, "and 3 more", false, more = 3))),
            Glance.Section("b", null, listOf(Glance.Line(null, "34° now", true))),
        ))
        assertEquals(listOf("Today", "10:00 Dentist", "and 3 more", "34° now"), rows.map { it.text })
        assertEquals(listOf(true, false, false, true), rows.map { it.first })
        assertEquals(listOf(0, 1, 3, 1), rows.map { it.counts })
    }

    @Test fun `the next look is a minute past the hour, over midnight too`() {
        assertEquals(LocalDateTime.of(2026, 12, 31, 0, 1), HourReceiver.next(LocalDateTime.of(2026, 12, 30, 23, 0, 30)))
        assertEquals(LocalDateTime.of(2026, 12, 30, 11, 1), HourReceiver.next(LocalDateTime.of(2026, 12, 30, 10, 59)))
    }
}
