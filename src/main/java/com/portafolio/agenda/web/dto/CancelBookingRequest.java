package com.portafolio.agenda.web.dto;

import jakarta.validation.constraints.Size;

public record CancelBookingRequest(
        @Size(max = 255, message = "El motivo no puede superar 255 caracteres")
        String reason
) {
}
