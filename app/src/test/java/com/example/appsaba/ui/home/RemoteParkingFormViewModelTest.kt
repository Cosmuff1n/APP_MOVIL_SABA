@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
package com.example.appsaba.ui.home

import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.ParkingDetails
import com.example.appsaba.domain.repository.ParkingRepository
import com.example.appsaba.domain.repository.ServiceRepository
import com.example.appsaba.testing.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RemoteParkingFormViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val parkings = mockk<ParkingRepository>(relaxed = true)
    private val services = mockk<ServiceRepository>(relaxed = true)
    private fun createModel(): HomeViewModel {
        every { parkings.observeRemote() } returns flowOf(emptyList())
        every { parkings.observeActive() } returns flowOf(emptyList())
        every { services.observeByParking(any()) } returns flowOf(emptyList())
        return HomeViewModel(parkings, services)
    }

    @Test fun saveValidCreateClearsForm() = runTest {
        val model = createModel()
        val details = ParkingDetails("Centro", "A", "Santiago", 80, 12)
        coEvery { parkings.createRemoteDetails("token", details) } returns true
        model.setRemoteToken("token"); runCurrent()
        model.openRemoteParkingForm()
        model.changeRemoteParkingForm { it.copy(name = "Centro", address = "A", commune = "Santiago", totalSpaces = "80", freeSpaces = "12") }
        model.saveRemoteParkingForm(); runCurrent()
        coVerify(exactly = 1) { parkings.createRemoteDetails("token", details) }
        assertNull(model.uiState.value.remoteParkingForm)
    }

    @Test fun invalidFormDoesNotCallBackend() = runTest {
        val model = createModel()
        model.setRemoteToken("token"); runCurrent()
        model.openRemoteParkingForm()
        model.saveRemoteParkingForm(); runCurrent()
        assertNotNull(model.uiState.value.remoteParkingFormError)
        coVerify(exactly = 0) { parkings.createRemoteDetails(any(), any()) }
    }

    @Test fun failedEditKeepsDraftAndOriginalRevision() = runTest {
        val model = createModel()
        val parking = Parking(id = -8, name = "Antes", address = "A", remoteId = 7, revision = 3)
        coEvery { parkings.updateRemoteDetails("token", parking, any()) } throws IllegalStateException("offline")
        model.setRemoteToken("token"); runCurrent()
        model.openRemoteParkingForm(parking)
        model.changeRemoteParkingForm { it.copy(name = "Despues") }
        model.saveRemoteParkingForm(); runCurrent()
        assertEquals("Despues", model.uiState.value.remoteParkingForm?.name)
        assertEquals(3L, model.uiState.value.remoteParkingForm?.original?.revision)
    }
}
