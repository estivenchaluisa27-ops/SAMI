package com.sami.alertas.infrastructure.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Repositorio Spring Data de la entidad JPA. No se expone al dominio. */
public interface AlertaJpaRepository extends JpaRepository<AlertaJpaEntity, String> {

    List<AlertaJpaEntity> findAllByOrderByProgramadaEnDesc();

    List<AlertaJpaEntity> findByEstadoOrderByProgramadaEnDesc(String estado);
}
