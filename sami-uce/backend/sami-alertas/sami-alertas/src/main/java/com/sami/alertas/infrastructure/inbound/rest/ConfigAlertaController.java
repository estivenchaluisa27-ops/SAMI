package com.sami.alertas.infrastructure.inbound.rest;

import com.sami.alertas.application.service.ConfigAlertaService;
import com.sami.alertas.domain.model.ConfigAlerta;
import com.sami.alertas.infrastructure.inbound.rest.dto.ConfigVista;
import com.sami.alertas.infrastructure.inbound.rest.dto.CrearConfigRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alertas/config")
public class ConfigAlertaController {

    private final ConfigAlertaService servicio;

    public ConfigAlertaController(ConfigAlertaService servicio) {
        this.servicio = servicio;
    }

    /** POST /api/alertas/config  crea una configuracion de umbral. */
    @PostMapping
    public ResponseEntity<ConfigVista> crear(@Valid @RequestBody CrearConfigRequest request) {
        ConfigAlerta configuracion = servicio.crear(
                request.umbralMagnitud(), request.region(), request.activo());
        return ResponseEntity.status(HttpStatus.CREATED).body(ConfigVista.de(configuracion));
    }

    /** GET /api/alertas/config  lista las configuraciones registradas. */
    @GetMapping
    public List<ConfigVista> listar() {
        return servicio.listarTodas().stream().map(ConfigVista::de).toList();
    }
}
