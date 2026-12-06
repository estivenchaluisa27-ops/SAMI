package com.sami.familia.domain.event;

import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.SosId;

import java.time.Instant;

/**
 * Evento: el ciudadano confirmo el SOS despues del primer toque. El flujo de
 * dos pasos reduce los disparos accidentales del boton de alto impacto.
 */
public record SosConfirmado(
        SosId sosId,
        FamiliaId familiaOrigen,
        Instant ocurridoEn
) implements EventoDominio {
}
