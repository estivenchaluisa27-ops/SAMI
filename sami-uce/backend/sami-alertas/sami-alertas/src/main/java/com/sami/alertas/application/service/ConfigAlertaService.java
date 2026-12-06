package com.sami.alertas.application.service;

import com.sami.alertas.domain.model.ConfigAlerta;
import com.sami.alertas.domain.model.ConfigAlertaId;
import com.sami.alertas.domain.port.ConfigAlertaRepositoryPort;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de las configuraciones de alerta. No depende de Spring ni de
 * JPA.
 */
public class ConfigAlertaService {

    private final ConfigAlertaRepositoryPort repositorio;

    public ConfigAlertaService(ConfigAlertaRepositoryPort repositorio) {
        this.repositorio = repositorio;
    }

    /** Crea una configuracion con umbral, region y estado inicial. */
    public ConfigAlerta crear(double umbralMagnitud, String region, boolean activo) {
        return repositorio.guardar(ConfigAlerta.crear(umbralMagnitud, region, activo));
    }

    public List<ConfigAlerta> listarTodas() {
        return repositorio.listarTodas();
    }

    public Optional<ConfigAlerta> buscar(String configuracionId) {
        try {
            return repositorio.buscarPorId(new ConfigAlertaId(configuracionId));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long total() {
        return repositorio.contar();
    }
}
