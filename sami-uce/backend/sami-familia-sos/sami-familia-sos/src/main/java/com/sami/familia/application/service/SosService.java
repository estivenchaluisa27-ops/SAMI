package com.sami.familia.application.service;

import com.sami.familia.application.result.SosResultado;
import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.exception.SosNoEncontradoException;
import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.PrioridadSos;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.model.SosId;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import com.sami.familia.domain.port.NotificadorContactosPort;
import com.sami.familia.domain.port.PublicadorEventosPort;
import com.sami.familia.domain.port.SosRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Casos de uso del contexto SOS.
 *
 * <p>Orquesta el agregado Sos, la familia de origen y el notificador masivo.
 * Las reglas de negocio viven en el dominio. No depende de Spring ni de JPA.</p>
 */
public class SosService {

    private final SosRepositoryPort sosRepositorio;
    private final FamiliaRepositoryPort familiaRepositorio;
    private final NotificadorContactosPort notificador;
    private final PublicadorEventosPort publicador;

    public SosService(SosRepositoryPort sosRepositorio,
                      FamiliaRepositoryPort familiaRepositorio,
                      NotificadorContactosPort notificador,
                      PublicadorEventosPort publicador) {
        this.sosRepositorio = sosRepositorio;
        this.familiaRepositorio = familiaRepositorio;
        this.notificador = notificador;
        this.publicador = publicador;
    }

    /**
     * Primer paso anti-disparo: crea el SOS en PENDIENTE_CONFIRMACION, lo
     * persiste y devuelve el token. No notifica a nadie todavia.
     */
    public SosResultado activar(String familiaId,
                                String ciudadanoEmail,
                                double latitud,
                                double longitud,
                                String prioridad) {
        Familia familia = exigirFamilia(familiaId);
        Sos sos = Sos.activar(
                new SosId(UUID.randomUUID().toString()),
                familia.getId(),
                new Email(ciudadanoEmail),
                new Coordenada(latitud, longitud),
                PrioridadSos.desdeEtiqueta(prioridad),
                Instant.now()
        );
        Sos guardado = sosRepositorio.guardar(sos);
        return new SosResultado(guardado, guardado.getTokenConfirmacion());
    }

    /**
     * Segundo paso anti-disparo: valida el token, persiste el cambio y recien
     * entonces notifica masivamente a los contactos con consentimiento y
     * publica SosConfirmado + SosActivado.
     */
    public Sos confirmar(String sosId, String tokenConfirmacion) {
        Sos sos = exigirSos(sosId);
        Familia familia = exigirFamilia(sos.getFamiliaOrigen().valor());
        sos.confirmar(tokenConfirmacion);
        sosRepositorio.guardar(sos);
        notificador.notificarMasivo(familia, sos);
        publicarEventos(sos);
        return sos;
    }

    /** Un rescatista toma el SOS pendiente y comienza la atencion. */
    public Sos tomar(String sosId, String rescatistaId) {
        Sos sos = exigirSos(sosId);
        sos.tomar(rescatistaId);
        sosRepositorio.guardar(sos);
        publicarEventos(sos);
        return sos;
    }

    /** Cierra la atencion de un SOS en proceso. */
    public Sos cerrar(String sosId) {
        Sos sos = exigirSos(sosId);
        sos.cerrar();
        sosRepositorio.guardar(sos);
        publicarEventos(sos);
        return sos;
    }

    /** Cancela un SOS que todavia no fue tomado. */
    public Sos cancelar(String sosId) {
        Sos sos = exigirSos(sosId);
        sos.cancelar();
        sosRepositorio.guardar(sos);
        publicarEventos(sos);
        return sos;
    }

    public Optional<Sos> buscar(String sosId) {
        try {
            return sosRepositorio.buscarPorId(new SosId(sosId));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public List<Sos> listarActivos() {
        return sosRepositorio.listarActivos();
    }

    public long totalSos() {
        return sosRepositorio.contar();
    }

    private Familia exigirFamilia(String familiaId) {
        try {
            return familiaRepositorio.buscarPorId(new FamiliaId(familiaId))
                    .orElseThrow(() -> new FamiliaNoEncontradaException(
                            "La familia no existe: " + familiaId));
        } catch (IllegalArgumentException e) {
            throw new FamiliaNoEncontradaException("La familia no existe: " + familiaId);
        }
    }

    private Sos exigirSos(String sosId) {
        return buscar(sosId)
                .orElseThrow(() -> new SosNoEncontradoException(
                        "El SOS no existe: " + sosId));
    }

    private void publicarEventos(Sos sos) {
        List<EventoDominio> eventos = sos.eventosDominio();
        if (!eventos.isEmpty()) {
            publicador.publicar(eventos);
            sos.limpiarEventos();
        }
    }
}
