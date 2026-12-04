package com.pawrescue.app

import com.pawrescue.app.data.model.Status
import com.pawrescue.app.utils.Validation
import org.junit.Assert.*
import org.junit.Test

class PolicyTest {
    @Test
    fun statusAdvancesOneStep() {
        assertEquals(
            listOf("Diverifikasi", "Diproses", "Selesai", null),
            Status.order.map(Status::next),
        )
        assertNull(Status.next("tidak dikenal"))
    }

    @Test
    fun phoneSupportsLocalAndInternationalNumbers() {
        assertTrue(Validation.phone("+628123456789"))
        assertTrue(Validation.phone("08123456789"))
        assertFalse(Validation.phone("123"))
        assertFalse(Validation.phone("0812a3456789"))
    }

    @Test
    fun trimmedNamesHaveBounds() {
        assertFalse(Validation.name("  "))
        assertTrue(Validation.name(" Budi Santoso "))
        assertFalse(Validation.name("x".repeat(81)))
    }

    @Test
    fun descriptionBounds() {
        assertFalse(Validation.description(" luka "))
        assertTrue(Validation.description("Kucing terluka"))
        assertFalse(Validation.description("x".repeat(1201)))
    }

    @Test
    fun pointBounds() {
        assertTrue(Validation.point(-6.2, 106.8))
        assertFalse(Validation.point(99.0, 0.0))
        assertFalse(Validation.point(0.0, Double.NaN))
    }
}
