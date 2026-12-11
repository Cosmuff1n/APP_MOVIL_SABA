package com.example.appsaba.ui.home

import com.example.appsaba.domain.model.Parking
import org.junit.Assert.*
import org.junit.Test

class RemoteParkingFormTest {
    @Test fun createNormalizesAllEditableFields() {
        val details = RemoteParkingForm(name = " Centro ", address = " Calle 1 ",
            commune = " Santiago ", totalSpaces = "100", freeSpaces = "40", isActive = false).toDetails()
        assertEquals("Centro", details.name)
        assertEquals("Calle 1", details.address)
        assertEquals("Santiago", details.commune)
        assertEquals(100, details.totalSpaces)
        assertEquals(40, details.freeSpaces)
        assertFalse(details.isActive)
    }

    @Test fun editKeepsOriginalIdentityAndRevision() {
        val parking = Parking(id = -8, name = "Centro", address = "A", commune = "Santiago",
            totalSpaces = 50, freeSpaces = 20, remoteId = 7, revision = 3)
        val form = RemoteParkingForm(parking).copy(freeSpaces = "0")
        assertEquals(parking, form.original)
        assertEquals(3L, form.original?.revision)
        assertEquals(50, form.toDetails().totalSpaces)
        assertEquals(0, form.toDetails().freeSpaces)
    }

    @Test fun rejectsBlankName() {
        assertTrue(runCatching { RemoteParkingForm().toDetails() }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun rejectsNonNumericCapacity() {
        assertTrue(runCatching { RemoteParkingForm(name = "A", totalSpaces = "abc").toDetails() }
            .exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun rejectsFreeSpacesAboveCapacity() {
        assertTrue(runCatching { RemoteParkingForm(name = "A", totalSpaces = "2", freeSpaces = "3").toDetails() }
            .exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun rejectsNegativeCapacity() {
        assertTrue(runCatching { RemoteParkingForm(name = "A", totalSpaces = "-1").toDetails() }
            .exceptionOrNull() is IllegalArgumentException)
    }

    @Test fun rejectsTooLongAddress() {
        assertTrue(runCatching { RemoteParkingForm(name = "A", address = "X".repeat(256)).toDetails() }
            .exceptionOrNull() is IllegalArgumentException)
    }
}
