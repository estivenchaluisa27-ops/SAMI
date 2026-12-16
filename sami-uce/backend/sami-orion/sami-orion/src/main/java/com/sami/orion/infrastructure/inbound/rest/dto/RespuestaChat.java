package com.sami.orion.infrastructure.inbound.rest.dto;

import com.sami.orion.domain.model.RespuestaOrion;

import java.util.List;

/** Respuesta de POST /api/orion/chat. */
public record RespuestaChat(String respuesta, String modo,
                            List<String> fuentes, String aviso) {

    public static RespuestaChat de(RespuestaOrion respuesta) {
        return new RespuestaChat(
                respuesta.respuesta(),
                respuesta.modo().etiqueta(),
                respuesta.fuentes(),
                respuesta.aviso());
    }
}
