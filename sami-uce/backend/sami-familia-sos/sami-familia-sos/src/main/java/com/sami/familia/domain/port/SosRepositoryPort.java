package com.sami.familia.domain.port;

import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.model.SosId;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir el agregado Sos. La implementacion vive en
 * infrastructure/outbound/persistence; el dominio solo conoce el contrato.
 */
public interface SosRepositoryPort {

    Optional<Sos> buscarPorId(SosId id);

    Sos guardar(Sos sos);

    List<Sos> listarActivos();

    List<Sos> listarTodos();

    long contar();
}
