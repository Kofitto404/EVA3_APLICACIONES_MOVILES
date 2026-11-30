package com.example.panalsuite.repository

import com.example.panalsuite.model.Location
import com.example.panalsuite.model.TicketStatus
import com.example.panalsuite.model.Urgency
import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.NetworkModule
import com.example.panalsuite.remote.api.TicketsApiService
import com.example.panalsuite.remote.dto.AssignRequestDto
import com.example.panalsuite.remote.dto.PinRequestDto
import com.example.panalsuite.remote.dto.ReleaseRequestDto
import com.example.panalsuite.remote.dto.StatusRequestDto
import com.example.panalsuite.remote.toModel
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.httpError
import com.example.panalsuite.util.operatorUser
import com.example.panalsuite.util.supervisorUser
import com.example.panalsuite.util.ticketDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Se mockea el microservicio (TicketsApiService): estos tests no usan red real.
class TicketRemoteRepositoryTest {

    private val api = mockk<TicketsApiService>()
    private val branch = Location(1, "Centro")

    @Before
    fun setUp() {
        TicketRepository.restore(emptyList())
        mockkObject(NetworkModule)
        every { NetworkModule.ticketsApi } returns api
    }

    @After
    fun tearDown() {
        unmockkAll()
        TicketRepository.restore(emptyList())
    }

    @Test
    fun `create sends the ticket to the server and mirrors the response locally`() = runTest {
        coEvery { api.createTicket(any()) } returns ticketDto(id = 7, title = "Impresora")

        val result = TicketRemoteRepository.create(1, "  Impresora ", " Hardware ", Urgency.High, branch, " No imprime ")

        assertTrue(result is ApiResult.Success)
        assertEquals(listOf(7L), TicketRepository.snapshot().map { it.idTicket })
        coVerify {
            api.createTicket(
                match { it.title == "Impresora" && it.category == "Hardware" && it.priority == "High" && it.branchId == 1L }
            )
        }
    }

    @Test
    fun `create does not touch local data when the server fails`() = runTest {
        coEvery { api.createTicket(any()) } throws httpError(400, """{"message":"Título obligatorio"}""")

        val result = TicketRemoteRepository.create(1, "", "Hardware", Urgency.Low, branch, "x")

        assertEquals(ApiResult.Failure("Título obligatorio", 400), result)
        assertTrue(TicketRepository.snapshot().isEmpty())
    }

    @Test
    fun `changeStatus is denied locally for users without permission`() = runTest {
        val result = TicketRemoteRepository.changeStatus(1, TicketStatus.Closed, commonUser)

        assertEquals(403, (result as ApiResult.Failure).code)
        coVerify(exactly = 0) { api.changeStatus(any(), any()) }
    }

    @Test
    fun `changeStatus calls the server and updates the local copy`() = runTest {
        TicketRepository.upsert(ticketDto(id = 3).toModel())
        coEvery { api.changeStatus(3, StatusRequestDto("Closed", operatorUser.idUser)) } returns
                ticketDto(id = 3, status = "Closed")

        val result = TicketRemoteRepository.changeStatus(3, TicketStatus.Closed, operatorUser)

        assertTrue(result is ApiResult.Success)
        assertEquals(TicketStatus.Closed, TicketRepository.snapshot().single().status)
    }

    @Test
    fun `assign rejects a target that is not an active operator`() = runTest {
        val result = TicketRemoteRepository.assign(1, commonUser, supervisorUser, null)

        assertEquals(400, (result as ApiResult.Failure).code)
        coVerify(exactly = 0) { api.assignTicket(any(), any()) }
    }

    @Test
    fun `assign is denied for actors without Reassign`() = runTest {
        val result = TicketRemoteRepository.assign(1, operatorUser, operatorUser, null)
        assertEquals(403, (result as ApiResult.Failure).code)
    }

    @Test
    fun `assign sends the operator name and previous assignee`() = runTest {
        coEvery { api.assignTicket(any(), any()) } returns ticketDto(id = 4)

        val result = TicketRemoteRepository.assign(4, operatorUser, supervisorUser, "Ana Soto")

        assertTrue(result is ApiResult.Success)
        coVerify {
            api.assignTicket(
                4,
                AssignRequestDto(operatorUser.idUser, "Nombre10 Apellido10", "Ana Soto", supervisorUser.idUser)
            )
        }
    }

    @Test
    fun `addComment validates permission and blank text before calling the server`() = runTest {
        val denied = TicketRemoteRepository.addComment(1, commonUser, "hola")
        val blank = TicketRemoteRepository.addComment(1, operatorUser, "   ")

        assertEquals(403, (denied as ApiResult.Failure).code)
        assertEquals(ApiResult.Failure("El comentario está vacío", 400), blank)
        coVerify(exactly = 0) { api.addComment(any(), any()) }
    }

    @Test
    fun `addComment sends the trimmed text`() = runTest {
        coEvery { api.addComment(any(), any()) } returns ticketDto(id = 2)

        val result = TicketRemoteRepository.addComment(2, operatorUser, "  Revisado ")

        assertTrue(result is ApiResult.Success)
        coVerify { api.addComment(2, match { it.text == "Revisado" && it.authorId == operatorUser.idUser }) }
    }

    @Test
    fun `setPinned mirrors the pinned flag`() = runTest {
        coEvery { api.pinTicket(5, PinRequestDto(true)) } returns ticketDto(id = 5, pinned = true)

        TicketRemoteRepository.setPinned(5, true)

        assertTrue(TicketRepository.snapshot().single().pinned)
    }

    @Test
    fun `releaseTicketsOf upserts every returned ticket`() = runTest {
        coEvery { api.releaseTickets(ReleaseRequestDto(10, "Ana Soto", supervisorUser.idUser)) } returns
                listOf(ticketDto(id = 1), ticketDto(id = 2))

        val result = TicketRemoteRepository.releaseTicketsOf(10, "Ana Soto", supervisorUser)

        assertEquals(ApiResult.Success(Unit), result)
        assertEquals(2, TicketRepository.snapshot().size)
    }

    @Test
    fun `releaseTicketsOf returns the failure when the server is down`() = runTest {
        coEvery { api.releaseTickets(any()) } throws java.io.IOException()

        val result = TicketRemoteRepository.releaseTicketsOf(10, "Ana Soto", supervisorUser)

        assertTrue(result is ApiResult.Failure)
    }
}
