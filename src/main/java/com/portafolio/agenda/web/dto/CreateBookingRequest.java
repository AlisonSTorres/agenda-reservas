package com.portafolio.agenda.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateBookingRequest(
        @NotNull(message = "El servicio es obligatorio")
        UUID serviceId,
        @NotBlank(message = "El nombre del cliente es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String customerName,
        @Size(max = 150, message = "El contacto no puede superar 150 caracteres")
        String customerContact,
        @NotNull(message = "La fecha de inicio es obligatoria")
        Instant startsAt
) {
}
