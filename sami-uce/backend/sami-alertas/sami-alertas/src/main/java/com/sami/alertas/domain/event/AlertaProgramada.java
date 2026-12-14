package com.sami.alertas.domain.event;

import com.sami.alertas.domain.model.AlertaId;

import java.time.Instant;

/**
 * Evento: se programo una alerta para un sismo de referencia.
 */
public record AlertaProgramada(
        AlertaId alertaId,
        String sismoReferencia,
        double magnitud,
        String region,
        Instant ocurridoEn
) implements EventoDominio {
}
