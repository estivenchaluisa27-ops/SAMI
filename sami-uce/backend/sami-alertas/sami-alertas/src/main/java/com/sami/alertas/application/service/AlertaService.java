package com.sami.alertas.application.service;

import com.sami.alertas.domain.event.EventoDominio;
import com.sami.alertas.domain.exception.AlertaNoEncontradaException;
import com.sami.alertas.domain.model.Alerta;
import com.sami.alertas.domain.model.AlertaId;
import com.sami.alertas.domain.port.AlertaRepositoryPort;
import com.sami.alertas.domain.port.PublicadorEventosPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Casos de uso del contexto Sistema de Alertas.
 *
 * <p>Orquesta el agregado Alerta y sus puertos; las reglas de negocio viven en
 * el dominio. No depende de Spring ni de JPA.</p>
 */
public class AlertaService {

    private final AlertaRepositoryPort repositorio;
    private final PublicadorEventosPort publicador;

    public AlertaService(AlertaRepositoryPort repositorio, PublicadorEventosPort publicador) {
        this.repositorio = repositorio;
        this.publicador = publicador;
    }

    /** Programa una alerta manual y publica AlertaProgramada tras persistir. */
    public Alerta programar(String sismoReferencia, double magnitud, String region) {
        Alerta alerta = Alerta.registrar(
                new AlertaId(UUID.randomUUID().toString()),
                sismoReferencia,
                magnitud,
                region,
                Instant.now()
        );
        return guardarYPublicar(alerta);
    }

    /** Marca el envio correcto y publica AlertaEnviada. */
    public Alerta marcarEnviada(String alertaId) {
        Alerta alerta = exigirAlerta(alertaId);
        alerta.marcarEnviada();
        return guardarYPublicar(alerta);
    }

    /** Registra un fallo de envio y publica AlertaFallida. */
    public Alerta marcarFallida(String alertaId) {
        Alerta alerta = exigirAlerta(alertaId);
        alerta.marcarFallida();
        return guardarYPublicar(alerta);
    }

    public Optional<Alerta> buscar(String alertaId) {
        try {
            return repositorio.buscarPorId(new AlertaId(alertaId));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Historial completo de alertas. */
    public List<Alerta> historial() {
        return repositorio.listarTodas();
    }

    /** Alertas pendientes de envio (estado PROGRAMADA). */
    public List<Alerta> activas() {
        return repositorio.listarProgramadas();
    }

    public long total() {
        return repositorio.contar();
    }

    private Alerta exigirAlerta(String alertaId) {
        return buscar(alertaId)
                .orElseThrow(() -> new AlertaNoEncontradaException(
                        "La alerta no existe: " + alertaId));
    }

    /**
     * Persiste primero; solo si la persistencia fue correcta publica los
     * eventos y limpia la lista del agregado.
     */
    private Alerta guardarYPublicar(Alerta alerta) {
        Alerta guardada = repositorio.guardar(alerta);
        List<EventoDominio> eventos = guardada.eventosDominio();
        if (!eventos.isEmpty()) {
            publicador.publicar(eventos);
            guardada.limpiarEventos();
        }
        return guardada;
    }
}
