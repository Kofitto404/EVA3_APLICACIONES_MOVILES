package com.example.panalsuite.repository

import android.content.Context
import com.example.panalsuite.model.Role
import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.api.UsersApiService
import com.example.panalsuite.remote.dto.UserDto
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.httpError
import com.example.panalsuite.util.testUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

// Se mockean el microservicio (UsersApiService), el Context y la sincronizacion.
class UserRemoteRepositoryTest {

    private val api = mockk<UsersApiService>()
    private val repository = UserRemoteRepository(mockk<Context>(relaxed = true), api)
    private val operator = testUser(10, Role.Operator)

    @Before
    fun setUp() {
        UserRepository.replaceAll(listOf(adminUser, operator, commonUser))
        mockkObject(SyncRepository, TicketRemoteRepository)
        coEvery { SyncRepository.refreshUsers() } returns ApiResult.Success(Unit)
        coEvery { TicketRemoteRepository.releaseTicketsOf(any(), any(), any()) } returns ApiResult.Success(Unit)
    }

    @After
    fun tearDown() = unmockkAll()

    private val created = UserDto(99, "Nuevo", "Usuario", "n@x.cl", "CommonUser", true)

    // ---------- create ----------

    @Test
    fun `create is not allowed for users without ManageUsers`() = runTest {
        assertEquals(UserError.NotAllowed, repository.create(commonUser, "A", "B", "a@b.cl", "1", Role.CommonUser))
        coVerify(exactly = 0) { api.createUser(any()) }
    }

    @Test
    fun `create requires name, last name and password`() = runTest {
        assertEquals(UserError.MissingFields, repository.create(adminUser, " ", "B", "a@b.cl", "1", Role.CommonUser))
        assertEquals(UserError.MissingFields, repository.create(adminUser, "A", "", "a@b.cl", "1", Role.CommonUser))
        assertEquals(UserError.MissingFields, repository.create(adminUser, "A", "B", "a@b.cl", "", Role.CommonUser))
    }

    @Test
    fun `create sends the trimmed data and refreshes the local users`() = runTest {
        coEvery { api.createUser(any()) } returns created

        val error = repository.create(adminUser, " Nuevo ", " Usuario ", " n@x.cl ", "clave", Role.CommonUser)

        assertNull(error)
        coVerify {
            api.createUser(match { it.name == "Nuevo" && it.email == "n@x.cl" && it.role == "CommonUser" && it.active == true })
        }
        coVerify { SyncRepository.refreshUsers() }
    }

    @Test
    fun `create sends a null email when it is blank`() = runTest {
        coEvery { api.createUser(any()) } returns created
        repository.create(adminUser, "A", "B", "   ", "1", Role.CommonUser)
        coVerify { api.createUser(match { it.email == null }) }
    }

    @Test
    fun `server errors are translated to UserError`() = runTest {
        suspend fun errorFor(failure: Throwable): UserError? {
            coEvery { api.createUser(any()) } throws failure
            return repository.create(adminUser, "A", "B", "a@b.cl", "1", Role.CommonUser)
        }

        assertEquals(UserError.Network, errorFor(IOException()))
        assertEquals(UserError.MissingFields, errorFor(httpError(400)))
        assertEquals(UserError.NotAllowed, errorFor(httpError(403)))
        assertEquals(UserError.NotFound, errorFor(httpError(404)))
        assertEquals(UserError.EmailTaken, errorFor(httpError(409, """{"message":"Correo repetido"}""")))
        assertEquals(
            UserError.LastAdministrator,
            errorFor(httpError(409, """{"message":"No puedes borrar al último administrador"}"""))
        )
        assertEquals(UserError.Server, errorFor(httpError(500)))
    }

    // ---------- update ----------

    @Test
    fun `update rejects missing permission, blank fields, unknown ids and self changes`() = runTest {
        assertEquals(UserError.NotAllowed, repository.update(commonUser, 10, "A", "B", "", "", Role.Operator, true))
        assertEquals(UserError.MissingFields, repository.update(adminUser, 10, "", "B", "", "", Role.Operator, true))
        assertEquals(UserError.NotFound, repository.update(adminUser, 555, "A", "B", "", "", Role.Operator, true))
        assertEquals(
            UserError.CannotModifySelf,
            repository.update(adminUser, adminUser.idUser, "A", "B", "", "", Role.CommonUser, true)
        )
    }

    @Test
    fun `update keeps the current password when the field is empty`() = runTest {
        coEvery { api.updateUser(any(), any()) } returns created

        val error = repository.update(adminUser, 10, "Ana", "Soto", "", "", Role.Operator, true)

        assertNull(error)
        coVerify { api.updateUser(10, match { it.password == null && it.name == "Ana" }) }
    }

    @Test
    fun `demoting an operator releases their tickets`() = runTest {
        coEvery { api.updateUser(any(), any()) } returns created

        repository.update(adminUser, 10, "Ana", "Soto", "", "", Role.CommonUser, true)

        coVerify { TicketRemoteRepository.releaseTicketsOf(10, "Nombre10 Apellido10", adminUser) }
        coVerify { SyncRepository.refreshUsers() }
    }

    // ---------- delete ----------

    @Test
    fun `delete rejects missing permission, unknown ids and self deletion`() = runTest {
        assertEquals(UserError.NotAllowed, repository.delete(commonUser, 10))
        assertEquals(UserError.NotFound, repository.delete(adminUser, 555))
        assertEquals(UserError.CannotModifySelf, repository.delete(adminUser, adminUser.idUser))
        coVerify(exactly = 0) { api.deleteUser(any()) }
    }

    @Test
    fun `delete removes the user, releases their tickets and refreshes`() = runTest {
        coEvery { api.deleteUser(10) } returns Unit

        val error = repository.delete(adminUser, 10)

        assertNull(error)
        coVerify { api.deleteUser(10) }
        coVerify { TicketRemoteRepository.releaseTicketsOf(10, "Nombre10 Apellido10", adminUser) }
    }

    @Test
    fun `delete returns the translated error when the server refuses`() = runTest {
        coEvery { api.deleteUser(10) } throws httpError(409, """{"message":"Último administrador"}""")
        assertEquals(UserError.LastAdministrator, repository.delete(adminUser, 10))
    }
}
