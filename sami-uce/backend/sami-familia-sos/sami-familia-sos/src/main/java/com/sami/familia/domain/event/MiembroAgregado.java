package com.sami.familia.domain.event;

import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.MiembroId;

import java.time.Instant;

/**
 * Evento: se agrego un miembro al circulo familiar.
 */
public record MiembroAgregado(
        FamiliaId familiaId,
        MiembroId miembroId,
        String nombre,
        Instant ocurridoEn
) implements EventoDominio {
}
