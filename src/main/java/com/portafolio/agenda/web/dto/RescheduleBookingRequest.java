package com.portafolio.agenda.web.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record RescheduleBookingRequest(
        @NotNull(message = "La nueva fecha de inicio es obligatoria")
        Instant startsAt
) {
}
