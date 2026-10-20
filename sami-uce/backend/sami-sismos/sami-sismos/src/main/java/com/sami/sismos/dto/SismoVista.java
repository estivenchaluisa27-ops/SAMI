package com.sami.sismos.dto;

import com.sami.sismos.model.Sismo;

import java.time.Instant;

/** Lo que se envía al mapa: el sismo más su color (clase) calculado en el momento de la consulta. */
public record SismoVista(String id, double lat, double lng, double profundidad,
                         double mag, String lugar, long tiempo, String clase) {

    public static SismoVista de(Sismo s, Instant ahora) {
        return new SismoVista(
                s.getIdUsgs(),
                s.getLatitud() == null ? 0.0 : s.getLatitud(),
                s.getLongitud() == null ? 0.0 : s.getLongitud(),
                s.getProfundidad() == null ? 0.0 : s.getProfundidad(),
                s.getMagnitud() == null ? 0.0 : s.getMagnitud(),
                s.getLugar(),
                s.getTiempo() == null ? 0L : s.getTiempo().toEpochMilli(),
                s.clase(ahora)
        );
    }
}
