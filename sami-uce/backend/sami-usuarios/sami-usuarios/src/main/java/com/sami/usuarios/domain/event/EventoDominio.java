package com.sami.usuarios.domain.event;

import java.time.Instant;

/**
 * Contrato comun de los eventos de dominio del contexto Identidad y Accesos.
 * Un evento describe algo que ya ocurrio en el negocio.
 */
public interface EventoDominio {

    Instant ocurridoEn();
}
