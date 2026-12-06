package com.sami.alertas.domain.port;

import com.sami.alertas.domain.model.Alerta;
import com.sami.alertas.domain.model.AlertaId;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir el agregado Alerta. La implementacion vive
 * en infrastructure/outbound/persistence; el dominio solo conoce el contrato.
 */
public interface AlertaRepositoryPort {

    Optional<Alerta> buscarPorId(AlertaId id);

    Alerta guardar(Alerta alerta);

    List<Alerta> listarTodas();

    List<Alerta> listarProgramadas();

    long contar();
}
