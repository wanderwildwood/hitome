package com.wanderwildwood.hitome

import org.junit.Assert.assertEquals
import org.junit.Test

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

    @Test fun `only Sky's first line, with a temperature, has the drawing`() {
        val sky = Glance.Section(Glance.SKY, null, listOf(Glance.Line("47°", "Partly cloudy", false), Glance.Line(null, "Rain likely from 4:00 PM", false)))
        val other = Glance.Section("a", null, listOf(Glance.Line("9:30", "Dentist", false)))
        assertEquals(listOf(true, false, false), SleepScreen.rows(listOf(sky, other)) { "x" }.map { it.sky })
    }

    @Test fun `Sky's line comes apart into words and the high and low`() {
        assertEquals("Partly cloudy" to "49° / 41°", SleepScreen.skyParts("Partly cloudy · 49° / 41°"))
        assertEquals("Fog" to null, SleepScreen.skyParts("Fog"))
        assertEquals(null to "49° / 41°", SleepScreen.skyParts("49° / 41°"))
        assertEquals(null to null, SleepScreen.skyParts(" "))
    }

    @Test fun `the clock's next look is the next minute, and the hour turns a minute past`() {
        val hour = 3_600_000L * 500_000
        assertEquals(hour + 60_000, ClockReceiver.next(hour))
        assertEquals(hour + 60_000, ClockReceiver.next(hour + 59_999))
        assertEquals(false, ClockReceiver.hourTurned(hour - 600_000, hour))
        assertEquals(true, ClockReceiver.hourTurned(hour - 600_000, hour + 60_000))
        assertEquals(false, ClockReceiver.hourTurned(hour + 60_000, hour + 120_000))
    }
}
