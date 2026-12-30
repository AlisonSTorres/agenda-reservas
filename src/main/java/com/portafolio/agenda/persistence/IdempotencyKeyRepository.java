package com.portafolio.agenda.persistence;

import com.portafolio.agenda.domain.idempotency.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, String> {
}
