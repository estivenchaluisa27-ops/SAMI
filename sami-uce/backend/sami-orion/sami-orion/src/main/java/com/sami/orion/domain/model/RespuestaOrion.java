package com.sami.orion.domain.model;

import java.util.List;

/** Respuesta de ORION al navegador. */
public record RespuestaOrion(String respuesta,
                             ModoRespuesta modo,
                             List<String> fuentes,
                             String aviso) {

    public RespuestaOrion {
        if (respuesta == null || respuesta.isBlank()) {
            throw new IllegalArgumentException("La respuesta de ORION no puede estar vacia");
        }
        respuesta = respuesta.trim();
        modo = modo == null ? ModoRespuesta.DATOS : modo;
        fuentes = fuentes == null || fuentes.isEmpty() ? List.of("USGS") : List.copyOf(fuentes);
        aviso = aviso == null || aviso.isBlank() ? Avisos.AVISO_GENERAL : aviso.trim();
    }
}
