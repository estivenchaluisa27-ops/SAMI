package com.sami.familia.infrastructure.inbound.rest.dto;

import com.sami.familia.domain.model.Sos;

import java.time.Instant;

/** Vista publica de un SOS. El token solo se devuelve al crear el SOS. */
public record SosVista(
        String id,
        String familiaId,
        String estado,
        String prioridad,
        String ciudadano,
        double latitud,
        double longitud,
        String activadoEn,
        String rescatistaId,
        String tokenConfirmacion
) {

    public static SosVista de(Sos sos, Instant ahora) {
        return new SosVista(
                sos.getId().valor(),
                sos.getFamiliaOrigen().valor(),
                sos.getEstado().name(),
                sos.getPrioridad().etiqueta(),
                sos.getCiudadano().valor(),
                sos.getUbicacion().latitud(),
                sos.getUbicacion().longitud(),
                sos.getActivadoEn().toString(),
                sos.getRescatistaId(),
                null
        );
    }

    public static SosVista creada(Sos sos, String tokenConfirmacion, Instant ahora) {
        return new SosVista(
                sos.getId().valor(),
                sos.getFamiliaOrigen().valor(),
                sos.getEstado().name(),
                sos.getPrioridad().etiqueta(),
                sos.getCiudadano().valor(),
                sos.getUbicacion().latitud(),
                sos.getUbicacion().longitud(),
                sos.getActivadoEn().toString(),
                sos.getRescatistaId(),
                tokenConfirmacion
        );
    }
}
