package com.portafolio.agenda.application.command;

import java.time.Instant;

public record RescheduleBookingCommand(Instant startsAt) {
}
