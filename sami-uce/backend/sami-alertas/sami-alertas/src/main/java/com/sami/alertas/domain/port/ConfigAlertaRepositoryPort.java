package com.sami.alertas.domain.port;

import com.sami.alertas.domain.model.ConfigAlerta;
import com.sami.alertas.domain.model.ConfigAlertaId;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir las configuraciones de alerta.
 */
public interface ConfigAlertaRepositoryPort {

    Optional<ConfigAlerta> buscarPorId(ConfigAlertaId id);

    ConfigAlerta guardar(ConfigAlerta configuracion);

    List<ConfigAlerta> listarTodas();

    long contar();
}
