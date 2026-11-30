package com.example.panalsuite.remote

import com.example.panalsuite.util.httpError
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class ApiResultTest {

    @Test
    fun `apiCall returns Success with the data`() = runTest {
        val result = apiCall { 42 }
        assertEquals(ApiResult.Success(42), result)
    }

    @Test
    fun `apiCall uses the message field of the server error body`() = runTest {
        val body = """{"status":409,"error":"Conflict","message":"El correo ya existe"}"""
        val result = apiCall<Unit> { throw httpError(409, body) }
        assertEquals(ApiResult.Failure("El correo ya existe", 409), result)
    }

    @Test
    fun `apiCall falls back to a generic message when the body is not JSON`() = runTest {
        val result = apiCall<Unit> { throw httpError(500, "<html>boom</html>") }
        assertEquals(ApiResult.Failure("Error del servidor (500)", 500), result)
    }

    @Test
    fun `apiCall maps IOException to no connection with null code`() = runTest {
        val result = apiCall<Unit> { throw IOException("timeout") }
        assertEquals(ApiResult.Failure(NO_CONNECTION_MESSAGE, null), result)
    }

    @Test
    fun `apiCall maps any other exception to unexpected response`() = runTest {
        val result = apiCall<Unit> { throw IllegalStateException("bad json") }
        assertEquals(ApiResult.Failure("Respuesta inesperada del servidor", 0), result)
    }

    @Test
    fun `apiCall rethrows CancellationException`() {
        assertThrows(CancellationException::class.java) {
            runBlocking { apiCall<Unit> { throw CancellationException("cancelled") } }
        }
    }
}
