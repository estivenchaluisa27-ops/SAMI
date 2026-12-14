package com.sami.familia.domain.port;

import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir el agregado Familia. La implementacion vive
 * en infrastructure/outbound/persistence; el dominio solo conoce el contrato.
 */
public interface FamiliaRepositoryPort {

    Optional<Familia> buscarPorId(FamiliaId id);

    Familia guardar(Familia familia);

    List<Familia> listarTodas();

    long contar();
}
