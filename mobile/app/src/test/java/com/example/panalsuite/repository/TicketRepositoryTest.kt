package com.example.panalsuite.repository

import com.example.panalsuite.model.Location
import com.example.panalsuite.model.RolePermissions
import com.example.panalsuite.model.TicketFilters
import com.example.panalsuite.model.TicketStatus
import com.example.panalsuite.model.Urgency
import com.example.panalsuite.model.Permissions
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.managementUser
import com.example.panalsuite.util.operatorUser
import com.example.panalsuite.util.otherCommonUser
import com.example.panalsuite.util.supervisorUser
import com.example.panalsuite.util.testUser
import com.example.panalsuite.model.Role
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TicketRepositoryTest {

    private val branch = Location(1, "Centro")

    @Before
    @After
    fun reset() {
        TicketRepository.restore(emptyList())
        RolePermissions.restore(emptyMap())
    }

    private fun create(
        owner: Long = commonUser.idUser,
        title: String = "Impresora",
        description: String = "No imprime",
        priority: Urgency = Urgency.Low
    ) = TicketRepository.createTicket(owner, title, "Hardware", priority, branch, description)

    // ---------- crear / consultar ----------

    @Test
    fun `createTicket trims text, starts as New and increments ids`() {
        val first = TicketRepository.createTicket(1, "  Falla  ", " Red ", Urgency.High, branch, "  sin internet ")
        val second = create()

        assertEquals("Falla", first.title)
        assertEquals("Red", first.category)
        assertEquals("sin internet", first.description)
        assertEquals(TicketStatus.New, first.status)
        assertNull(first.peopleInCharge)
        assertEquals(1L, first.idTicket)
        assertEquals(2L, second.idTicket)
    }

    @Test
    fun `getTicketsByUser returns only the owner tickets, newest first`() {
        val a = create(owner = 1)
        create(owner = 2)
        val c = create(owner = 1)

        assertEquals(listOf(c.idTicket, a.idTicket), TicketRepository.getTicketsByUser(1).map { it.idTicket })
    }

    @Test
    fun `getAllTickets is empty without ViewSystemTray`() {
        create()
        assertTrue(TicketRepository.getAllTickets(commonUser).isEmpty())
        assertEquals(1, TicketRepository.getAllTickets(operatorUser).size)
    }

    @Test
    fun `getTicketForUser only returns the ticket to its owner`() {
        val ticket = create(owner = 1)
        assertNotNull(TicketRepository.getTicketForUser(ticket.idTicket, 1))
        assertNull(TicketRepository.getTicketForUser(ticket.idTicket, 2))
    }

    @Test
    fun `getTicketForViewer allows the owner and staff but not other users`() {
        val ticket = create(owner = 1)
        assertNotNull(TicketRepository.getTicketForViewer(ticket.idTicket, commonUser))
        assertNotNull(TicketRepository.getTicketForViewer(ticket.idTicket, operatorUser))
        assertNull(TicketRepository.getTicketForViewer(ticket.idTicket, otherCommonUser))
    }

    // ---------- busqueda y filtros ----------

    @Test
    fun `search matches title or description ignoring case`() {
        create(title = "Impresora rota", description = "papel")
        create(title = "Mouse", description = "Cable ROTO")
        create(title = "Teclado", description = "ok")

        val found = TicketRepository.searchTicketsByUser(1, TicketFilters(query = "roto"))

        assertEquals(1, found.size)
        assertEquals("Mouse", found.single().title)
        assertEquals(2, TicketRepository.searchTicketsByUser(1, TicketFilters(query = "rot")).size)
    }

    @Test
    fun `search filters by status and priority`() {
        val high = create(priority = Urgency.High)
        create(priority = Urgency.Low)
        TicketRepository.changeStatus(high.idTicket, TicketStatus.Closed, operatorUser)

        val byStatus = TicketRepository.searchAllTickets(operatorUser, TicketFilters(statuses = setOf(TicketStatus.Closed)))
        val byPriority = TicketRepository.searchAllTickets(operatorUser, TicketFilters(priorities = setOf(Urgency.Low)))

        assertEquals(listOf(high.idTicket), byStatus.map { it.idTicket })
        assertEquals(1, byPriority.size)
        assertEquals(Urgency.Low, byPriority.single().priority)
    }

    @Test
    fun `search by date range excludes tickets outside and swaps reversed dates`() {
        create()
        val today = LocalDate.now()

        val future = TicketRepository.searchTicketsByUser(1, TicketFilters(fromDate = today.plusDays(1)))
        val past = TicketRepository.searchTicketsByUser(1, TicketFilters(toDate = today.minusDays(1)))
        val reversed = TicketRepository.searchTicketsByUser(
            1, TicketFilters(fromDate = today.plusDays(1), toDate = today.minusDays(1))
        )

        assertTrue(future.isEmpty())
        assertTrue(past.isEmpty())
        assertEquals(1, reversed.size)
    }

    @Test
    fun `searchAllTickets returns nothing for users without ViewSystemTray`() {
        create()
        assertTrue(TicketRepository.searchAllTickets(commonUser, TicketFilters()).isEmpty())
    }

    @Test
    fun `searchTicketsAssignedTo returns the tickets of that operator`() {
        val mine = create()
        create()
        TicketRepository.assignTicket(mine.idTicket, operatorUser, supervisorUser)

        val result = TicketRepository.searchTicketsAssignedTo(operatorUser.idUser, TicketFilters())

        assertEquals(listOf(mine.idTicket), result.map { it.idTicket })
    }

    // ---------- fijar ----------

    @Test
    fun `setPinned marks the ticket and getPinnedTicketsByUser lists it`() {
        val ticket = create()
        create()

        TicketRepository.setPinned(ticket.idTicket, true)
        TicketRepository.setPinned(999, true) // no existe: no pasa nada

        assertEquals(listOf(ticket.idTicket), TicketRepository.getPinnedTicketsByUser(1).map { it.idTicket })
        TicketRepository.setPinned(ticket.idTicket, false)
        assertTrue(TicketRepository.getPinnedTicketsByUser(1).isEmpty())
    }

    // ---------- estado ----------

    @Test
    fun `changeStatus updates the ticket and writes a history entry`() {
        val ticket = create()

        assertTrue(TicketRepository.changeStatus(ticket.idTicket, TicketStatus.InProgress, operatorUser))

        val updated = TicketRepository.getTicketForViewer(ticket.idTicket, operatorUser)!!
        assertEquals(TicketStatus.InProgress, updated.status)
        val entry = updated.developmentHistory.single()
        assertEquals("Status", entry.modifiedField)
        assertEquals("Pending", entry.previousValue)
        assertEquals("In Progress", entry.newValue)
        assertEquals(operatorUser.idUser, entry.idUser)
    }

    @Test
    fun `changeStatus is rejected without permission, for unknown ids or for the same status`() {
        val ticket = create()
        assertFalse(TicketRepository.changeStatus(ticket.idTicket, TicketStatus.Closed, commonUser))
        assertFalse(TicketRepository.changeStatus(999, TicketStatus.Closed, operatorUser))
        assertFalse(TicketRepository.changeStatus(ticket.idTicket, TicketStatus.New, operatorUser))
    }

    // ---------- asignacion ----------

    @Test
    fun `assignTicket sets the operator and records Unassigned as previous value`() {
        val ticket = create()

        assertTrue(TicketRepository.assignTicket(ticket.idTicket, operatorUser, supervisorUser))

        val updated = TicketRepository.getTicketForViewer(ticket.idTicket, supervisorUser)!!
        assertEquals(operatorUser.idUser, updated.peopleInCharge)
        val entry = updated.developmentHistory.single()
        assertEquals("Unassigned", entry.previousValue)
        assertEquals("Nombre10 Apellido10", entry.newValue)
    }

    @Test
    fun `reassigning uses the previous assignee name in the history`() {
        val ticket = create()
        val otherOperator = testUser(11, Role.Operator)
        TicketRepository.assignTicket(ticket.idTicket, operatorUser, supervisorUser)

        assertTrue(TicketRepository.assignTicket(ticket.idTicket, otherOperator, supervisorUser, "Ana Soto"))

        val last = TicketRepository.getTicketForViewer(ticket.idTicket, supervisorUser)!!.developmentHistory.last()
        assertEquals("Ana Soto", last.previousValue)
    }

    @Test
    fun `assignTicket rejects invalid cases`() {
        val ticket = create()
        assertFalse(TicketRepository.assignTicket(ticket.idTicket, operatorUser, operatorUser)) // sin Reassign
        assertFalse(TicketRepository.assignTicket(ticket.idTicket, commonUser, supervisorUser)) // no es operator
        assertFalse(TicketRepository.assignTicket(ticket.idTicket, testUser(12, Role.Operator, active = false), supervisorUser))
        assertFalse(TicketRepository.assignTicket(999, operatorUser, supervisorUser))
        TicketRepository.assignTicket(ticket.idTicket, operatorUser, supervisorUser)
        assertFalse(TicketRepository.assignTicket(ticket.idTicket, operatorUser, supervisorUser)) // ya asignado
    }

    @Test
    fun `releaseTicketsOf leaves the operator tickets unassigned`() {
        val mine = create()
        val other = create()
        TicketRepository.assignTicket(mine.idTicket, operatorUser, supervisorUser)

        TicketRepository.releaseTicketsOf(operatorUser.idUser, "Ana Soto", supervisorUser)

        val released = TicketRepository.getTicketForViewer(mine.idTicket, supervisorUser)!!
        assertNull(released.peopleInCharge)
        assertEquals("Unassigned", released.developmentHistory.last().newValue)
        assertTrue(TicketRepository.getTicketForViewer(other.idTicket, supervisorUser)!!.developmentHistory.isEmpty())
    }

    // ---------- comentarios ----------

    @Test
    fun `addComment adds a trimmed comment`() {
        val ticket = create()

        assertTrue(TicketRepository.addComment(ticket.idTicket, operatorUser, "  Revisando  "))

        val comment = TicketRepository.getTicketForViewer(ticket.idTicket, operatorUser)!!.commentary.single()
        assertEquals("Revisando", comment.text)
        assertEquals(operatorUser.idUser, comment.idUser)
    }

    @Test
    fun `addComment rejects no permission, blank text and unknown tickets`() {
        val ticket = create()
        assertFalse(TicketRepository.addComment(ticket.idTicket, commonUser, "hola"))
        assertFalse(TicketRepository.addComment(ticket.idTicket, operatorUser, "   "))
        assertFalse(TicketRepository.addComment(999, operatorUser, "hola"))
    }

    // ---------- sincronizacion con el servidor ----------

    @Test
    fun `upsert adds a new ticket and replaces an existing one`() {
        val ticket = create()
        TicketRepository.upsert(ticket.copy(title = "Nuevo titulo"))
        TicketRepository.upsert(ticket.copy(idTicket = 50, title = "Otro"))

        val all = TicketRepository.snapshot()
        assertEquals(2, all.size)
        assertEquals("Nuevo titulo", all.first { it.idTicket == ticket.idTicket }.title)
    }

    @Test
    fun `restore resets the id counters`() {
        val saved = create().copy(idTicket = 5)
        TicketRepository.restore(listOf(saved))

        assertEquals(6L, create().idTicket)
    }

    @Test
    fun `importTicket keeps status, dates and creates the comments`() {
        val date = LocalDateTime.of(2026, 1, 2, 3, 4)
        val imported = TicketRepository.importTicket(
            1, " Titulo ", "Red", Urgency.Critical, branch, " desc ",
            TicketStatus.Closed, date, date, 10,
            listOf(Triple(10L, " listo ", date))
        )

        assertEquals("Titulo", imported.title)
        assertEquals(TicketStatus.Closed, imported.status)
        assertEquals(10L, imported.peopleInCharge)
        assertEquals("listo", imported.commentary.single().text)
    }

    // ---------- estadisticas ----------

    @Test
    fun `getStats is null without the required permission`() {
        assertNull(TicketRepository.getStats(commonUser, Permissions.ViewDashboard))
    }

    @Test
    fun `getStats counts tickets by status, priority and operator`() {
        val critical = create(priority = Urgency.Critical)
        val closed = create(priority = Urgency.High)
        val assignedOpen = create(priority = Urgency.Low)
        TicketRepository.changeStatus(closed.idTicket, TicketStatus.Closed, operatorUser)
        TicketRepository.assignTicket(closed.idTicket, operatorUser, supervisorUser)
        TicketRepository.assignTicket(assignedOpen.idTicket, operatorUser, supervisorUser)

        val stats = TicketRepository.getStats(managementUser, Permissions.ViewDashboard)!!

        assertEquals(3, stats.total)
        assertEquals(2, stats.open)
        assertEquals(1, stats.closed)
        assertEquals(2, stats.assigned)
        assertEquals(1, stats.openUnassigned)
        assertEquals(1, stats.openCritical)
        assertEquals(3, stats.createdLast7Days)
        assertEquals(0L, stats.oldestOpenAgeDays)
        assertEquals(1, stats.byStatus[TicketStatus.Closed])
        assertEquals(1, stats.byPriority[Urgency.Critical])
        val load = stats.load.single()
        assertEquals(operatorUser.idUser, load.operatorId)
        assertEquals(1, load.open)
        assertEquals(1, load.closed)
        assertNotNull(critical)
    }
}
