package com.sami.alertas.infrastructure.inbound.rest;

import com.sami.alertas.application.service.AlertaService;
import com.sami.alertas.application.service.ConfigAlertaService;
import com.sami.alertas.domain.model.Alerta;
import com.sami.alertas.infrastructure.inbound.rest.dto.AlertaVista;
import com.sami.alertas.infrastructure.inbound.rest.dto.ProgramarAlertaRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AlertaController {

    private final AlertaService servicio;
    private final ConfigAlertaService configuraciones;

    public AlertaController(AlertaService servicio, ConfigAlertaService configuraciones) {
        this.servicio = servicio;
        this.configuraciones = configuraciones;
    }

    /** POST /api/alertas  programa una alerta manual. */
    @PostMapping("/alertas")
    public ResponseEntity<AlertaVista> programar(@Valid @RequestBody ProgramarAlertaRequest request) {
        Alerta alerta = servicio.programar(
                request.sismoReferencia(), request.magnitud(), request.region());
        return ResponseEntity.status(HttpStatus.CREATED).body(AlertaVista.de(alerta));
    }

    /** GET /api/alertas  historial completo. */
    @GetMapping("/alertas")
    public List<AlertaVista> historial() {
        return servicio.historial().stream().map(AlertaVista::de).toList();
    }

    /** GET /api/alertas/activas  pendientes de envio. */
    @GetMapping("/alertas/activas")
    public List<AlertaVista> activas() {
        return servicio.activas().stream().map(AlertaVista::de).toList();
    }

    /** PUT /api/alertas/{id}/enviar  marca la alerta como enviada. */
    @PutMapping("/alertas/{id}/enviar")
    public AlertaVista enviar(@PathVariable("id") String id) {
        return AlertaVista.de(servicio.marcarEnviada(id));
    }

    /** GET /api/estado  salud del microservicio de alertas. */
    @GetMapping("/estado")
    public Map<String, Object> estado() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("servicio", "sami-alertas");
        estado.put("estado", "ok");
        estado.put("puerto", 8084);
        estado.put("alertas", servicio.total());
        estado.put("configuraciones", configuraciones.total());
        estado.put("funcion", "Configuracion, programacion y envio de alertas para SAMI");
        return estado;
    }
}
