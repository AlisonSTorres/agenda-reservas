package com.portafolio.agenda.domain.booking;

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
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking_audit")
public class BookingAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private BookingStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 20)
    private BookingStatus toStatus;

    @Column(name = "previous_starts_at")
    private Instant previousStartsAt;

    @Column(name = "new_starts_at")
    private Instant newStartsAt;

    @Column(nullable = false, length = 80)
    private String actor;

    @Column(length = 255)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected BookingAudit() {
    }

    private BookingAudit(Booking booking, AuditAction action, String actor) {
        this.booking = booking;
        this.action = action;
        this.actor = actor;
        this.occurredAt = Instant.now();
    }

    public static BookingAudit created(Booking booking, String actor) {
        BookingAudit audit = new BookingAudit(booking, AuditAction.BOOKING_CREATED, actor);
        audit.toStatus = BookingStatus.CONFIRMED;
        audit.newStartsAt = booking.getStartsAt();
        return audit;
    }

    public static BookingAudit rescheduled(
            Booking booking,
            Instant previousStartsAt,
            Instant newStartsAt,
            String actor
    ) {
        BookingAudit audit = new BookingAudit(booking, AuditAction.BOOKING_RESCHEDULED, actor);
        audit.fromStatus = BookingStatus.CONFIRMED;
        audit.toStatus = BookingStatus.CONFIRMED;
        audit.previousStartsAt = previousStartsAt;
        audit.newStartsAt = newStartsAt;
        return audit;
    }

    public static BookingAudit statusChanged(
            Booking booking,
            AuditAction action,
            BookingStatus fromStatus,
            BookingStatus toStatus,
            String actor,
            String reason
    ) {
        BookingAudit audit = new BookingAudit(booking, action, actor);
        audit.fromStatus = fromStatus;
        audit.toStatus = toStatus;
        audit.reason = reason;
        return audit;
    }

    public UUID getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public AuditAction getAction() {
        return action;
    }

    public BookingStatus getFromStatus() {
        return fromStatus;
    }

    public BookingStatus getToStatus() {
        return toStatus;
    }

    public Instant getPreviousStartsAt() {
        return previousStartsAt;
    }

    public Instant getNewStartsAt() {
        return newStartsAt;
    }

    public String getActor() {
        return actor;
    }

    public String getReason() {
        return reason;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
