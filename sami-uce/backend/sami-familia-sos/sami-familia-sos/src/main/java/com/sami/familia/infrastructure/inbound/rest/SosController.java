package com.sami.familia.infrastructure.inbound.rest;

import com.sami.familia.application.result.SosResultado;
import com.sami.familia.application.service.SosService;
import com.sami.familia.domain.exception.SosNoEncontradoException;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.infrastructure.inbound.rest.dto.ActivarSosRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.ConfirmarSosRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.SosVista;
import com.sami.familia.infrastructure.inbound.rest.dto.TomarSosRequest;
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

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SosController {

    private final SosService servicio;

    public SosController(SosService servicio) {
        this.servicio = servicio;
    }

    /**
     * POST /api/sos  primer paso anti-disparo: queda PENDIENTE_CONFIRMACION y
     * devuelve el token. No notifica a nadie.
     */
    @PostMapping("/sos")
    public ResponseEntity<SosVista> activar(@Valid @RequestBody ActivarSosRequest request) {
        SosResultado resultado = servicio.activar(
                request.familiaId(),
                request.ciudadano(),
                request.latitud(),
                request.longitud(),
                request.prioridad()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(SosVista.creada(
                resultado.sos(), resultado.tokenConfirmacion(), Instant.now()));
    }

    /**
     * POST /api/sos/{id}/confirmar  segundo paso: valida el token, pasa a
     * PENDIENTE y dispara la notificacion masiva a los contactos con
     * consentimiento.
     */
    @PostMapping("/sos/{id}/confirmar")
    public SosVista confirmar(@PathVariable("id") String id,
                              @Valid @RequestBody ConfirmarSosRequest request) {
        Sos sos = servicio.confirmar(id, request.tokenConfirmacion());
        return SosVista.de(sos, Instant.now());
    }

    /** GET /api/sos/activos  SOS en PENDIENTE o EN_PROCESO para rescatistas. */
    @GetMapping("/sos/activos")
    public List<SosVista> activos() {
        Instant ahora = Instant.now();
        return servicio.listarActivos().stream()
                .map(sos -> SosVista.de(sos, ahora))
                .toList();
    }

    /** GET /api/sos/{id}  detalle de un SOS. */
    @GetMapping("/sos/{id}")
    public ResponseEntity<SosVista> uno(@PathVariable("id") String id) {
        Instant ahora = Instant.now();
        Sos sos = servicio.buscar(id)
                .orElseThrow(() -> new SosNoEncontradoException("El SOS no existe: " + id));
        return ResponseEntity.ok(SosVista.de(sos, ahora));
    }

    /** PUT /api/sos/{id}/tomar  un rescatista toma el SOS pendiente. */
    @PutMapping("/sos/{id}/tomar")
    public SosVista tomar(@PathVariable("id") String id,
                          @Valid @RequestBody TomarSosRequest request) {
        return SosVista.de(servicio.tomar(id, request.rescatistaId()), Instant.now());
    }

    /** PUT /api/sos/{id}/cerrar  cierra la atencion de un SOS en proceso. */
    @PutMapping("/sos/{id}/cerrar")
    public SosVista cerrar(@PathVariable("id") String id) {
        return SosVista.de(servicio.cerrar(id), Instant.now());
    }

    /** PUT /api/sos/{id}/cancelar  solo antes de que un rescatista lo tome. */
    @PutMapping("/sos/{id}/cancelar")
    public SosVista cancelar(@PathVariable("id") String id) {
        return SosVista.de(servicio.cancelar(id), Instant.now());
    }
}
