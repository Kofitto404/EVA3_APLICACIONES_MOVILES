package com.example.panalsuite.repository

import com.example.panalsuite.model.Role
import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.api.UsersApiService
import com.example.panalsuite.remote.dto.LoginRequestDto
import com.example.panalsuite.remote.dto.UserDto
import com.example.panalsuite.util.httpError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthRepositoryTest {

    private val api = mockk<UsersApiService>()
    private val repository = AuthRepository(api)

    @Test
    fun `login trims the identifier and maps the user`() = runTest {
        coEvery { api.login(any()) } returns UserDto(3, "Ana", "Soto", "ana@x.cl", "Supervisor", true)

        val result = repository.login("  ana@x.cl  ", "secreto") as ApiResult.Success

        coVerify { api.login(LoginRequestDto("ana@x.cl", "secreto")) }
        assertEquals(Role.Supervisor, result.data.role)
        assertEquals(3L, result.data.idUser)
    }

    @Test
    fun `login propagates the server error`() = runTest {
        coEvery { api.login(any()) } throws httpError(401, """{"message":"Credenciales inválidas"}""")

        val result = repository.login("ana@x.cl", "mala")

        assertEquals(ApiResult.Failure("Credenciales inválidas", 401), result)
    }
}
