package com.portafolio.agenda.application.command;

import com.portafolio.agenda.domain.booking.BookingStatus;

import java.time.Instant;

public record BookingSearchQuery(
        Instant from,
        Instant to,
        String customer,
        BookingStatus status
) {
}
