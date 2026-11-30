package com.sami.sismos.infrastructure.inbound.rest.dto;

import com.sami.sismos.domain.model.Sismo;

import java.time.Instant;

/** Lo que se envia al mapa: clase por magnitud y antiguedad calculadas en la consulta. */
public record SismoVista(String id, double lat, double lng, double profundidad,
                         double mag, String lugar, long tiempo, String clase, int antiguedad) {

    public static SismoVista de(Sismo sismo, Instant ahora) {
        return new SismoVista(
                sismo.getId().valor(),
                sismo.getCoordenada().latitud(),
                sismo.getCoordenada().longitud(),
                sismo.getProfundidad().kilometros(),
                sismo.getMagnitud().valor(),
                sismo.getLugar().valor(),
                sismo.getTiempo().toEpochMilli(),
                sismo.clase().etiqueta(),
                sismo.antiguedad(ahora).bucket()
        );
    }
}
