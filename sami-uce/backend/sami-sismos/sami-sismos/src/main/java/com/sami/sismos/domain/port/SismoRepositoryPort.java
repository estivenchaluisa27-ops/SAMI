package com.sami.sismos.domain.port;

import com.sami.sismos.domain.model.Sismo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir sismos. La implementacion vive en
 * infrastructure/outbound/persistence; el dominio solo conoce el contrato.
 */
public interface SismoRepositoryPort {

    Optional<Sismo> buscarPorIdUsgs(String idUsgs);

    List<Sismo> buscarDesde(Instant desde);

    void guardarTodos(List<Sismo> sismos);

    long contar();
}
