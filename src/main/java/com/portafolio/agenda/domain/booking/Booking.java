package com.portafolio.agenda.domain.booking;

import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.service.BusinessService;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private BusinessService service;

    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName;

    @Column(name = "customer_contact", length = 150)
    private String customerContact;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {
    }

    public Booking(
            BusinessService service,
            String customerName,
            String customerContact,
            Instant startsAt,
            Instant endsAt
    ) {
        this.service = Objects.requireNonNull(service, "service es obligatorio");
        this.customerName = requiredCustomerName(customerName);
        this.customerContact = normalizeOptional(customerContact);
        TimeInterval interval = new TimeInterval(startsAt, endsAt);
        this.startsAt = interval.start();
        this.endsAt = interval.end();
        this.status = BookingStatus.CONFIRMED;
    }

    public void reschedule(Instant newStartsAt, Instant newEndsAt) {
        ensureConfirmed();
        TimeInterval interval = new TimeInterval(newStartsAt, newEndsAt);
        this.startsAt = interval.start();
        this.endsAt = interval.end();
    }

    public boolean cancel() {
        if (status == BookingStatus.CANCELLED) {
            return false;
        }
        ensureConfirmed();
        status = BookingStatus.CANCELLED;
        return true;
    }

    public void complete() {
        ensureConfirmed();
        status = BookingStatus.COMPLETED;
    }

    public void markNoShow() {
        ensureConfirmed();
        status = BookingStatus.NO_SHOW;
    }

    public TimeInterval interval() {
        return new TimeInterval(startsAt, endsAt);
    }

    private void ensureConfirmed() {
        if (status != BookingStatus.CONFIRMED) {
            throw new DomainRuleViolationException(
                    "INVALID_STATUS_TRANSITION",
                    "Solo una reserva confirmada puede modificarse"
            );
        }
    }

    private static String requiredCustomerName(String value) {
        String normalized = normalizeOptional(value);
        if (normalized == null) {
            throw new DomainRuleViolationException(
                    "CUSTOMER_NAME_REQUIRED",
                    "El nombre del cliente es obligatorio"
            );
        }
        return normalized;
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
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

    public BusinessService getService() {
        return service;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerContact() {
        return customerContact;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
