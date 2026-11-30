package com.sami.sismos.domain.port;

import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.model.SismoId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir el agregado Sismo. La implementacion vive en
 * infrastructure/outbound/persistence; el dominio solo conoce el contrato.
 */
public interface SismoRepositoryPort {

    Optional<Sismo> buscarPorId(SismoId id);

    List<Sismo> buscarDesde(Instant desde);

    void guardarTodos(List<Sismo> sismos);

    long contar();
}
