package com.sami.alertas.domain.port;

import com.sami.alertas.domain.event.EventoDominio;

import java.util.List;

/**
 * Puerto de salida para publicar eventos de dominio. La aplicacion no conoce
 * el mecanismo concreto (log, cola, bus); la infraestructura lo implementa.
 */
public interface PublicadorEventosPort {

    void publicar(List<EventoDominio> eventos);
}
