package com.sami.orion.domain.model;

import java.util.List;
import java.util.Map;

/** Respuesta normalizada de sami-sismos para ORION. */
public record ConsultaSismos(List<SismoResumen> sismos,
                             Map<String, Long> conteo,
                             String actualizado) {

    public ConsultaSismos {
        sismos = sismos == null ? List.of() : List.copyOf(sismos);
        conteo = conteo == null ? Map.of() : Map.copyOf(conteo);
    }

    public long conteoDe(String clase) {
        return conteo.getOrDefault(clase, 0L);
    }

    public long total() {
        long suma = conteo.values().stream().mapToLong(Long::longValue).sum();
        return suma > 0 ? suma : sismos.size();
    }

    public boolean vacia() {
        return sismos.isEmpty();
    }
}
