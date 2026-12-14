package com.sami.familia.domain.event;

import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.SosId;

import java.time.Instant;

/**
 * Evento: el SOS se cancelo antes de que un rescatista lo tomara.
 */
public record SosCancelado(
        SosId sosId,
        FamiliaId familiaOrigen,
        Instant ocurridoEn
) implements EventoDominio {
}
