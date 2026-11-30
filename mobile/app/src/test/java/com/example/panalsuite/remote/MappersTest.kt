package com.example.panalsuite.remote

import com.example.panalsuite.model.Role
import com.example.panalsuite.model.TicketStatus
import com.example.panalsuite.model.Urgency
import com.example.panalsuite.remote.dto.CommentaryDto
import com.example.panalsuite.remote.dto.DevelopmentEntryDto
import com.example.panalsuite.remote.dto.EvidenceDto
import com.example.panalsuite.remote.dto.TeamDto
import com.example.panalsuite.remote.dto.UserDto
import com.example.panalsuite.util.ticketDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MappersTest {

    @Test
    fun `UserDto maps role and leaves the password empty`() {
        val user = UserDto(5, "Ana", "Soto", "ana@x.cl", "Operator", true).toModel()
        assertEquals(Role.Operator, user.role)
        assertEquals("", user.password)
        assertEquals("ana@x.cl", user.email)
    }

    @Test
    fun `UserDto with unknown role falls back to CommonUser`() {
        val user = UserDto(5, "Ana", "Soto", "ana@x.cl", "Hacker", false).toModel()
        assertEquals(Role.CommonUser, user.role)
        assertEquals(false, user.active)
    }

    @Test
    fun `TeamDto with null members gives an empty list`() {
        assertEquals(emptyList<Long>(), TeamDto(1, "Redes", null).toModel().memberIds)
        assertEquals(listOf(1L, 2L), TeamDto(1, "Redes", listOf(1, 2)).toModel().memberIds)
    }

    @Test
    fun `TicketDto maps basic fields and parses ISO dates`() {
        val ticket = ticketDto(id = 7, idUser = 3, status = "InProgress", priority = "High", pinned = true).toModel()
        assertEquals(7L, ticket.idTicket)
        assertEquals(3L, ticket.idUser)
        assertEquals(TicketStatus.InProgress, ticket.status)
        assertEquals(Urgency.High, ticket.priority)
        assertEquals(LocalDateTime.of(2026, 11, 26, 15, 4, 5), ticket.createdAt)
        assertEquals("Centro", ticket.branch.name)
        assertTrue(ticket.pinned)
    }

    @Test
    fun `TicketDto with null or unknown values uses safe defaults`() {
        val dto = ticketDto(status = "???", priority = null).copy(
            description = null, category = null, branch = null, createdAt = "no-es-fecha"
        )
        val ticket = dto.toModel()
        assertEquals(TicketStatus.New, ticket.status)
        assertEquals(Urgency.Low, ticket.priority)
        assertEquals("", ticket.description)
        assertEquals("", ticket.category)
        assertEquals(0L, ticket.branch.idLocation)
        assertNotNull(ticket.createdAt) // fecha invalida no revienta: usa "ahora"
        assertNull(ticket.team)
    }

    @Test
    fun `TicketDto maps comments and evidences with the ticket id`() {
        val dto = ticketDto(id = 9).copy(
            commentary = listOf(CommentaryDto(1, 2, "Listo", "2026-11-26T10:00:00")),
            evidences = listOf(EvidenceDto(1, 2, null, null, "2026-11-26T10:00:00"))
        )
        val ticket = dto.toModel()
        assertEquals(9L, ticket.commentary.single().idTicket)
        assertEquals("Listo", ticket.commentary.single().text)
        assertEquals("", ticket.evidences.single().url)
        assertEquals(9L, ticket.evidences.single().idTicket)
    }

    @Test
    fun `status history values are translated to display names`() {
        val dto = ticketDto().copy(
            developmentHistory = listOf(
                DevelopmentEntryDto(1, "Status", "New", "InProgress", 10, "2026-11-26T10:00:00"),
                DevelopmentEntryDto(2, "Assigned to", "Unassigned", "Ana Soto", 20, "2026-11-26T11:00:00"),
                DevelopmentEntryDto(3, "Status", "Raro", null, 10, null)
            )
        )
        val history = dto.toModel().developmentHistory
        assertEquals("Pending", history[0].previousValue)
        assertEquals("In Progress", history[0].newValue)
        assertEquals("Unassigned", history[1].previousValue) // otros campos no se traducen
        assertEquals("Raro", history[2].previousValue)       // estado desconocido se deja tal cual
        assertEquals("", history[2].newValue)
    }
}
