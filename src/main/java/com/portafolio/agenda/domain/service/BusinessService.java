package com.portafolio.agenda.domain.service;

import com.portafolio.agenda.domain.DomainRuleViolationException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "services")
public class BusinessService {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BusinessService() {
    }

    public BusinessService(String name, int durationMinutes) {
        this.name = requiredName(name);
        this.durationMinutes = validDuration(durationMinutes);
        this.active = true;
    }

    public void rename(String newName) {
        this.name = requiredName(newName);
    }

    public void changeDuration(int newDurationMinutes) {
        this.durationMinutes = validDuration(newDurationMinutes);
    }

    public void changeActive(boolean active) {
        this.active = active;
    }

    private static String requiredName(String value) {
        if (value == null || value.isBlank()) {
            throw new DomainRuleViolationException(
                    "SERVICE_NAME_REQUIRED",
                    "El nombre del servicio es obligatorio"
            );
        }
        return value.trim();
    }

    private static int validDuration(int value) {
        if (value <= 0) {
            throw new DomainRuleViolationException(
                    "INVALID_DURATION",
                    "La duración debe ser mayor que cero"
            );
        }
        return value;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
