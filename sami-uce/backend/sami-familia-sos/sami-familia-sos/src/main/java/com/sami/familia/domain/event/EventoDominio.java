package com.sami.familia.domain.event;

import java.time.Instant;

/**
 * Contrato comun de los eventos de dominio del contexto Familia y SOS.
 * Un evento describe algo que ya ocurrio en el negocio.
 */
public interface EventoDominio {

    Instant ocurridoEn();
}
