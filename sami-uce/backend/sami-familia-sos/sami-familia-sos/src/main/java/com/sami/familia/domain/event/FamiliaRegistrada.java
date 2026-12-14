package com.sami.familia.domain.event;

import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.NombreFamilia;

import java.time.Instant;

/**
 * Evento: se creo una familia nueva en SAMI.
 */
public record FamiliaRegistrada(
        FamiliaId familiaId,
        NombreFamilia nombre,
        Email propietario,
        Instant ocurridoEn
) implements EventoDominio {
}
