package com.portafolio.agenda.application.command;

import java.time.LocalTime;

public record ConfigureBusinessHoursCommand(
        boolean closed,
        LocalTime opensAt,
        LocalTime closesAt
) {
}
