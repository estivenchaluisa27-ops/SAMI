package com.sami.familia.infrastructure.inbound.rest;

import com.sami.familia.application.service.FamiliaService;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.infrastructure.inbound.rest.dto.ActualizarUbicacionRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.AgregarMiembroRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.CambiarConsentimientoRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.CrearFamiliaRequest;
import com.sami.familia.infrastructure.inbound.rest.dto.FamiliaVista;
import com.sami.familia.infrastructure.inbound.rest.dto.MiembroVista;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api")
public class FamiliaController {

    private final FamiliaService servicio;

    public FamiliaController(FamiliaService servicio) {
        this.servicio = servicio;
    }

    /** POST /api/familias  crea una familia y su primer evento de dominio. */
    @PostMapping("/familias")
    public ResponseEntity<FamiliaVista> crear(@Valid @RequestBody CrearFamiliaRequest request) {
        Familia familia = servicio.registrar(request.nombre(), request.propietario());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(FamiliaVista.de(familia, Instant.now()));
    }

    /** GET /api/familias/{id}  familia con sus miembros y frescura de ubicacion. */
    @GetMapping("/familias/{id}")
    public ResponseEntity<FamiliaVista> una(@PathVariable("id") String id) {
        Instant ahora = Instant.now();
        Familia familia = servicio.buscar(id)
                .orElseThrow(() -> new FamiliaNoEncontradaException(
                        "La familia no existe: " + id));
        return ResponseEntity.ok(FamiliaVista.de(familia, ahora));
    }

    /** POST /api/familias/{id}/miembros  maximo tres miembros por familia. */
    @PostMapping("/familias/{id}/miembros")
    public ResponseEntity<MiembroVista> agregarMiembro(@PathVariable("id") String id,
                                                       @Valid @RequestBody AgregarMiembroRequest request) {
        Miembro miembro = servicio.agregarMiembro(
                id,
                request.nombre(),
                request.email(),
                request.otorgado()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MiembroVista.de(miembro, Instant.now()));
    }

    /** DELETE /api/familias/{id}/miembros/{miembroId}  revoca el acceso. */
    @DeleteMapping("/familias/{id}/miembros/{miembroId}")
    public ResponseEntity<Void> eliminarMiembro(@PathVariable("id") String id,
                                                @PathVariable("miembroId") String miembroId) {
        servicio.eliminarMiembro(id, miembroId);
        return ResponseEntity.noContent().build();
    }

    /** PATCH consentimiento LOPDP: false deja de compartir ubicacion. */
    @PatchMapping("/familias/{id}/miembros/{miembroId}/consentimiento")
    public ResponseEntity<MiembroVista> cambiarConsentimiento(
            @PathVariable("id") String id,
            @PathVariable("miembroId") String miembroId,
            @Valid @RequestBody CambiarConsentimientoRequest request) {
        Miembro miembro = servicio.cambiarConsentimiento(id, miembroId, request.otorgado());
        return ResponseEntity.ok(MiembroVista.de(miembro, Instant.now()));
    }

    /** PUT ubicacion: la frescura (RECIENTE/DEL_DIA/ANTIGUA) se deriva. */
    @PutMapping("/familias/{id}/miembros/{miembroId}/ubicacion")
    public ResponseEntity<MiembroVista> actualizarUbicacion(
            @PathVariable("id") String id,
            @PathVariable("miembroId") String miembroId,
            @Valid @RequestBody ActualizarUbicacionRequest request) {
        Miembro miembro = servicio.actualizarUbicacion(
                id, miembroId, request.latitud(), request.longitud());
        return ResponseEntity.ok(MiembroVista.de(miembro, Instant.now()));
    }
}
