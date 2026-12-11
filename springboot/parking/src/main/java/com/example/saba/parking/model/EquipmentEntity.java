package com.example.saba.parking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "parking_equipment")
public class EquipmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parking_id", nullable = false)
    private ParkingEntity parking;
    
    @Column(nullable = false, length = 150)
    private String name;
    
    @Column(nullable = false, length = 100)
    private String type;
    
    @Column(nullable = false, length = 500)
    private String detail;
    
    @Column(nullable = false, length = 30)
    private String status;
    
    @Column(length = 500)
    private String problem;
    
    @Column(nullable = false)
    private boolean retired;
    
    @Version
    @Column(nullable = false)
    private Long revision;
    
    @Column(name = "updated_at", nullable = false)
    private long updatedAt;

    protected EquipmentEntity() {
    }

    public EquipmentEntity(ParkingEntity parking, String name, String type,
            String detail, String status, String problem, long updatedAt) {
        this.parking = parking;
        update(name, type, detail, status, problem, updatedAt);
    }

    public void update(String name, String type, String detail, String status,
            String problem, long updatedAt) {
        this.name = name;
        this.type = type;
        this.detail = detail;
        this.status = status;
        this.problem = problem;
        this.updatedAt = updatedAt;
    }

    public void retire(long updatedAt) {
        this.retired = true;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public ParkingEntity getParking() {
        return parking;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getDetail() {
        return detail;
    }

    public String getStatus() {
        return status;
    }

    public String getProblem() {
        return problem;
    }

    public boolean isRetired() {
        return retired;
    }

    public Long getRevision() {
        return revision;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
