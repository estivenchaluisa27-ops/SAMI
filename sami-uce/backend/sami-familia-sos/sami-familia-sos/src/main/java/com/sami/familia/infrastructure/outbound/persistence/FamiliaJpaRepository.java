package com.sami.familia.infrastructure.outbound.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data de la entidad JPA. No se expone al dominio. */
public interface FamiliaJpaRepository extends JpaRepository<FamiliaJpaEntity, String> {

    @Override
    @EntityGraph(attributePaths = "miembros")
    Optional<FamiliaJpaEntity> findById(String id);

    @Override
    @EntityGraph(attributePaths = "miembros")
    List<FamiliaJpaEntity> findAll();
}
