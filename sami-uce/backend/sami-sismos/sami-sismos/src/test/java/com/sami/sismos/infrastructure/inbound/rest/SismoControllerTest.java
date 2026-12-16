package com.sami.sismos.infrastructure.inbound.rest;

import com.sami.sismos.application.service.SismoService;
import com.sami.sismos.domain.model.Coordenada;
import com.sami.sismos.domain.model.Lugar;
import com.sami.sismos.domain.model.Magnitud;
import com.sami.sismos.domain.model.Profundidad;
import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.model.SismoId;
import com.sami.sismos.domain.port.FuenteSismosPort;
import com.sami.sismos.domain.port.SismoRepositoryPort;
import com.sami.sismos.infrastructure.inbound.rest.dto.RespuestaSismos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del contrato REST de /api/sismos sin levantar Spring: el controlador
 * es un objeto normal y el servicio usa adaptadores en memoria.
 */
class SismoControllerTest {

    private RepositorioFalso repositorio;
    private SismoController controlador;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioFalso();
        SismoService servicio = new SismoService(new FuenteVacia(), repositorio, nuevos -> { });
        controlador = new SismoController(servicio);

        Instant ahora = Instant.now();
        repositorio.datos.put("ec-1", sismo("ec-1", "Muisne, Ecuador", -0.5, -80.0, 6.2, ahora));
        repositorio.datos.put("ec-2", sismo("ec-2", "Quito, Ecuador", -0.2, -78.5, 3.1, ahora.minusSeconds(60)));
        repositorio.datos.put("alaska", sismo("alaska", "Anchorage, Alaska", 61.0, -150.0, 5.0, ahora));
    }

    private Sismo sismo(String id, String lugar, double lat, double lng,
                        double mag, Instant tiempo) {
        return Sismo.rehidratar(
                new SismoId(id),
                new Magnitud(mag),
                new Lugar(lugar),
                new Coordenada(lat, lng),
                new Profundidad(10.0),
                tiempo);
    }

    @Test
    void sinAmbitoConservaElMundoYLosConteosPorClase() {
        RespuestaSismos respuesta = controlador.listar(null, null, null, null);

        assertEquals(3, respuesta.total());
        assertEquals(3, respuesta.sismos().size());
        assertEquals(1L, respuesta.conteo().get("rojo"));
        assertEquals(1L, respuesta.conteo().get("naranja"));
        assertEquals(1L, respuesta.conteo().get("verde"));
        assertEquals("USGS", respuesta.fuente());
    }

    @Test
    void ambitoEcuadorFiltraListaYConteos() {
        RespuestaSismos respuesta = controlador.listar(null, null, "ecuador", null);

        assertEquals(2, respuesta.total());
        assertTrue(respuesta.sismos().stream().allMatch(s -> s.id().startsWith("ec-")));
        assertEquals(1L, respuesta.conteo().get("rojo"));
        assertEquals(0L, respuesta.conteo().get("naranja"));
        assertEquals(1L, respuesta.conteo().get("verde"));
    }

    @Test
    void elLimiteRecortaLaListaPeroNoLosConteosDelAmbito() {
        RespuestaSismos respuesta = controlador.listar(null, null, "ecuador", 1);

        assertEquals(1, respuesta.total());
        assertEquals(1, respuesta.sismos().size());
        assertEquals(1L, respuesta.conteo().get("rojo"));
        assertEquals(1L, respuesta.conteo().get("verde"),
                "Los conteos describen todo el ambito, no solo la pagina");
    }

    @Test
    void losFiltrosExistentesSiguenFuncionandoConAmbito() {
        RespuestaSismos respuesta = controlador.listar("rojo", null, "ecuador", null);

        assertEquals(1, respuesta.total());
        assertEquals("ec-1", respuesta.sismos().get(0).id());
    }

    @Test
    void rechazaAmbitoYLimiteInvalidos() {
        ResponseStatusException ambito = assertThrows(ResponseStatusException.class,
                () -> controlador.listar(null, null, "galapagos", null));
        assertEquals(HttpStatus.BAD_REQUEST, ambito.getStatusCode());

        ResponseStatusException limite = assertThrows(ResponseStatusException.class,
                () -> controlador.listar(null, null, null, 0));
        assertEquals(HttpStatus.BAD_REQUEST, limite.getStatusCode());
    }

    @Test
    void ambitoEcuadorQuedaVacioSiSoloHayEventosDeOtrosPaises() {
        repositorio.datos.clear();
        Instant ahora = Instant.now();
        repositorio.datos.put("texas", sismo("texas", "Texas", 31.0, -99.0, 4.2, ahora));
        repositorio.datos.put("alaska", sismo("alaska", "Alaska", 61.0, -150.0, 4.5, ahora));
        repositorio.datos.put("california", sismo("california", "California", 36.5, -120.0, 4.1, ahora));

        RespuestaSismos respuesta = controlador.listar(null, null, "ecuador", null);

        assertEquals(0, respuesta.total());
        assertTrue(respuesta.sismos().isEmpty());
        assertEquals(0L, respuesta.conteo().get("rojo"));
        assertEquals(0L, respuesta.conteo().get("naranja"));
        assertEquals(0L, respuesta.conteo().get("verde"));
        assertEquals(3, controlador.listar(null, null, "mundo", null).total());
    }

    private static class FuenteVacia implements FuenteSismosPort {
        @Override
        public List<Sismo> obtenerSemana() {
            return List.of();
        }
    }

    private static class RepositorioFalso implements SismoRepositoryPort {
        private final Map<String, Sismo> datos = new LinkedHashMap<>();

        @Override
        public Optional<Sismo> buscarPorId(SismoId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public List<Sismo> buscarDesde(Instant desde) {
            return datos.values().stream()
                    .filter(s -> !s.getTiempo().isBefore(desde))
                    .toList();
        }

        @Override
        public void guardarTodos(List<Sismo> sismos) {
            for (Sismo sismo : sismos) {
                datos.put(sismo.getId().valor(), sismo);
            }
        }

        @Override
        public long contar() {
            return datos.size();
        }
    }
}
