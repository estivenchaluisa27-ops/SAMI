package com.sami.usuarios.infrastructure.inbound.rest;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/estado")
public class EstadoController {

    @GetMapping
    public Map<String, Object> estado() {
        return Map.of(
                "servicio", "sami-usuarios",
                "estado", "ok",
                "puerto", 8082,
                "funcion", "Registro, login y JWT para SAMI"
        );
    }
}
