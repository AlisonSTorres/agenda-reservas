package com.portafolio.agenda.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record BusinessHoursRequest(
        @NotNull(message = "El indicador de cierre es obligatorio")
        Boolean closed,
        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime opensAt,
        @JsonFormat(pattern = "HH:mm:ss")
        LocalTime closesAt
) {
}
