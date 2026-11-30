package com.sami.sismos.domain.event;

import com.sami.sismos.domain.model.Magnitud;
import com.sami.sismos.domain.model.SismoId;

import java.time.Instant;

/**
 * Evento: la fuente corrigio los datos de un sismo ya conocido.
 */
public record SismoCorregido(
        SismoId sismoId,
        Magnitud magnitud,
        Instant tiempoSismo,
        Instant ocurridoEn
) implements EventoDominio {
}
