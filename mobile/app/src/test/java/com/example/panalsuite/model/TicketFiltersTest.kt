package com.example.panalsuite.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TicketFiltersTest {

    @Test
    fun `default filters are not active`() {
        val filters = TicketFilters()
        assertFalse(filters.isActive)
        assertFalse(filters.hasAdvancedFilters)
    }

    @Test
    fun `a blank query is not active`() {
        assertFalse(TicketFilters(query = "   ").isActive)
    }

    @Test
    fun `a text query activates the filters but is not advanced`() {
        val filters = TicketFilters(query = "red")
        assertTrue(filters.isActive)
        assertFalse(filters.hasAdvancedFilters)
    }

    @Test
    fun `status priority and dates are advanced filters`() {
        assertTrue(TicketFilters(statuses = setOf(TicketStatus.Closed)).hasAdvancedFilters)
        assertTrue(TicketFilters(priorities = setOf(Urgency.High)).hasAdvancedFilters)
        assertTrue(TicketFilters(fromDate = LocalDate.now()).hasAdvancedFilters)
        assertTrue(TicketFilters(toDate = LocalDate.now()).isActive)
    }
}
