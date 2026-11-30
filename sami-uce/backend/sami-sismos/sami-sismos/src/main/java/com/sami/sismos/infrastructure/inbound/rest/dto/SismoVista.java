package com.sami.sismos.infrastructure.inbound.rest.dto;

import com.sami.sismos.domain.model.Sismo;

import java.time.Instant;

/** Lo que se envia al mapa: clase por magnitud y antiguedad calculadas en la consulta. */
public record SismoVista(String id, double lat, double lng, double profundidad,
                         double mag, String lugar, long tiempo, String clase, int antiguedad) {

    public static SismoVista de(Sismo s, Instant ahora) {
        return new SismoVista(
                s.getIdUsgs(),
                s.getLatitud() == null ? 0.0 : s.getLatitud(),
                s.getLongitud() == null ? 0.0 : s.getLongitud(),
                s.getProfundidad() == null ? 0.0 : s.getProfundidad(),
                s.getMagnitud() == null ? 0.0 : s.getMagnitud(),
                s.getLugar(),
                s.getTiempo() == null ? 0L : s.getTiempo().toEpochMilli(),
                s.clase(ahora),
                s.bucketAntiguedad(ahora)
        );
    }
}
