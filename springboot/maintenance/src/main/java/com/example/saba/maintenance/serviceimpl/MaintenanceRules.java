package com.example.saba.maintenance.serviceimpl;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import com.example.saba.maintenance.model.ScheduledMaintenanceEntity.Status;

final class MaintenanceRules {

    private MaintenanceRules() {
    }

    static boolean canMove(Status from, Status to) {
        return switch (from) {
            case PENDING ->
                to == Status.IN_PROGRESS || to == Status.CANCELLED;
            case IN_PROGRESS ->
                to == Status.COMPLETED || to == Status.CANCELLED;
            case COMPLETED, CANCELLED ->
                false;
        };
    }

    // Anchor to original calendar; skip missed intervals, never create a backlog of duplicates.
    static Optional<LocalDate> nextDate(LocalDate scheduled, int intervalDays, LocalDate today) {
        if (intervalDays < 0 || intervalDays > 365) {
            throw new IllegalArgumentException("intervalDays");
        }
        if (intervalDays == 0) {
            return Optional.empty();
        }
        long elapsed = Math.max(0L, ChronoUnit.DAYS.between(scheduled, today));
        LocalDate next = scheduled.plusDays((elapsed / intervalDays + 1L) * intervalDays);
        return next.getYear() > 2100 ? Optional.empty() : Optional.of(next);
    }
}
