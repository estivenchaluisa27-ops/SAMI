package com.sami.sismos.infrastructure.outbound.persistence;

import com.sami.sismos.domain.model.Coordenada;
import com.sami.sismos.domain.model.Lugar;
import com.sami.sismos.domain.model.Magnitud;
import com.sami.sismos.domain.model.Profundidad;
import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.model.SismoId;
import com.sami.sismos.domain.port.SismoRepositoryPort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Adaptador de salida: implementa el puerto del dominio usando Spring Data JPA.
 * Traduce entre el agregado Sismo y la entidad de persistencia. Las filas
 * antiguas incompletas se omiten con un aviso, sin romper la consulta.
 */
@Repository
public class SismoPersistenceAdapter implements SismoRepositoryPort {

    private static final Logger log = Logger.getLogger(SismoPersistenceAdapter.class.getName());

    private final SismoJpaRepository repositorio;

    public SismoPersistenceAdapter(SismoJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Sismo> buscarPorId(SismoId id) {
        return repositorio.findByIdUsgs(id.valor()).flatMap(this::aDominio);
    }

    @Override
    public List<Sismo> buscarDesde(Instant desde) {
        return repositorio.findByTiempoAfterOrderByTiempoDesc(desde).stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public void guardarTodos(List<Sismo> sismos) {
        for (Sismo sismo : sismos) {
            SismoJpaEntity entidad = repositorio.findByIdUsgs(sismo.getId().valor())
                    .orElseGet(SismoJpaEntity::new);
            copiarAEntidad(sismo, entidad);
            repositorio.save(entidad);
        }
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Optional<Sismo> aDominio(SismoJpaEntity entidad) {
        try {
            return Optional.of(Sismo.rehidratar(
                    new SismoId(entidad.getIdUsgs()),
                    new Magnitud(entidad.getMagnitud()),
                    new Lugar(entidad.getLugar()),
                    new Coordenada(entidad.getLatitud(), entidad.getLongitud()),
                    new Profundidad(entidad.getProfundidad()),
                    entidad.getTiempo()
            ));
        } catch (RuntimeException e) {
            log.warning("Sismo persistido invalido, se omite: " + entidad.getIdUsgs()
                    + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }

    private void copiarAEntidad(Sismo sismo, SismoJpaEntity entidad) {
        entidad.setIdUsgs(sismo.getId().valor());
        entidad.setMagnitud(sismo.getMagnitud().valor());
        entidad.setLugar(sismo.getLugar().valor());
        entidad.setLatitud(sismo.getCoordenada().latitud());
        entidad.setLongitud(sismo.getCoordenada().longitud());
        entidad.setProfundidad(sismo.getProfundidad().kilometros());
        entidad.setTiempo(sismo.getTiempo());
    }
}
