package com.sami.sismos.infrastructure.inbound.rest.dto;

import java.util.List;
import java.util.Map;

/** Respuesta de GET /api/sismos. Siempre aclara que el dato es preliminar. */
public record RespuestaSismos(String fuente, String aviso, String actualizado,
                              int total, Map<String, Long> conteo, List<SismoVista> sismos) {
}
