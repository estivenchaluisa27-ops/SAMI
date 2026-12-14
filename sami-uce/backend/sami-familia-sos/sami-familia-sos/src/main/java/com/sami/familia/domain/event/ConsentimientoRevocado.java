package com.sami.familia.domain.event;

import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.MiembroId;

import java.time.Instant;

/**
 * Evento LOPDP: un miembro dejo de compartir su ubicacion. Se conserva para
 * auditoria aunque el miembro siga perteneciendo a la familia.
 */
public record ConsentimientoRevocado(
        FamiliaId familiaId,
        MiembroId miembroId,
        Instant ocurridoEn
) implements EventoDominio {
}
