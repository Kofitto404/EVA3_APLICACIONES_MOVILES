package com.example.panalsuite.repository

import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.remote.NO_CONNECTION_MESSAGE
import com.example.panalsuite.remote.api.WeatherApiService
import com.example.panalsuite.remote.dto.CurrentWeatherDto
import com.example.panalsuite.remote.dto.WeatherResponseDto
import com.example.panalsuite.util.httpError
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class WeatherRepositoryTest {

    private val api = mockk<WeatherApiService>()
    private val repository = WeatherRepository(api)

    private fun stubResponse(response: WeatherResponseDto) {
        coEvery { api.getCurrentWeather(any(), any(), any(), any()) } returns response
    }

    @Test
    fun `success maps the API response to WeatherInfo`() = runTest {
        stubResponse(WeatherResponseDto(CurrentWeatherDto("t", 21.5, 3, 12.0)))
        val result = repository.getCurrentWeather(-33.4, -70.6)
        assertEquals(ApiResult.Success(WeatherInfo(21.5, 12.0, 3, "Nublado")), result)
    }

    @Test
    fun `missing current block returns a failure`() = runTest {
        stubResponse(WeatherResponseDto(null))
        val result = repository.getCurrentWeather(0.0, 0.0)
        assertEquals(ApiResult.Failure("El servicio del clima no entregó datos", 0), result)
    }

    @Test
    fun `missing temperature returns a failure`() = runTest {
        stubResponse(WeatherResponseDto(CurrentWeatherDto("t", null, 1, 5.0)))
        val result = repository.getCurrentWeather(0.0, 0.0)
        assertEquals(ApiResult.Failure("El servicio del clima no entregó datos", 0), result)
    }

    @Test
    fun `missing code and wind use default values`() = runTest {
        stubResponse(WeatherResponseDto(CurrentWeatherDto("t", 10.0, null, null)))
        val info = (repository.getCurrentWeather(0.0, 0.0) as ApiResult.Success).data
        assertEquals(-1, info.weatherCode)
        assertEquals(0.0, info.windSpeed, 0.0)
        assertEquals("Sin información", info.description)
    }

    @Test
    fun `network error becomes a no connection failure`() = runTest {
        coEvery { api.getCurrentWeather(any(), any(), any(), any()) } throws IOException()
        assertEquals(ApiResult.Failure(NO_CONNECTION_MESSAGE, null), repository.getCurrentWeather(0.0, 0.0))
    }

    @Test
    fun `http error keeps the status code`() = runTest {
        coEvery { api.getCurrentWeather(any(), any(), any(), any()) } throws httpError(503)
        val result = repository.getCurrentWeather(0.0, 0.0) as ApiResult.Failure
        assertEquals(503, result.code)
    }

    @Test
    fun `describeWeatherCode translates WMO codes`() {
        assertEquals("Despejado", describeWeatherCode(0))
        assertEquals("Mayormente despejado", describeWeatherCode(1))
        assertEquals("Parcialmente nublado", describeWeatherCode(2))
        assertEquals("Nublado", describeWeatherCode(3))
        assertEquals("Niebla", describeWeatherCode(45))
        assertEquals("Niebla", describeWeatherCode(48))
        assertEquals("Llovizna", describeWeatherCode(53))
        assertEquals("Lluvia", describeWeatherCode(63))
        assertEquals("Nieve", describeWeatherCode(73))
        assertEquals("Chubascos", describeWeatherCode(81))
        assertEquals("Chubascos de nieve", describeWeatherCode(85))
        assertEquals("Tormenta", describeWeatherCode(95))
        assertEquals("Sin información", describeWeatherCode(-1))
        assertEquals("Sin información", describeWeatherCode(100))
    }
}
