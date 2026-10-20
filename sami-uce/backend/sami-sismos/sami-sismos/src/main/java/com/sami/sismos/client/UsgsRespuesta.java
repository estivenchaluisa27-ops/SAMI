package com.sami.sismos.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Forma del JSON que entrega USGS. Solo se leen los campos que usamos; el resto se ignora. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UsgsRespuesta(List<Feature> features) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Feature(String id, Propiedades properties, Geometria geometry) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Propiedades(Double mag, String place, Long time) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geometria(List<Double> coordinates) {
    }
}
