package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.service.BusinessService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BusinessServiceRepository extends JpaRepository<BusinessService, UUID> {

    boolean existsByNameIgnoreCase(String name);

    List<BusinessService> findAllByOrderByNameAsc();
}
