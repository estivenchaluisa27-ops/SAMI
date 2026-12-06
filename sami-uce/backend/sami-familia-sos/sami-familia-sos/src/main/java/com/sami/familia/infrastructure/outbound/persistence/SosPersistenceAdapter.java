package com.sami.familia.infrastructure.outbound.persistence;

import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.EstadoSos;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.PrioridadSos;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.model.SosId;
import com.sami.familia.domain.port.SosRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Adaptador de salida para el agregado Sos. Traduce entre el dominio y la
 * entidad JPA; las filas invalidas se omiten sin romper la consulta.
 */
@Repository
public class SosPersistenceAdapter implements SosRepositoryPort {

    private static final Logger log = Logger.getLogger(SosPersistenceAdapter.class.getName());
    private static final List<String> ESTADOS_ACTIVOS = List.of(
            EstadoSos.PENDIENTE.name(),
            EstadoSos.EN_PROCESO.name()
    );

    private final SosJpaRepository repositorio;

    public SosPersistenceAdapter(SosJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Sos> buscarPorId(SosId id) {
        return repositorio.findById(id.valor()).flatMap(this::aDominio);
    }

    @Override
    public Sos guardar(Sos sos) {
        SosJpaEntity entidad = repositorio.findById(sos.getId().valor())
                .orElseGet(SosJpaEntity::new);
        entidad.setIdSos(sos.getId().valor());
        entidad.setFamiliaOrigen(sos.getFamiliaOrigen().valor());
        entidad.setCiudadano(sos.getCiudadano().valor());
        entidad.setLatitud(sos.getUbicacion().latitud());
        entidad.setLongitud(sos.getUbicacion().longitud());
        entidad.setPrioridad(sos.getPrioridad().name());
        entidad.setActivadoEn(sos.getActivadoEn());
        entidad.setEstado(sos.getEstado().name());
        entidad.setTokenConfirmacion(sos.getTokenConfirmacion());
        entidad.setRescatistaId(sos.getRescatistaId());
        repositorio.save(entidad);
        return sos;
    }

    @Override
    public List<Sos> listarActivos() {
        return repositorio.findByEstadoInOrderByActivadoEnDesc(ESTADOS_ACTIVOS).stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public List<Sos> listarTodos() {
        return repositorio.findAllByOrderByActivadoEnDesc().stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Optional<Sos> aDominio(SosJpaEntity entidad) {
        try {
            return Optional.of(Sos.rehidratar(
                    new SosId(entidad.getIdSos()),
                    new FamiliaId(entidad.getFamiliaOrigen()),
                    new Email(entidad.getCiudadano()),
                    new Coordenada(entidad.getLatitud(), entidad.getLongitud()),
                    PrioridadSos.valueOf(entidad.getPrioridad()),
                    entidad.getActivadoEn(),
                    EstadoSos.valueOf(entidad.getEstado()),
                    entidad.getTokenConfirmacion(),
                    entidad.getRescatistaId()
            ));
        } catch (RuntimeException e) {
            log.warning("SOS persistido invalido, se omite: " + entidad.getIdSos()
                    + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }
}
