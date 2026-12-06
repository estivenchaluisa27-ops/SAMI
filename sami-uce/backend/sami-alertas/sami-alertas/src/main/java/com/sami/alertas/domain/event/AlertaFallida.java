package com.sami.alertas.domain.event;

import com.sami.alertas.domain.model.AlertaId;

import java.time.Instant;

/**
 * Evento: fallo el envio de la alerta. Se conserva el numero de intento para
 * auditar el maximo de tres reintentos.
 */
public record AlertaFallida(
        AlertaId alertaId,
        String sismoReferencia,
        int intentos,
        Instant ocurridoEn
) implements EventoDominio {
}
