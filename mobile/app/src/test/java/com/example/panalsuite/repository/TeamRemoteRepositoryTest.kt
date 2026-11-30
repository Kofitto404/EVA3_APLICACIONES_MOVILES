package com.example.panalsuite.repository

import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.NetworkModule
import com.example.panalsuite.remote.api.UsersApiService
import com.example.panalsuite.remote.dto.TeamDto
import com.example.panalsuite.remote.dto.TeamRequestDto
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.httpError
import com.example.panalsuite.util.supervisorUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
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

// Se mockea users-service (UsersApiService) y la sincronizacion: no se usa red real.
class TeamRemoteRepositoryTest {

    private val api = mockk<UsersApiService>()

    @Before
    fun setUp() {
        mockkObject(NetworkModule, SyncRepository)
        every { NetworkModule.usersApi } returns api
        coEvery { SyncRepository.refreshTeams() } returns ApiResult.Success(Unit)
    }

    @After
    fun tearDown() = unmockkAll()

    @Test
    fun `create sends the trimmed name and distinct members, then refreshes the teams`() = runTest {
        coEvery { api.createTeam(any()) } returns TeamDto(1, "Soporte", listOf(1, 2))

        val result = TeamRemoteRepository.create(supervisorUser, " Soporte ", listOf(1, 1, 2))

        assertTrue(result is ApiResult.Success)
        coVerify { api.createTeam(TeamRequestDto("Soporte", listOf(1L, 2L))) }
        coVerify { SyncRepository.refreshTeams() }
    }

    @Test
    fun `update sends the data to the team id`() = runTest {
        coEvery { api.updateTeam(any(), any()) } returns TeamDto(4, "Redes", listOf(3))

        val result = TeamRemoteRepository.update(supervisorUser, 4, " Redes ", listOf(3, 3))

        assertTrue(result is ApiResult.Success)
        coVerify { api.updateTeam(4, TeamRequestDto("Redes", listOf(3L))) }
        coVerify { SyncRepository.refreshTeams() }
    }

    @Test
    fun `delete removes the team by id`() = runTest {
        coEvery { api.deleteTeam(any()) } returns Unit

        val result = TeamRemoteRepository.delete(supervisorUser, 4)

        assertTrue(result is ApiResult.Success)
        coVerify { api.deleteTeam(4) }
        coVerify { SyncRepository.refreshTeams() }
    }

    @Test
    fun `operations without ManageTeams fail with 403 and never reach the server`() = runTest {
        val expected = ApiResult.Failure("No tienes permiso para gestionar equipos", 403)

        assertEquals(expected, TeamRemoteRepository.create(commonUser, "A", emptyList()))
        assertEquals(expected, TeamRemoteRepository.update(commonUser, 1, "A", emptyList()))
        assertEquals(expected, TeamRemoteRepository.delete(commonUser, 1))

        coVerify(exactly = 0) { api.createTeam(any()) }
        coVerify(exactly = 0) { api.updateTeam(any(), any()) }
        coVerify(exactly = 0) { api.deleteTeam(any()) }
    }

    @Test
    fun `a server error is returned and the teams are not refreshed`() = runTest {
        coEvery { api.createTeam(any()) } throws httpError(409, """{"message":"Ya existe un equipo con ese nombre"}""")

        val result = TeamRemoteRepository.create(supervisorUser, "Soporte", emptyList())

        assertEquals(ApiResult.Failure("Ya existe un equipo con ese nombre", 409), result)
        coVerify(exactly = 0) { SyncRepository.refreshTeams() }
    }

    @Test
    fun `without connection the failure has no http code`() = runTest {
        coEvery { api.deleteTeam(any()) } throws IOException()

        val result = TeamRemoteRepository.delete(supervisorUser, 1) as ApiResult.Failure

        assertNull(result.code)
    }
}
