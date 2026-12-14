package com.sami.familia.infrastructure.inbound.rest.dto;

import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.Miembro;

import java.time.Instant;
import java.util.List;

/** Vista publica de una familia con su circulo de miembros. */
public record FamiliaVista(
        String id,
        String nombre,
        String propietario,
        int totalMiembros,
        List<MiembroVista> miembros
) {

    public static FamiliaVista de(Familia familia, Instant ahora) {
        List<MiembroVista> vistas = familia.miembros().stream()
                .map((Miembro miembro) -> MiembroVista.de(miembro, ahora))
                .toList();
        return new FamiliaVista(
                familia.getId().valor(),
                familia.getNombre().valor(),
                familia.getPropietario().valor(),
                vistas.size(),
                vistas
        );
    }
}
