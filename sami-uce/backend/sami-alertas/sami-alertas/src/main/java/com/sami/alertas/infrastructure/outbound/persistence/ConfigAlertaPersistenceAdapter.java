package com.sami.alertas.infrastructure.outbound.persistence;

import com.sami.alertas.domain.model.ConfigAlerta;
import com.sami.alertas.domain.model.ConfigAlertaId;
import com.sami.alertas.domain.port.ConfigAlertaRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Adaptador de salida para las configuraciones de alerta. Las filas invalidas
 * se omiten con un aviso para no romper la consulta.
 */
@Repository
public class ConfigAlertaPersistenceAdapter implements ConfigAlertaRepositoryPort {

    private static final Logger log =
            Logger.getLogger(ConfigAlertaPersistenceAdapter.class.getName());

    private final ConfigAlertaJpaRepository repositorio;

    public ConfigAlertaPersistenceAdapter(ConfigAlertaJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<ConfigAlerta> buscarPorId(ConfigAlertaId id) {
        return repositorio.findById(id.valor()).flatMap(this::aDominio);
    }

    @Override
    public ConfigAlerta guardar(ConfigAlerta configuracion) {
        ConfigAlertaJpaEntity entidad = repositorio.findById(configuracion.getId().valor())
                .orElseGet(ConfigAlertaJpaEntity::new);
        entidad.setIdConfiguracion(configuracion.getId().valor());
        entidad.setUmbralMagnitud(configuracion.getUmbralMagnitud());
        entidad.setRegion(configuracion.getRegion());
        entidad.setActivo(configuracion.isActivo());
        repositorio.save(entidad);
        return configuracion;
    }

    @Override
    public List<ConfigAlerta> listarTodas() {
        return repositorio.findAllByOrderByUmbralMagnitudAsc().stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Optional<ConfigAlerta> aDominio(ConfigAlertaJpaEntity entidad) {
        try {
            return Optional.of(ConfigAlerta.rehidratar(
                    new ConfigAlertaId(entidad.getIdConfiguracion()),
                    entidad.getUmbralMagnitud(),
                    entidad.getRegion(),
                    entidad.isActivo()
            ));
        } catch (RuntimeException e) {
            log.warning("Configuracion persistida invalida, se omite: "
                    + entidad.getIdConfiguracion() + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }
}
