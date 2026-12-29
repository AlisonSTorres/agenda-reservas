package com.portafolio.agenda.web.dto;

import com.portafolio.agenda.domain.booking.Booking;
import com.portafolio.agenda.domain.booking.BookingStatus;

import java.time.Instant;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        UUID serviceId,
        String customerName,
        String customerContact,
        Instant startsAt,
        Instant endsAt,
        BookingStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getService().getId(),
                booking.getCustomerName(),
                booking.getCustomerContact(),
                booking.getStartsAt(),
                booking.getEndsAt(),
                booking.getStatus(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}
