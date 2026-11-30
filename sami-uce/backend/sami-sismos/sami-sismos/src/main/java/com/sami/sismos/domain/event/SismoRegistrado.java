package com.sami.sismos.domain.event;

import com.sami.sismos.domain.model.Magnitud;
import com.sami.sismos.domain.model.SismoId;

import java.time.Instant;

/**
 * Evento: se incorporo un sismo nuevo al contexto.
 */
public record SismoRegistrado(
        SismoId sismoId,
        Magnitud magnitud,
        Instant tiempoSismo,
        Instant ocurridoEn
) implements EventoDominio {
}
