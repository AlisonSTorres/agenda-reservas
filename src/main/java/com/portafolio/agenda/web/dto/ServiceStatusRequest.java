package com.portafolio.agenda.web.dto;

import jakarta.validation.constraints.NotNull;

public record ServiceStatusRequest(
        @NotNull(message = "El estado activo es obligatorio")
        Boolean active
) {
}
