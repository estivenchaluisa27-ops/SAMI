package com.sami.sismos.infrastructure.inbound.rest;

import com.sami.sismos.application.service.SismoService;
import com.sami.sismos.domain.model.ClaseSismo;
import com.sami.sismos.infrastructure.inbound.rest.dto.RespuestaSismos;
import com.sami.sismos.infrastructure.inbound.rest.dto.SismoVista;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class SismoController {

    private static final Set<String> CLASES = Set.of("rojo", "naranja", "verde");

    private final SismoService servicio;

    public SismoController(SismoService servicio) {
        this.servicio = servicio;
    }

    /** GET /api/sismos             todos los de la ultima semana
     *  GET /api/sismos?clase=rojo  solo magnitud >= 6.0 (naranja 4.0-5.9, verde < 4.0)
     *  GET /api/sismos?magMin=5    solo magnitud 5 o mayor */
    @GetMapping("/sismos")
    public RespuestaSismos listar(@RequestParam(name = "clase", required = false) String clase,
                                  @RequestParam(name = "magMin", required = false) Double magMin) {
        if (clase != null && !CLASES.contains(clase)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El parametro clase debe ser rojo, naranja o verde");
        }

        Instant ahora = Instant.now();
        List<SismoVista> sismos = servicio.listar(clase, magMin).stream()
                .map(s -> SismoVista.de(s, ahora))
                .toList();

        Map<String, Long> conteo = new LinkedHashMap<>();
        for (ClaseSismo claseSismo : ClaseSismo.values()) {
            String etiqueta = claseSismo.etiqueta();
            conteo.put(etiqueta, sismos.stream().filter(s -> s.clase().equals(etiqueta)).count());
        }

        Instant ultima = servicio.ultimaActualizacion();
        return new RespuestaSismos(
                "USGS",
                "Dato preliminar de USGS. Para informacion oficial en Ecuador consulta al IGEPN.",
                ultima == null ? null : ultima.toString(),
                sismos.size(),
                conteo,
                sismos
        );
    }

    /** GET /api/sismos/{id}  un sismo concreto (por su id de USGS) */
    @GetMapping("/sismos/{id}")
    public ResponseEntity<SismoVista> uno(@PathVariable("id") String id) {
        Instant ahora = Instant.now();
        return servicio.buscar(id)
                .map(s -> ResponseEntity.ok(SismoVista.de(s, ahora)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** GET /api/estado  para saber si el servicio esta vivo y cuando se actualizo por ultima vez */
    @GetMapping("/estado")
    public Map<String, Object> estado() {
        Map<String, Object> m = new LinkedHashMap<>();
        long total = servicio.totalGuardados();
        m.put("servicio", "sami-sismos");
        m.put("estado", total > 0 ? "ok" : "sin datos todavia");
        m.put("sismosGuardados", total);
        m.put("ultimaActualizacion", servicio.ultimaActualizacion() == null ? null : servicio.ultimaActualizacion().toString());
        m.put("ultimoError", servicio.ultimoError());
        return m;
    }
}
