package com.sami.familia.domain.model;

import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.event.SosActivado;
import com.sami.familia.domain.event.SosAtendido;
import com.sami.familia.domain.event.SosCancelado;
import com.sami.familia.domain.event.SosConfirmado;
import com.sami.familia.domain.exception.EstadoSosInvalidoException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Agregado raiz Sos, independiente de Familia aunque la referencia por id.
 *
 * <p>El flujo tiene dos pasos anti-disparo accidental: primero se crea en
 * PENDIENTE_CONFIRMACION y solo al confirmar con el token corto pasa a
 * PENDIENTE y genera los eventos. El SOS es masivo: la aplicacion avisa a
 * todos los contactos con consentimiento de la familia.</p>
 *
 * <p>No depende de Spring, JPA ni del notificador concreto.</p>
 */
public final class Sos {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_MAXIMO = 1_000_000;

    private final SosId id;
    private final FamiliaId familiaOrigen;
    private final Email ciudadano;
    private final Coordenada ubicacion;
    private final PrioridadSos prioridad;
    private final Instant activadoEn;
    private final String tokenConfirmacion;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private EstadoSos estado;
    private String rescatistaId;

    private Sos(SosId id,
                FamiliaId familiaOrigen,
                Email ciudadano,
                Coordenada ubicacion,
                PrioridadSos prioridad,
                Instant activadoEn,
                String tokenConfirmacion,
                EstadoSos estado,
                String rescatistaId) {
        this.id = Objects.requireNonNull(id, "El id del SOS es obligatorio");
        this.familiaOrigen = Objects.requireNonNull(familiaOrigen,
                "La familia de origen es obligatoria");
        this.ciudadano = Objects.requireNonNull(ciudadano, "El email del ciudadano es obligatorio");
        this.ubicacion = Objects.requireNonNull(ubicacion, "La ubicacion del SOS es obligatoria");
        this.prioridad = Objects.requireNonNull(prioridad, "La prioridad del SOS es obligatoria");
        this.activadoEn = Objects.requireNonNull(activadoEn,
                "La fecha de activacion es obligatoria");
        if (tokenConfirmacion == null || tokenConfirmacion.isBlank()) {
            throw new IllegalArgumentException("El token de confirmacion es obligatorio");
        }
        this.tokenConfirmacion = tokenConfirmacion;
        this.estado = Objects.requireNonNull(estado, "El estado del SOS es obligatorio");
        this.rescatistaId = rescatistaId;
    }

    /**
     * Primer paso del flujo anti-disparo: crea el SOS en
     * PENDIENTE_CONFIRMACION. No genera eventos ni notifica a nadie.
     */
    public static Sos activar(SosId id,
                              FamiliaId familiaOrigen,
                              Email ciudadano,
                              Coordenada ubicacion,
                              PrioridadSos prioridad,
                              Instant activadoEn) {
        return new Sos(id, familiaOrigen, ciudadano, ubicacion, prioridad, activadoEn,
                generarToken(), EstadoSos.PENDIENTE_CONFIRMACION, null);
    }

    /**
     * Reconstruye un SOS ya persistido. No genera eventos: la rehidratacion no
     * es un cambio de negocio.
     */
    public static Sos rehidratar(SosId id,
                                 FamiliaId familiaOrigen,
                                 Email ciudadano,
                                 Coordenada ubicacion,
                                 PrioridadSos prioridad,
                                 Instant activadoEn,
                                 EstadoSos estado,
                                 String tokenConfirmacion,
                                 String rescatistaId) {
        return new Sos(id, familiaOrigen, ciudadano, ubicacion, prioridad, activadoEn,
                tokenConfirmacion, estado, rescatistaId);
    }

    /**
     * Segundo paso del flujo anti-disparo: exige el token correcto, pasa a
     * PENDIENTE y genera SosConfirmado + SosActivado. La notificacion masiva
     * la dispara la capa de aplicacion despues de persistir.
     */
    public void confirmar(String token) {
        exigirEstado(EstadoSos.PENDIENTE_CONFIRMACION,
                "El SOS ya fue confirmado o no esta pendiente de confirmacion");
        if (token == null || !tokenConfirmacion.equals(token.trim())) {
            throw new IllegalArgumentException("El token de confirmacion no es valido");
        }
        estado = EstadoSos.PENDIENTE;
        Instant ahora = Instant.now();
        eventos.add(new SosConfirmado(id, familiaOrigen, ahora));
        eventos.add(new SosActivado(id, familiaOrigen, ciudadano, prioridad, ahora));
    }

    /**
     * Un rescatista toma el SOS pendiente. Pasa a EN_PROCESO y registra
     * SosAtendido.
     */
    public void tomar(String rescatistaId) {
        exigirEstado(EstadoSos.PENDIENTE,
                "Solo un SOS pendiente puede ser tomado por un rescatista");
        if (rescatistaId == null || rescatistaId.isBlank()) {
            throw new IllegalArgumentException("El id del rescatista es obligatorio");
        }
        this.estado = EstadoSos.EN_PROCESO;
        this.rescatistaId = rescatistaId.trim();
        eventos.add(new SosAtendido(id, this.rescatistaId, Instant.now()));
    }

    /** Cierra la atencion. Solo desde EN_PROCESO. */
    public void cerrar() {
        exigirEstado(EstadoSos.EN_PROCESO, "Solo un SOS en proceso puede cerrarse");
        estado = EstadoSos.ATENDIDO;
    }

    /**
     * Cancela el SOS. Solo desde PENDIENTE_CONFIRMACION o PENDIENTE; una vez
     * que un rescatista lo tomo ya no se puede cancelar.
     */
    public void cancelar() {
        if (!estado.permiteCancelacion()) {
            throw new EstadoSosInvalidoException(
                    "Solo se puede cancelar un SOS pendiente de confirmacion o pendiente");
        }
        estado = EstadoSos.CANCELADO;
        eventos.add(new SosCancelado(id, familiaOrigen, Instant.now()));
    }

    private void exigirEstado(EstadoSos esperado, String mensaje) {
        if (estado != esperado) {
            throw new EstadoSosInvalidoException(mensaje);
        }
    }

    private static String generarToken() {
        return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(TOKEN_MAXIMO));
    }

    /** Copia inmutable de los eventos pendientes de publicar. */
    public List<EventoDominio> eventosDominio() {
        return List.copyOf(eventos);
    }

    /** La aplicacion limpia los eventos una vez publicados. */
    public void limpiarEventos() {
        eventos.clear();
    }

    public SosId getId() {
        return id;
    }

    public FamiliaId getFamiliaOrigen() {
        return familiaOrigen;
    }

    public Email getCiudadano() {
        return ciudadano;
    }

    public Coordenada getUbicacion() {
        return ubicacion;
    }

    public PrioridadSos getPrioridad() {
        return prioridad;
    }

    public Instant getActivadoEn() {
        return activadoEn;
    }

    public String getTokenConfirmacion() {
        return tokenConfirmacion;
    }

    public EstadoSos getEstado() {
        return estado;
    }

    public String getRescatistaId() {
        return rescatistaId;
    }
}
