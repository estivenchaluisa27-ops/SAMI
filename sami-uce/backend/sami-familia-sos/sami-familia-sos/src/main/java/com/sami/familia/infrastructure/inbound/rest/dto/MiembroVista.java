package com.sami.familia.infrastructure.inbound.rest.dto;

import com.sami.familia.domain.model.Coordenada;
import com.sami.familia.domain.model.FrescuraUbicacion;
import com.sami.familia.domain.model.Miembro;

import java.time.Instant;

/** Vista publica de un miembro: frescura y consentimiento ya calculados. */
public record MiembroVista(
        String id,
        String nombre,
        String email,
        Double latitud,
        Double longitud,
        String ultimaActualizacion,
        String frescura,
        String colorFrescura,
        boolean consentimientoOtorgado
) {

    public static MiembroVista de(Miembro miembro, Instant ahora) {
        Coordenada ubicacion = miembro.getUltimaUbicacion();
        FrescuraUbicacion frescura = miembro.frescura(ahora);
        return new MiembroVista(
                miembro.getId().valor(),
                miembro.getNombre(),
                miembro.getContacto().valor(),
                ubicacion == null ? null : ubicacion.latitud(),
                ubicacion == null ? null : ubicacion.longitud(),
                miembro.getUltimaActualizacion() == null
                        ? null
                        : miembro.getUltimaActualizacion().toString(),
                frescura.name(),
                frescura.color(),
                miembro.getConsentimiento().otorgado()
        );
    }
}
