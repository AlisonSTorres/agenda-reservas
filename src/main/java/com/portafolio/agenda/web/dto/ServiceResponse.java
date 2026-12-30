package com.portafolio.agenda.web.dto;

import com.portafolio.agenda.domain.service.BusinessService;

import java.time.Instant;
import java.util.UUID;

public record ServiceResponse(
        UUID id,
        String name,
        int durationMinutes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static ServiceResponse from(BusinessService service) {
        return new ServiceResponse(
                service.getId(),
                service.getName(),
                service.getDurationMinutes(),
                service.isActive(),
                service.getCreatedAt(),
                service.getUpdatedAt()
        );
    }
}
