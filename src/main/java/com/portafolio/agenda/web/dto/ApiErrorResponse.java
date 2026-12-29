package com.portafolio.agenda.web.dto;

public record ApiErrorResponse(
        String type,
        String title,
        int status,
        String detail,
        String code,
        String traceId
) {
}
