package com.example.panalsuite.repository

import android.content.Context
import com.example.panalsuite.model.Location
import com.example.panalsuite.model.Role
import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.NetworkModule
import com.example.panalsuite.remote.api.TicketsApiService
import com.example.panalsuite.remote.api.UsersApiService
import com.example.panalsuite.remote.dto.CategoryDto
import com.example.panalsuite.remote.dto.LocationDto
import com.example.panalsuite.remote.dto.TeamDto
import com.example.panalsuite.remote.dto.UserDto
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.httpError
import com.example.panalsuite.util.ticketDto
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

// Se mockean los dos microservicios (UsersApiService y TicketsApiService); los repositorios locales son reales.
class SyncRepositoryTest {

    private val usersApi = mockk<UsersApiService>()
    private val ticketsApi = mockk<TicketsApiService>()
    private val context = mockk<Context>(relaxed = true)

    private val userDto = UserDto(1, "Ana", "Soto", "ana@x.cl", "Supervisor", true)

    @Before
    fun setUp() {
        mockkObject(NetworkModule, Persistence)
        every { NetworkModule.usersApi } returns usersApi
        every { NetworkModule.ticketsApi } returns ticketsApi
        every { Persistence.saveSession(any()) } just Runs

        UserRepository.replaceAll(emptyList())
        TeamRepository.restore(emptyList())
        TicketRepository.restore(emptyList())
        ParametersRepository.restore(listOf("Vieja"), listOf(Location(1, "Vieja")))
        Session.currentUser = null

        coEvery { usersApi.getUsers() } returns listOf(userDto)
        coEvery { usersApi.getTeams() } returns listOf(TeamDto(1, "Soporte", listOf(1)))
        coEvery { ticketsApi.getCategories() } returns listOf(CategoryDto(1, "Hardware"))
        coEvery { ticketsApi.getLocations() } returns listOf(LocationDto(1, "Centro"))
        coEvery { ticketsApi.getTickets() } returns listOf(ticketDto(id = 3))
    }

    @After
    fun tearDown() {
        Session.currentUser = null
        unmockkAll()
        UserRepository.replaceAll(emptyList())
        TeamRepository.restore(emptyList())
        TicketRepository.restore(emptyList())
    }

    @Test
    fun `refreshUsers replaces the local users with the server ones`() = runTest {
        val result = SyncRepository.refreshUsers()

        assertTrue(result is ApiResult.Success)
        val users = UserRepository(context).getUsers()
        assertEquals(listOf(1L), users.map { it.idUser })
        assertEquals(Role.Supervisor, users.single().role)
    }

    @Test
    fun `refreshUsers updates the logged in user with the new server data`() = runTest {
        Session.currentUser = adminUser.copy(idUser = 1, name = "Viejo")

        SyncRepository.refreshUsers()

        assertEquals("Ana", Session.currentUser!!.name)
    }

    @Test
    fun `refreshUsers keeps the session when the user is not in the server list`() = runTest {
        Session.currentUser = adminUser

        SyncRepository.refreshUsers()

        assertEquals(adminUser, Session.currentUser)
    }

    @Test
    fun `refreshUsers returns the failure and keeps the local users`() = runTest {
        UserRepository.replaceAll(listOf(adminUser))
        coEvery { usersApi.getUsers() } throws httpError(500, "")

        val result = SyncRepository.refreshUsers()

        assertTrue(result is ApiResult.Failure)
        assertEquals(500, (result as ApiResult.Failure).code)
        assertEquals(listOf(adminUser.idUser), UserRepository(context).getUsers().map { it.idUser })
    }

    @Test
    fun `refreshTeams replaces the local teams`() = runTest {
        assertTrue(SyncRepository.refreshTeams() is ApiResult.Success)
        assertEquals(listOf("Soporte"), TeamRepository.snapshot().map { it.name })
        assertEquals(listOf(1L), TeamRepository.snapshot().single().memberIds)
    }

    @Test
    fun `refreshTeams returns the failure`() = runTest {
        coEvery { usersApi.getTeams() } throws IOException()
        assertTrue(SyncRepository.refreshTeams() is ApiResult.Failure)
    }

    @Test
    fun `refreshParameters replaces categories and locations`() = runTest {
        assertTrue(SyncRepository.refreshParameters() is ApiResult.Success)
        assertEquals(listOf("Hardware"), ParametersRepository.getCategories())
        assertEquals(listOf(Location(1, "Centro")), ParametersRepository.getLocations())
    }

    @Test
    fun `refreshParameters stops at the first failure and keeps the local parameters`() = runTest {
        coEvery { ticketsApi.getCategories() } throws httpError(500, "")
        assertTrue(SyncRepository.refreshParameters() is ApiResult.Failure)
        coVerify(exactly = 0) { ticketsApi.getLocations() }

        coEvery { ticketsApi.getCategories() } returns listOf(CategoryDto(1, "Hardware"))
        coEvery { ticketsApi.getLocations() } throws IOException()
        assertTrue(SyncRepository.refreshParameters() is ApiResult.Failure)

        assertEquals(listOf("Vieja"), ParametersRepository.getCategories())
    }

    @Test
    fun `refreshTickets replaces the local tickets`() = runTest {
        assertTrue(SyncRepository.refreshTickets() is ApiResult.Success)
        assertEquals(listOf(3L), TicketRepository.snapshot().map { it.idTicket })
    }

    @Test
    fun `refreshTickets returns the failure`() = runTest {
        coEvery { ticketsApi.getTickets() } throws httpError(503, "")
        assertEquals(503, (SyncRepository.refreshTickets() as ApiResult.Failure).code)
    }

    @Test
    fun `refreshAll refreshes everything when the services answer`() = runTest {
        val result = SyncRepository.refreshAll()

        assertTrue(result is ApiResult.Success)
        assertEquals(1, UserRepository(context).getUsers().size)
        assertEquals(1, TeamRepository.snapshot().size)
        assertEquals(listOf("Hardware"), ParametersRepository.getCategories())
        assertEquals(1, TicketRepository.snapshot().size)
    }

    @Test
    fun `refreshAll does not insist on users-service when it is offline`() = runTest {
        coEvery { usersApi.getUsers() } throws IOException()

        val result = SyncRepository.refreshAll() as ApiResult.Failure

        assertNull(result.code)
        coVerify(exactly = 0) { usersApi.getTeams() }
        coVerify { ticketsApi.getTickets() }
    }

    @Test
    fun `refreshAll does not ask for tickets when tickets-service is offline`() = runTest {
        coEvery { ticketsApi.getCategories() } throws IOException()

        val result = SyncRepository.refreshAll()

        assertTrue(result is ApiResult.Failure)
        coVerify(exactly = 0) { ticketsApi.getTickets() }
    }

    @Test
    fun `refreshAll keeps going after a server error and reports it`() = runTest {
        coEvery { usersApi.getUsers() } throws httpError(500, "")

        val result = SyncRepository.refreshAll() as ApiResult.Failure

        assertEquals(500, result.code)
        coVerify { usersApi.getTeams() }
        assertEquals(1, TicketRepository.snapshot().size)
    }
}
