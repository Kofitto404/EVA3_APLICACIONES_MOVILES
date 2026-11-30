package com.example.panalsuite.repository

import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.NetworkModule
import com.example.panalsuite.remote.api.TicketsApiService
import com.example.panalsuite.remote.dto.CategoryDto
import com.example.panalsuite.remote.dto.LocationDto
import com.example.panalsuite.remote.dto.NameRequestDto
import com.example.panalsuite.util.adminUser
import com.example.panalsuite.util.commonUser
import com.example.panalsuite.util.httpError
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
import org.junit.Before
import org.junit.Test
import java.io.IOException

// Se mockea tickets-service (TicketsApiService) y la sincronizacion: no se usa red real.
class ParametersRemoteRepositoryTest {

    private val api = mockk<TicketsApiService>()

    @Before
    fun setUp() {
        mockkObject(NetworkModule, SyncRepository)
        every { NetworkModule.ticketsApi } returns api
        coEvery { SyncRepository.refreshParameters() } returns ApiResult.Success(Unit)
        coEvery { api.getCategories() } returns listOf(CategoryDto(5, "Hardware"), CategoryDto(6, "Software"))
    }

    @After
    fun tearDown() = unmockkAll()

    // ---------- categorias ----------

    @Test
    fun `addCategory sends the trimmed name and refreshes the parameters`() = runTest {
        coEvery { api.createCategory(any()) } returns CategoryDto(9, "Redes")

        assertNull(ParametersRemoteRepository.addCategory(adminUser, "  Redes "))

        coVerify { api.createCategory(NameRequestDto("Redes")) }
        coVerify { SyncRepository.refreshParameters() }
    }

    @Test
    fun `addCategory is not allowed without ManageParameters and does not call the server`() = runTest {
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.addCategory(commonUser, "Redes"))
        coVerify(exactly = 0) { api.createCategory(any()) }
    }

    @Test
    fun `addCategory rejects a blank name before calling the server`() = runTest {
        assertEquals(ParamError.Empty, ParametersRemoteRepository.addCategory(adminUser, "   "))
        coVerify(exactly = 0) { api.createCategory(any()) }
    }

    @Test
    fun `server errors are translated to ParamError`() = runTest {
        coEvery { api.createCategory(any()) } throws httpError(409, """{"message":"Ya existe esa categoría"}""")
        assertEquals(ParamError.Duplicate, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(409, """{"message":"Debe quedar al menos una categoría"}""")
        assertEquals(ParamError.LastOne, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(400, """{"message":"Nombre vacío"}""")
        assertEquals(ParamError.Empty, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(403, "")
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(401, "")
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(404, "")
        assertEquals(ParamError.NotFound, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws httpError(500, "")
        assertEquals(ParamError.Server, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coEvery { api.createCategory(any()) } throws IOException("sin red")
        assertEquals(ParamError.Network, ParametersRemoteRepository.addCategory(adminUser, "A"))

        coVerify(exactly = 0) { SyncRepository.refreshParameters() }
    }

    @Test
    fun `renameCategory looks up the id by name and renames it`() = runTest {
        coEvery { api.renameCategory(any(), any()) } returns CategoryDto(6, "Aplicaciones")

        assertNull(ParametersRemoteRepository.renameCategory(adminUser, "Software", " Aplicaciones "))

        coVerify { api.renameCategory(6, NameRequestDto("Aplicaciones")) }
        coVerify { SyncRepository.refreshParameters() }
    }

    @Test
    fun `renameCategory validates permission, unknown name and lookup failure`() = runTest {
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.renameCategory(commonUser, "Software", "X"))
        assertEquals(ParamError.NotFound, ParametersRemoteRepository.renameCategory(adminUser, "Nada", "X"))

        coEvery { api.getCategories() } throws IOException()
        assertEquals(ParamError.Network, ParametersRemoteRepository.renameCategory(adminUser, "Software", "X"))
        coVerify(exactly = 0) { api.renameCategory(any(), any()) }
    }

    @Test
    fun `deleteCategory deletes by the id found for the name`() = runTest {
        coEvery { api.deleteCategory(any()) } returns Unit

        assertNull(ParametersRemoteRepository.deleteCategory(adminUser, "Hardware"))

        coVerify { api.deleteCategory(5) }
        coVerify { SyncRepository.refreshParameters() }
    }

    @Test
    fun `deleteCategory validates permission, unknown name and lookup failure`() = runTest {
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.deleteCategory(commonUser, "Hardware"))
        assertEquals(ParamError.NotFound, ParametersRemoteRepository.deleteCategory(adminUser, "Nada"))

        coEvery { api.getCategories() } throws httpError(500, "")
        assertEquals(ParamError.Server, ParametersRemoteRepository.deleteCategory(adminUser, "Hardware"))
        coVerify(exactly = 0) { api.deleteCategory(any()) }
    }

    // ---------- sucursales ----------

    @Test
    fun `addLocation renameLocation and deleteLocation call the matching endpoints`() = runTest {
        coEvery { api.createLocation(any()) } returns LocationDto(3, "Sur")
        coEvery { api.renameLocation(any(), any()) } returns LocationDto(3, "Poniente")
        coEvery { api.deleteLocation(any()) } returns Unit

        assertNull(ParametersRemoteRepository.addLocation(adminUser, " Sur "))
        assertNull(ParametersRemoteRepository.renameLocation(adminUser, 3, " Poniente "))
        assertNull(ParametersRemoteRepository.deleteLocation(adminUser, 3))

        coVerify { api.createLocation(NameRequestDto("Sur")) }
        coVerify { api.renameLocation(3, NameRequestDto("Poniente")) }
        coVerify { api.deleteLocation(3) }
        coVerify(exactly = 3) { SyncRepository.refreshParameters() }
    }

    @Test
    fun `location operations validate permission and blank names`() = runTest {
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.addLocation(commonUser, "X"))
        assertEquals(ParamError.Empty, ParametersRemoteRepository.renameLocation(adminUser, 1, " "))
        assertEquals(ParamError.NotAllowed, ParametersRemoteRepository.deleteLocation(commonUser, 1))

        coEvery { api.deleteLocation(any()) } throws httpError(404, "")
        assertEquals(ParamError.NotFound, ParametersRemoteRepository.deleteLocation(adminUser, 99))
    }
}
