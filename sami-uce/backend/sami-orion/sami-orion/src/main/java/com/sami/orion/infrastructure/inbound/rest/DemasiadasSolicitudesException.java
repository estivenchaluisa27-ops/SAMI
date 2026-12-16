package com.sami.orion.infrastructure.inbound.rest;

/** Limite de peticiones por IP superado (HTTP 429). */
public class DemasiadasSolicitudesException extends RuntimeException {

    public DemasiadasSolicitudesException() {
        super("Demasiadas solicitudes. Espera un minuto antes de volver a preguntar.");
    }
}
