package com.sami.familia.domain.event;

import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.PrioridadSos;
import com.sami.familia.domain.model.SosId;

import java.time.Instant;

/**
 * Evento: un SOS confirmado fue activado y debe alertar a todos los contactos
 * con consentimiento de la familia.
 */
public record SosActivado(
        SosId sosId,
        FamiliaId familiaOrigen,
        Email ciudadano,
        PrioridadSos prioridad,
        Instant ocurridoEn
) implements EventoDominio {
}
