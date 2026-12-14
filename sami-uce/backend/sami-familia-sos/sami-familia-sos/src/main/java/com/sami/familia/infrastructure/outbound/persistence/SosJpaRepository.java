package com.sami.familia.infrastructure.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Repositorio Spring Data de la entidad JPA. No se expone al dominio. */
public interface SosJpaRepository extends JpaRepository<SosJpaEntity, String> {

    List<SosJpaEntity> findByEstadoInOrderByActivadoEnDesc(List<String> estados);

    List<SosJpaEntity> findAllByOrderByActivadoEnDesc();
}
