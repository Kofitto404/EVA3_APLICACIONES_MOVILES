package com.example.panalsuite.repository

import com.example.panalsuite.model.TicketStatus
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DemoDataTest {

    @Before
    fun setUp() {
        mockkObject(Persistence)
        every { Persistence.saveDemoLoaded(any()) } just Runs
        TicketRepository.restore(emptyList())
        TeamRepository.restore(emptyList())
        DemoData.loaded = false
    }

    @After
    fun tearDown() {
        unmockkAll()
        TicketRepository.restore(emptyList())
        TeamRepository.restore(emptyList())
        DemoData.loaded = false
    }

    @Test
    fun `load imports the demo tickets and teams and reports the counts`() {
        val result = DemoData.load()

        assertNotNull(result)
        assertTrue(result!!.first > 0)
        assertEquals(result.first, TicketRepository.snapshot().size)
        assertEquals(3, result.second)
        assertEquals(3, TeamRepository.snapshot().size)
        verify { Persistence.saveDemoLoaded(true) }
    }

    @Test
    fun `load creates tickets with their comments in a valid order`() {
        DemoData.load()

        val closed = TicketRepository.snapshot().filter { it.status == TicketStatus.Closed }
        assertTrue(closed.isNotEmpty())
        TicketRepository.snapshot().forEach { ticket ->
            assertTrue(ticket.commentary.all { it.idTicket == ticket.idTicket })
            assertTrue(ticket.commentary.all { !it.commentaryDate.isBefore(ticket.createdAt) })
        }
    }

    @Test
    fun `load only runs once`() {
        DemoData.load()
        val before = TicketRepository.snapshot().size

        assertNull(DemoData.load())
        assertEquals(before, TicketRepository.snapshot().size)
    }
}
