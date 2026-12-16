package com.sami.orion.infrastructure.outbound.sismos;

import com.sami.orion.domain.exception.SismosNoDisponiblesException;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.port.SismosPort;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador de salida hacia sami-sismos (GET /api/sismos).
 * El contrato se conserva: ambito y limite son parametros opcionales.
 */
public class SismosRestAdapter implements SismosPort {

    private final RestClient rest;

    public SismosRestAdapter(RestClient rest) {
        this.rest = rest;
    }

    @Override
    public ConsultaSismos consultar(AmbitoConsulta ambito, int limite) {
        AmbitoConsulta efectivo = ambito == null ? AmbitoConsulta.POR_DEFECTO : ambito;
        try {
            JsonNode raiz = rest.get()
                    .uri(constructor -> {
                        constructor.path("/api/sismos")
                                .queryParam("ambito", efectivo.etiqueta());
                        if (limite > 0) {
                            constructor.queryParam("limite", limite);
                        }
                        return constructor.build();
                    })
                    .retrieve()
                    .body(JsonNode.class);

            return mapear(raiz);
        } catch (RestClientException e) {
            throw new SismosNoDisponiblesException(
                    "sami-sismos no respondio a la consulta de " + efectivo.etiqueta(), e);
        }
    }

    private ConsultaSismos mapear(JsonNode raiz) {
        if (raiz == null || !raiz.path("sismos").isArray()) {
            throw new SismosNoDisponiblesException("sami-sismos devolvio una respuesta inesperada");
        }

        List<SismoResumen> sismos = new ArrayList<>();
        for (JsonNode nodo : raiz.path("sismos")) {
            long tiempo = nodo.path("tiempo").asLong(0);
            if (tiempo <= 0) {
                continue;
            }
            sismos.add(new SismoResumen(
                    nodo.path("id").asText("sin-id"),
                    nodo.path("mag").asDouble(0),
                    nodo.path("lugar").asText("Ubicacion no disponible"),
                    Instant.ofEpochMilli(tiempo),
                    nodo.path("profundidad").asDouble(0)
            ));
        }

        Map<String, Long> conteo = new LinkedHashMap<>();
        JsonNode conteoNodo = raiz.path("conteo");
        for (String clase : List.of("rojo", "naranja", "verde")) {
            conteo.put(clase, conteoNodo.path(clase).asLong(0));
        }

        String actualizado = raiz.path("actualizado").asText("");
        return new ConsultaSismos(sismos, conteo, actualizado.isBlank() ? null : actualizado);
    }
}
