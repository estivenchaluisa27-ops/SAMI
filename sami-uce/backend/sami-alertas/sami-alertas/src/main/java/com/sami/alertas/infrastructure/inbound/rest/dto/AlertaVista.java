package com.sami.alertas.infrastructure.inbound.rest.dto;

import com.sami.alertas.domain.model.Alerta;

/** Vista publica de una alerta programada, enviada o fallida. */
public record AlertaVista(
        String id,
        String sismoReferencia,
        double magnitud,
        String region,
        String estado,
        int intentos,
        String programadaEn,
        boolean puedeReintentarse
) {

    public static AlertaVista de(Alerta alerta) {
        return new AlertaVista(
                alerta.getId().valor(),
                alerta.getSismoReferencia(),
                alerta.getMagnitud(),
                alerta.getRegion(),
                alerta.getEstado().name(),
                alerta.getIntentos(),
                alerta.getProgramadaEn().toString(),
                alerta.puedeReintentarse()
        );
    }
}
