package com.portafolio.agenda.web;

import com.portafolio.agenda.application.command.ConfigureBusinessHoursCommand;
import com.portafolio.agenda.application.service.BusinessHoursApplicationService;
import com.portafolio.agenda.web.dto.BusinessHoursRequest;
import com.portafolio.agenda.web.dto.BusinessHoursResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/business-hours")
@Validated
public class BusinessHoursController {

    private final BusinessHoursApplicationService businessHoursApplicationService;

    public BusinessHoursController(BusinessHoursApplicationService businessHoursApplicationService) {
        this.businessHoursApplicationService = businessHoursApplicationService;
    }

    @GetMapping
    public List<BusinessHoursResponse> list() {
        return businessHoursApplicationService.list().stream()
                .map(BusinessHoursResponse::from)
                .toList();
    }

    @PutMapping("/{day}")
    public BusinessHoursResponse configure(
            @PathVariable @Min(1) @Max(7) int day,
            @Valid @RequestBody BusinessHoursRequest request
    ) {
        return BusinessHoursResponse.from(businessHoursApplicationService.configure(
                day,
                new ConfigureBusinessHoursCommand(request.closed(), request.opensAt(), request.closesAt())
        ));
    }
}
