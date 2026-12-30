package com.portafolio.agenda.web;

import com.portafolio.agenda.application.command.ChangeServiceStatusCommand;
import com.portafolio.agenda.application.command.CreateServiceCommand;
import com.portafolio.agenda.application.service.BusinessServiceApplicationService;
import com.portafolio.agenda.web.dto.CreateServiceRequest;
import com.portafolio.agenda.web.dto.ServiceResponse;
import com.portafolio.agenda.web.dto.ServiceStatusRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/services")
@Validated
public class ServiceController {

    private final BusinessServiceApplicationService serviceApplicationService;

    public ServiceController(BusinessServiceApplicationService serviceApplicationService) {
        this.serviceApplicationService = serviceApplicationService;
    }

    @GetMapping
    public List<ServiceResponse> list() {
        return serviceApplicationService.list().stream()
                .map(ServiceResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(@Valid @RequestBody CreateServiceRequest request) {
        return ServiceResponse.from(serviceApplicationService.create(
                new CreateServiceCommand(request.name(), request.durationMinutes())
        ));
    }

    @PatchMapping("/{serviceId}/status")
    public ServiceResponse changeStatus(
            @PathVariable @NotNull UUID serviceId,
            @Valid @RequestBody ServiceStatusRequest request
    ) {
        return ServiceResponse.from(serviceApplicationService.changeStatus(
                serviceId,
                new ChangeServiceStatusCommand(request.active())
        ));
    }
}
