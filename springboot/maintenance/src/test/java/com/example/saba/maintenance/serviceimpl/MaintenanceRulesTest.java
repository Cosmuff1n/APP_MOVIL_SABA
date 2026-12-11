package com.example.saba.maintenance.serviceimpl;

import com.example.saba.maintenance.model.ScheduledMaintenanceEntity.Status;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaintenanceRulesTest {
    @Test void oneTimeHasNoSuccessor() {
        var date = LocalDate.of(2026, 12, 11);
        assertTrue(MaintenanceRules.nextDate(date, 0, date).isEmpty());
    }
    @Test void recurrenceRemainsAnchoredToSchedule() {
        assertEquals(LocalDate.of(2027, 1, 1), MaintenanceRules.nextDate(
                LocalDate.of(2026, 12, 11), 7, LocalDate.of(2026, 12, 30)).orElseThrow());
    }
    @Test void earlyCompletionDoesNotMoveAnchor() {
        assertEquals(LocalDate.of(2026, 12, 18), MaintenanceRules.nextDate(
                LocalDate.of(2026, 12, 11), 7, LocalDate.of(2026, 12, 1)).orElseThrow());
    }
    @Test void invalidIntervalAndDateBoundary() {
        var date = LocalDate.of(2100, 12, 31);
        assertThrows(IllegalArgumentException.class, () -> MaintenanceRules.nextDate(date, 366, date));
        assertTrue(MaintenanceRules.nextDate(date, 7, date).isEmpty());
    }
    @Test void rejectsSkippingExecutionAndTerminalTransitions() {
        assertTrue(MaintenanceRules.canMove(Status.PENDING, Status.IN_PROGRESS));
        assertFalse(MaintenanceRules.canMove(Status.PENDING, Status.COMPLETED));
        assertTrue(MaintenanceRules.canMove(Status.IN_PROGRESS, Status.COMPLETED));
        assertFalse(MaintenanceRules.canMove(Status.COMPLETED, Status.CANCELLED));
        assertFalse(MaintenanceRules.canMove(Status.CANCELLED, Status.IN_PROGRESS));
    }
}
