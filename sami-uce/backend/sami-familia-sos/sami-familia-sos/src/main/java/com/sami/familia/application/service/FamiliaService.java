package com.sami.familia.application.service;

import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.ConsentimientoUbicacion;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.model.MiembroId;
import com.sami.familia.domain.model.NombreFamilia;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import com.sami.familia.domain.port.PublicadorEventosPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Casos de uso del contexto Familia.
 *
 * <p>Orquesta el agregado Familia y sus puertos; las reglas de negocio viven en
 * el dominio. No depende de Spring ni de JPA.</p>
 */
public class FamiliaService {

    private final FamiliaRepositoryPort repositorio;
    private final PublicadorEventosPort publicador;

    public FamiliaService(FamiliaRepositoryPort repositorio, PublicadorEventosPort publicador) {
        this.repositorio = repositorio;
        this.publicador = publicador;
    }

    /** Crea una familia nueva y publica FamiliaRegistrada despues de persistir. */
    public Familia registrar(String nombre, String propietarioEmail) {
        Familia familia = Familia.registrar(
                new FamiliaId(UUID.randomUUID().toString()),
                new NombreFamilia(nombre),
                new Email(propietarioEmail)
        );
        return guardarYPublicar(familia);
    }

    public Optional<Familia> buscar(String familiaId) {
        try {
            return repositorio.buscarPorId(new FamiliaId(familiaId));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Agrega un miembro al circulo familiar. El consentimiento LOPDP es
     * explicito desde el primer momento.
     */
    public Miembro agregarMiembro(String familiaId,
                                  String nombre,
                                  String email,
                                  boolean consentimientoOtorgado) {
        Familia familia = exigirFamilia(familiaId);
        Miembro miembro = Miembro.nuevo(
                new MiembroId(UUID.randomUUID().toString()),
                nombre,
                new Email(email),
                new ConsentimientoUbicacion(consentimientoOtorgado)
        );
        familia.agregarMiembro(miembro);
        guardarYPublicar(familia);
        return miembro;
    }

    /** Quita un miembro; su acceso a la ubicacion se revoca automaticamente. */
    public void eliminarMiembro(String familiaId, String miembroId) {
        Familia familia = exigirFamilia(familiaId);
        familia.eliminarMiembro(new MiembroId(miembroId));
        guardarYPublicar(familia);
    }

    /**
     * Cambia el consentimiento de ubicacion. Al revocarlo se registra
     * ConsentimientoRevocado para auditoria LOPDP.
     */
    public Miembro cambiarConsentimiento(String familiaId,
                                         String miembroId,
                                         boolean consentimientoOtorgado) {
        Familia familia = exigirFamilia(familiaId);
        MiembroId idMiembro = new MiembroId(miembroId);
        if (consentimientoOtorgado) {
            familia.otorgarConsentimiento(idMiembro);
        } else {
            familia.revocarConsentimiento(idMiembro);
        }
        guardarYPublicar(familia);
        return familia.buscarMiembro(idMiembro).orElseThrow(
                () -> new IllegalArgumentException("El miembro no pertenece a la familia"));
    }

    /** Actualiza la ultima ubicacion compartida; la frescura se deriva. */
    public Miembro actualizarUbicacion(String familiaId,
                                       String miembroId,
                                       double latitud,
                                       double longitud) {
        Familia familia = exigirFamilia(familiaId);
        MiembroId idMiembro = new MiembroId(miembroId);
        familia.actualizarUbicacion(idMiembro, new Coordenada(latitud, longitud), Instant.now());
        guardarYPublicar(familia);
        return familia.buscarMiembro(idMiembro).orElseThrow(
                () -> new IllegalArgumentException("El miembro no pertenece a la familia"));
    }

    public List<Familia> listarTodas() {
        return repositorio.listarTodas();
    }

    public long totalFamilias() {
        return repositorio.contar();
    }

    private Familia exigirFamilia(String familiaId) {
        return buscar(familiaId)
                .orElseThrow(() -> new FamiliaNoEncontradaException(
                        "La familia no existe: " + familiaId));
    }

    /**
     * Persiste primero; solo si la persistencia fue correcta publica los
     * eventos y limpia la lista del agregado.
     */
    private Familia guardarYPublicar(Familia familia) {
        Familia guardada = repositorio.guardar(familia);
        publicarEventos(guardada);
        return guardada;
    }

    private void publicarEventos(Familia familia) {
        List<EventoDominio> eventos = familia.eventosDominio();
        if (!eventos.isEmpty()) {
            publicador.publicar(eventos);
            familia.limpiarEventos();
        }
    }
}
