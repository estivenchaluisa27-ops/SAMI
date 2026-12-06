package com.sami.familia.infrastructure.inbound.rest;

import com.sami.familia.application.service.FamiliaService;
import com.sami.familia.application.service.SosService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** GET /api/estado: salud del microservicio Familia + SOS. */
@RestController
@RequestMapping("/api/estado")
public class EstadoController {

    private final FamiliaService familias;
    private final SosService sos;

    public EstadoController(FamiliaService familias, SosService sos) {
        this.familias = familias;
        this.sos = sos;
    }

    @GetMapping
    public Map<String, Object> estado() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("servicio", "sami-familia-sos");
        estado.put("estado", "ok");
        estado.put("puerto", 8083);
        estado.put("familias", familias.totalFamilias());
        estado.put("sosActivos", sos.listarActivos().size());
        estado.put("funcion", "Familia, consentimiento LOPDP y SOS para SAMI");
        return estado;
    }
}
