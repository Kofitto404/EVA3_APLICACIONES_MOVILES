package com.example.panalsuite.viewmodel

import com.example.panalsuite.remote.ApiResult
import com.example.panalsuite.repository.WeatherInfo
import com.example.panalsuite.repository.WeatherRepository
import com.example.panalsuite.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WeatherViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = mockk<WeatherRepository>()
    private val info = WeatherInfo(18.0, 7.5, 1, "Mayormente despejado")

    @Test
    fun `loads the weather of Santiago when created`() {
        coEvery { repository.getCurrentWeather(any(), any()) } returns ApiResult.Success(info)

        val viewModel = WeatherViewModel(repository)

        assertEquals(WeatherUiState.Success(info), viewModel.state.value)
        coVerify { repository.getCurrentWeather(-33.4489, -70.6693) }
    }

    @Test
    fun `exposes the error message when the call fails`() {
        coEvery { repository.getCurrentWeather(any(), any()) } returns ApiResult.Failure("Sin conexión", null)

        val viewModel = WeatherViewModel(repository)

        assertEquals(WeatherUiState.Error("Sin conexión"), viewModel.state.value)
    }

    @Test
    fun `load shows Loading while the request is in flight and then retries`() {
        coEvery { repository.getCurrentWeather(any(), any()) } returns ApiResult.Failure("Sin conexión", null)
        val viewModel = WeatherViewModel(repository)

        val gate = CompletableDeferred<ApiResult<WeatherInfo>>()
        coEvery { repository.getCurrentWeather(any(), any()) } coAnswers { gate.await() }
        viewModel.load()
        assertEquals(WeatherUiState.Loading, viewModel.state.value)

        gate.complete(ApiResult.Success(info))
        assertEquals(WeatherUiState.Success(info), viewModel.state.value)
    }
}
