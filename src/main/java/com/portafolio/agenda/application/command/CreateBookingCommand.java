package com.portafolio.agenda.application.command;

import java.time.Instant;
import java.util.UUID;

public record CreateBookingCommand(
        UUID serviceId,
        String customerName,
        String customerContact,
        Instant startsAt
) {
}
