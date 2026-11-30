package com.sami.sismos.infrastructure.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data de la entidad JPA. No se expone al dominio. */
public interface SismoJpaRepository extends JpaRepository<SismoJpaEntity, Long> {

    Optional<SismoJpaEntity> findByIdUsgs(String idUsgs);

    List<SismoJpaEntity> findByTiempoAfterOrderByTiempoDesc(Instant desde);
}
