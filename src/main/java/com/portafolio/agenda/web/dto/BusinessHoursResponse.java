package com.portafolio.agenda.web.dto;

import com.portafolio.agenda.domain.schedule.BusinessHours;

import java.time.LocalTime;

public record BusinessHoursResponse(
        int dayOfWeek,
        boolean closed,
        LocalTime opensAt,
        LocalTime closesAt
) {
    public static BusinessHoursResponse from(BusinessHours hours) {
        return new BusinessHoursResponse(
                hours.getDayOfWeek(),
                hours.isClosed(),
                hours.getOpensAt(),
                hours.getClosesAt()
        );
    }
}
