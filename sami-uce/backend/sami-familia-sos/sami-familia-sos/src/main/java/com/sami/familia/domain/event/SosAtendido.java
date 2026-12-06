package com.sami.familia.domain.event;

import com.sami.familia.domain.model.SosId;

import java.time.Instant;

/**
 * Evento: un rescatista tomo el SOS y comenzo la atencion.
 */
public record SosAtendido(
        SosId sosId,
        String rescatistaId,
        Instant ocurridoEn
) implements EventoDominio {
}
