package com.sami.familia.infrastructure.outbound.persistence;

import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.ConsentimientoUbicacion;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.model.MiembroId;
import com.sami.familia.domain.model.NombreFamilia;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Adaptador de salida: implementa el puerto del dominio usando Spring Data JPA.
 * Traduce entre el agregado Familia y las entidades de persistencia. Las filas
 * antiguas invalidas se omiten con un aviso, sin romper la consulta.
 */
@Repository
public class FamiliaPersistenceAdapter implements FamiliaRepositoryPort {

    private static final Logger log = Logger.getLogger(FamiliaPersistenceAdapter.class.getName());

    private final FamiliaJpaRepository repositorio;

    public FamiliaPersistenceAdapter(FamiliaJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Familia> buscarPorId(FamiliaId id) {
        return repositorio.findById(id.valor()).flatMap(this::aDominio);
    }

    @Override
    public Familia guardar(Familia familia) {
        FamiliaJpaEntity entidad = repositorio.findById(familia.getId().valor())
                .orElseGet(FamiliaJpaEntity::new);
        entidad.setIdFamilia(familia.getId().valor());
        entidad.setNombre(familia.getNombre().valor());
        entidad.setPropietario(familia.getPropietario().valor());
        sincronizarMiembros(familia, entidad);
        repositorio.save(entidad);
        return familia;
    }

    @Override
    public List<Familia> listarTodas() {
        return repositorio.findAll().stream()
                .map(this::aDominio)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public long contar() {
        return repositorio.count();
    }

    private Optional<Familia> aDominio(FamiliaJpaEntity entidad) {
        try {
            List<Miembro> miembros = entidad.getMiembros().stream()
                    .map(this::aMiembro)
                    .toList();
            return Optional.of(Familia.rehidratar(
                    new FamiliaId(entidad.getIdFamilia()),
                    new NombreFamilia(entidad.getNombre()),
                    new Email(entidad.getPropietario()),
                    miembros
            ));
        } catch (RuntimeException e) {
            log.warning("Familia persistida invalida, se omite: " + entidad.getIdFamilia()
                    + " (" + e.getMessage() + ")");
            return Optional.empty();
        }
    }

    private Miembro aMiembro(MiembroJpaEntity entidad) {
        Coordenada ubicacion = entidad.getLatitud() == null || entidad.getLongitud() == null
                ? null
                : new Coordenada(entidad.getLatitud(), entidad.getLongitud());
        return Miembro.rehidratar(
                new MiembroId(entidad.getIdMiembro()),
                entidad.getNombre(),
                new Email(entidad.getContacto()),
                ubicacion,
                entidad.getUltimaActualizacion(),
                new ConsentimientoUbicacion(entidad.isConsentimiento())
        );
    }

    private void sincronizarMiembros(Familia familia, FamiliaJpaEntity entidad) {
        Set<String> idsVigentes = familia.miembros().stream()
                .map(miembro -> miembro.getId().valor())
                .collect(Collectors.toSet());
        entidad.getMiembros().removeIf(miembro -> !idsVigentes.contains(miembro.getIdMiembro()));

        Map<String, MiembroJpaEntity> existentes = new HashMap<>();
        for (MiembroJpaEntity miembro : entidad.getMiembros()) {
            existentes.put(miembro.getIdMiembro(), miembro);
        }

        for (Miembro miembro : familia.miembros()) {
            MiembroJpaEntity destino = existentes.get(miembro.getId().valor());
            if (destino == null) {
                destino = new MiembroJpaEntity();
                destino.setIdMiembro(miembro.getId().valor());
                entidad.agregarMiembro(destino);
            }
            destino.setNombre(miembro.getNombre());
            destino.setContacto(miembro.getContacto().valor());
            destino.setLatitud(miembro.getUltimaUbicacion() == null
                    ? null : miembro.getUltimaUbicacion().latitud());
            destino.setLongitud(miembro.getUltimaUbicacion() == null
                    ? null : miembro.getUltimaUbicacion().longitud());
            destino.setUltimaActualizacion(miembro.getUltimaActualizacion());
            destino.setConsentimiento(miembro.getConsentimiento().otorgado());
        }
    }
}
