package com.sami.alertas.infrastructure.outbound.persistence;

import com.sami.alertas.domain.model.Alerta;
import com.sami.alertas.domain.model.AlertaId;
import com.sami.alertas.domain.model.EstadoAlerta;
import com.sami.alertas.domain.port.AlertaRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Adaptador de salida para el agregado Alerta. Traduce entre el dominio y la
 * entidad JPA; las filas invalidas se omiten sin romper la consulta.
 */
@Repository
public class AlertaPersistenceAdapter implements AlertaRepositoryPort {

    private static final Logger log = Logger.getLogger(AlertaPersistenceAdapter.class.getName());

    private final AlertaJpaRepository repositorio;

    public AlertaPersistenceAdapter(AlertaJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Alerta> buscarPorId(AlertaId id) {
        return repositorio.findById(id.valor()).flatMap(this::aDominio);
    }

    @Override
    public Alerta guardar(Alerta alerta) {
        AlertaJpaEntity entidad = repositorio.findById(alerta.getId().valor())
                .orElseGet(AlertaJpaEntity::new);
        entidad.setIdAlerta(alerta.getId().valor());
        entidad.setSismoReferencia(alerta.getSismoReferencia());
        entidad.setMagnitud(alerta.getMagnitud());
        entidad.setRegion(alerta.getRegion());
        entidad.setProgramadaEn(alerta.getProgramadaEn());
        entidad.setEstado(alerta.getEstado().name());
        entidad.setIntentos(alerta.getIntentos());
        repositorio.save(entidad);
        return alerta;
    }

    @Override
    public List<Alerta> listarTodas() {
        return repositorio.findAllByOrderByProgramadaEnDesc().stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public List<Alerta> listarProgramadas() {
        return repositorio.findByEstadoOrderByProgramadaEnDesc(EstadoAlerta.PROGRAMADA.name()).stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Optional<Alerta> aDominio(AlertaJpaEntity entidad) {
        try {
            return Optional.of(Alerta.rehidratar(
                    new AlertaId(entidad.getIdAlerta()),
                    entidad.getSismoReferencia(),
                    entidad.getMagnitud(),
                    entidad.getRegion(),
                    entidad.getProgramadaEn(),
                    EstadoAlerta.valueOf(entidad.getEstado()),
                    entidad.getIntentos()
            ));
        } catch (RuntimeException e) {
            log.warning("Alerta persistida invalida, se omite: " + entidad.getIdAlerta()
                    + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }
}
