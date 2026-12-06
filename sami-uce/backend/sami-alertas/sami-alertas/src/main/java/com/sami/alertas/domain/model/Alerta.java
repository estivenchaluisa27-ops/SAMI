package com.sami.alertas.domain.model;

import com.sami.alertas.domain.event.AlertaEnviada;
import com.sami.alertas.domain.event.AlertaFallida;
import com.sami.alertas.domain.event.AlertaProgramada;
import com.sami.alertas.domain.event.EventoDominio;
import com.sami.alertas.domain.exception.EstadoAlertaInvalidoException;
import com.sami.alertas.domain.exception.MaximoReintentosExcedidoException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Agregado raiz del contexto Sistema de Alertas.
 *
 * <p>Protege sus invariantes: la referencia al sismo, la magnitud y la region
 * son validas; una alerta enviada no se puede volver a enviar; y una alerta
 * admite como maximo tres reintentos. El agregado registra sus eventos de
 * dominio y la capa de aplicacion los publica despues de persistir.</p>
 *
 * <p>No depende de Spring, JPA ni de la base de datos.</p>
 */
public final class Alerta {

    public static final int MAXIMO_REINTENTOS = 3;
    public static final double MAGNITUD_MINIMA = 0.0;
    public static final double MAGNITUD_MAXIMA = 10.0;
    public static final String REGION_NACIONAL = "TODAS";

    private static final int LONGITUD_MAXIMA_REFERENCIA = 100;
    private static final int LONGITUD_MAXIMA_REGION = 100;

    private final AlertaId id;
    private final String sismoReferencia;
    private final double magnitud;
    private final String region;
    private final Instant programadaEn;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private EstadoAlerta estado;
    private int intentos;

    private Alerta(AlertaId id,
                   String sismoReferencia,
                   double magnitud,
                   String region,
                   Instant programadaEn,
                   EstadoAlerta estado,
                   int intentos) {
        this.id = Objects.requireNonNull(id, "El id de la alerta es obligatorio");
        this.sismoReferencia = validarReferencia(sismoReferencia);
        if (!Double.isFinite(magnitud) || magnitud < MAGNITUD_MINIMA || magnitud > MAGNITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "La magnitud de la alerta debe estar entre " + MAGNITUD_MINIMA
                            + " y " + MAGNITUD_MAXIMA);
        }
        this.magnitud = magnitud;
        this.region = validarRegion(region);
        this.programadaEn = Objects.requireNonNull(programadaEn,
                "La fecha de programacion es obligatoria");
        this.estado = Objects.requireNonNull(estado, "El estado de la alerta es obligatorio");
        if (intentos < 0 || intentos > MAXIMO_REINTENTOS) {
            throw new IllegalArgumentException(
                    "Los intentos deben estar entre 0 y " + MAXIMO_REINTENTOS);
        }
        this.intentos = intentos;
    }

    /** Fabrica de una alerta nueva. Registra el evento AlertaProgramada. */
    public static Alerta registrar(AlertaId id,
                                   String sismoReferencia,
                                   double magnitud,
                                   String region,
                                   Instant programadaEn) {
        Alerta alerta = new Alerta(id, sismoReferencia, magnitud, region,
                programadaEn, EstadoAlerta.PROGRAMADA, 0);
        alerta.eventos.add(new AlertaProgramada(
                id, alerta.sismoReferencia, magnitud, alerta.region, Instant.now()));
        return alerta;
    }

    /**
     * Reconstruye una alerta ya persistida. No genera eventos: la
     * rehidratacion no es un cambio de negocio.
     */
    public static Alerta rehidratar(AlertaId id,
                                    String sismoReferencia,
                                    double magnitud,
                                    String region,
                                    Instant programadaEn,
                                    EstadoAlerta estado,
                                    int intentos) {
        return new Alerta(id, sismoReferencia, magnitud, region, programadaEn, estado, intentos);
    }

    /**
     * Marca la alerta como enviada. Una alerta ya enviada no se puede enviar
     * otra vez. Registra AlertaEnviada.
     */
    public void marcarEnviada() {
        if (estado == EstadoAlerta.ENVIADA) {
            throw new EstadoAlertaInvalidoException("La alerta ya fue enviada");
        }
        estado = EstadoAlerta.ENVIADA;
        eventos.add(new AlertaEnviada(id, sismoReferencia, Instant.now()));
    }

    /**
     * Marca un intento fallido e incrementa el contador. Maximo tres
     * reintentos. Registra AlertaFallida.
     */
    public void marcarFallida() {
        if (estado == EstadoAlerta.ENVIADA) {
            throw new EstadoAlertaInvalidoException(
                    "Una alerta enviada no puede marcarse como fallida");
        }
        if (!puedeReintentarse()) {
            throw new MaximoReintentosExcedidoException(
                    "La alerta supero el maximo de " + MAXIMO_REINTENTOS + " reintentos");
        }
        intentos++;
        estado = EstadoAlerta.FALLIDA;
        eventos.add(new AlertaFallida(id, sismoReferencia, intentos, Instant.now()));
    }

    /** Mientras queden intentos y no este enviada, la alerta puede reintentarse. */
    public boolean puedeReintentarse() {
        return estado != EstadoAlerta.ENVIADA && intentos < MAXIMO_REINTENTOS;
    }

    private static String validarReferencia(String sismoReferencia) {
        if (sismoReferencia == null || sismoReferencia.isBlank()) {
            throw new IllegalArgumentException("La referencia al sismo es obligatoria");
        }
        String limpia = sismoReferencia.trim();
        if (limpia.length() > LONGITUD_MAXIMA_REFERENCIA) {
            throw new IllegalArgumentException(
                    "La referencia al sismo no puede superar "
                            + LONGITUD_MAXIMA_REFERENCIA + " caracteres");
        }
        return limpia;
    }

    private static String validarRegion(String region) {
        if (region == null || region.isBlank()) {
            return REGION_NACIONAL;
        }
        String limpia = region.trim();
        if (limpia.length() > LONGITUD_MAXIMA_REGION) {
            throw new IllegalArgumentException(
                    "La region no puede superar " + LONGITUD_MAXIMA_REGION + " caracteres");
        }
        return limpia;
    }

    /** Copia inmutable de los eventos pendientes de publicar. */
    public List<EventoDominio> eventosDominio() {
        return List.copyOf(eventos);
    }

    /** La aplicacion limpia los eventos una vez publicados. */
    public void limpiarEventos() {
        eventos.clear();
    }

    public AlertaId getId() {
        return id;
    }

    public String getSismoReferencia() {
        return sismoReferencia;
    }

    public double getMagnitud() {
        return magnitud;
    }

    public String getRegion() {
        return region;
    }

    public Instant getProgramadaEn() {
        return programadaEn;
    }

    public EstadoAlerta getEstado() {
        return estado;
    }

    public int getIntentos() {
        return intentos;
    }
}
