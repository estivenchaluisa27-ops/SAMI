package com.sami.usuarios.domain.port;

import com.sami.usuarios.domain.event.EventoDominio;

import java.util.List;

/**
 * Puerto de salida para publicar eventos de dominio. La aplicacion no conoce
 * el mecanismo concreto (log, cola, bus); la infraestructura lo implementa.
 */
public interface PublicadorEventosPort {

    void publicar(List<EventoDominio> eventos);
}
