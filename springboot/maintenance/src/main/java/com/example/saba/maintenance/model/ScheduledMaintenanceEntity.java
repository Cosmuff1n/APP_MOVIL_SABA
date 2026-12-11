package com.example.saba.maintenance.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "scheduled_maintenance", schema = "maintenance")
public class ScheduledMaintenanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "parking_id", nullable = false)
    private long parkingId;
    
    @Column(name = "equipment_id", nullable = false)
    private long equipmentId;
    
    @Column(name = "equipment_name", nullable = false, length = 255)
    private String equipmentName;
    
    @Column(name = "client_key", nullable = false, unique = true, length = 36)
    private String clientKey;
    
    @Column(name = "previous_id", unique = true)
    private Long previousId;
    
    @Column(nullable = false, length = 150)
    private String title;
    
    @Column(nullable = false, length = 1000)
    private String notes;
    
    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;
    
    @Column(name = "interval_days", nullable = false)
    private int intervalDays;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;
    
    @Column(nullable = false)
    private boolean archived;
    
    @Version
    @Column(nullable = false)
    private Long revision;
    
    @Column(name = "updated_at", nullable = false)
    private long updatedAt;

    public enum Status {
        PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    }

    protected ScheduledMaintenanceEntity() {
    }

    public ScheduledMaintenanceEntity(long parkingId, long equipmentId, String equipmentName, String clientKey, Long previousId,
            String title, String notes, LocalDate date, int intervalDays, long now) {
        this.clientKey = clientKey;
        this.previousId = previousId;
        edit(parkingId, equipmentId, equipmentName, title, notes, date, intervalDays, now);
    }

    public void edit(long parkingId, long equipmentId, String equipmentName, String title, String notes, LocalDate date, int intervalDays, long now) {
        this.parkingId = parkingId;
        this.equipmentId = equipmentId;
        this.equipmentName = equipmentName;
        this.title = title;
        this.notes = notes;
        this.scheduledDate = date;
        this.intervalDays = intervalDays;
        this.updatedAt = now;
    }

    public void moveTo(Status target, long now) {
        status = target;
        updatedAt = now;
    }

    public void archive(long now) {
        moveTo(Status.CANCELLED, now);
        archived = true;
    }

    public Long getId() {
        return id;
    }

    public long getParkingId() {
        return parkingId;
    }

    public long getEquipmentId() {
        return equipmentId;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public String getClientKey() {
        return clientKey;
    }

    public Long getPreviousId() {
        return previousId;
    }

    public String getTitle() {
        return title;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public int getIntervalDays() {
        return intervalDays;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isArchived() {
        return archived;
    }

    public Long getRevision() {
        return revision;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
