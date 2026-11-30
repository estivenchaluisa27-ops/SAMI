package com.sami.sismos.infrastructure.outbound.persistence;

import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.port.SismoRepositoryPort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida: implementa el puerto del dominio usando Spring Data JPA.
 * Traduce entre el modelo de dominio y la entidad de persistencia.
 */
@Repository
public class SismoPersistenceAdapter implements SismoRepositoryPort {

    private final SismoJpaRepository repositorio;

    public SismoPersistenceAdapter(SismoJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Sismo> buscarPorIdUsgs(String idUsgs) {
        return repositorio.findByIdUsgs(idUsgs).map(this::aDominio);
    }

    @Override
    public List<Sismo> buscarDesde(Instant desde) {
        return repositorio.findByTiempoAfterOrderByTiempoDesc(desde).stream()
                .map(this::aDominio)
                .toList();
    }

    @Override
    public void guardarTodos(List<Sismo> sismos) {
        for (Sismo sismo : sismos) {
            SismoJpaEntity entidad = repositorio.findByIdUsgs(sismo.getIdUsgs())
                    .orElseGet(SismoJpaEntity::new);
            copiarADominioPersistido(sismo, entidad);
            repositorio.save(entidad);
        }
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Sismo aDominio(SismoJpaEntity entidad) {
        return new Sismo(
                entidad.getIdUsgs(),
                entidad.getMagnitud(),
                entidad.getLugar(),
                entidad.getLatitud(),
                entidad.getLongitud(),
                entidad.getProfundidad(),
                entidad.getTiempo()
        );
    }

    private void copiarADominioPersistido(Sismo sismo, SismoJpaEntity entidad) {
        entidad.setIdUsgs(sismo.getIdUsgs());
        entidad.setMagnitud(sismo.getMagnitud());
        entidad.setLugar(sismo.getLugar());
        entidad.setLatitud(sismo.getLatitud());
        entidad.setLongitud(sismo.getLongitud());
        entidad.setProfundidad(sismo.getProfundidad());
        entidad.setTiempo(sismo.getTiempo());
    }
}
