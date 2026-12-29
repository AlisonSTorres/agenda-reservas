package com.portafolio.agenda.application.service;

import com.portafolio.agenda.application.ResourceNotFoundException;
import com.portafolio.agenda.application.command.ChangeServiceStatusCommand;
import com.portafolio.agenda.application.command.CreateServiceCommand;
import com.portafolio.agenda.domain.DomainRuleViolationException;
import com.portafolio.agenda.domain.service.BusinessService;
import com.portafolio.agenda.persistence.BusinessServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class BusinessServiceApplicationService {

    private final BusinessServiceRepository serviceRepository;

    public BusinessServiceApplicationService(BusinessServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Transactional
    public BusinessService create(CreateServiceCommand command) {
        BusinessService service = new BusinessService(command.name(), command.durationMinutes());
        if (serviceRepository.existsByNameIgnoreCase(service.getName())) {
            throw new DomainRuleViolationException(
                    "SERVICE_NAME_EXISTS",
                    "Ya existe un servicio con ese nombre"
            );
        }
        return serviceRepository.saveAndFlush(service);
    }

    @Transactional(readOnly = true)
    public List<BusinessService> list() {
        return serviceRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public BusinessService changeStatus(UUID serviceId, ChangeServiceStatusCommand command) {
        BusinessService service = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("servicio", serviceId));
        service.changeActive(command.active());
        return serviceRepository.saveAndFlush(service);
    }
}
