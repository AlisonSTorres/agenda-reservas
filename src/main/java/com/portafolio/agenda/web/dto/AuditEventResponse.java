package com.portafolio.agenda.web.dto;

import com.portafolio.agenda.domain.booking.BookingAudit;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        UUID bookingId,
        String action,
        String fromStatus,
        String toStatus,
        Instant previousStartsAt,
        Instant newStartsAt,
        String actor,
        String reason,
        Instant occurredAt
) {
    public static AuditEventResponse from(BookingAudit audit) {
        return new AuditEventResponse(
                audit.getId(),
                audit.getBooking().getId(),
                audit.getAction().name(),
                audit.getFromStatus() == null ? null : audit.getFromStatus().name(),
                audit.getToStatus() == null ? null : audit.getToStatus().name(),
                audit.getPreviousStartsAt(),
                audit.getNewStartsAt(),
                audit.getActor(),
                audit.getReason(),
                audit.getOccurredAt()
        );
    }
}
