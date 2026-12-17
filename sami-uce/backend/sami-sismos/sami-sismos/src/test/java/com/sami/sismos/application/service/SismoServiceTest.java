package com.sami.sismos.application.service;

import com.sami.sismos.domain.event.EventoDominio;
import com.sami.sismos.domain.event.SismoCorregido;
import com.sami.sismos.domain.event.SismoRegistrado;
import com.sami.sismos.domain.model.AmbitoGeografico;
import com.sami.sismos.domain.model.Coordenada;
import com.sami.sismos.domain.model.Lugar;
import com.sami.sismos.domain.model.Magnitud;
import com.sami.sismos.domain.model.Profundidad;
import com.sami.sismos.domain.model.Sismo;
import com.sami.sismos.domain.model.SismoId;
import com.sami.sismos.domain.port.FuenteSismosPort;
import com.sami.sismos.domain.port.PublicadorEventosPort;
import com.sami.sismos.domain.port.SismoRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion con adaptadores en memoria.
 * Verifican que los eventos se publiquen solo despues de persistir.
 */
class SismoServiceTest {

    private FuenteFalsa fuente;
    private RepositorioFalso repositorio;
    private PublicadorFalso publicador;
    private SismoService servicio;

    @BeforeEach
    void preparar() {
        fuente = new FuenteFalsa();
        repositorio = new RepositorioFalso();
        publicador = new PublicadorFalso();
        servicio = new SismoService(fuente, repositorio, publicador);
    }

    private Sismo sismo(String id, double magnitud, Instant tiempo) {
        return Sismo.registrar(
                new SismoId(id),
                new Magnitud(magnitud),
                new Lugar("Lugar de prueba"),
                new Coordenada(-0.2, -78.5),
                new Profundidad(10.0),
                tiempo
        );
    }

    @Test
    void actualizarGuardaNuevosYPublicaSismoRegistrado() {
        fuente.sismos = List.of(sismo("us-1", 4.5, Instant.now().minus(1, ChronoUnit.HOURS)));

        servicio.actualizar();

        assertEquals(1, repositorio.datos.size());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(SismoRegistrado.class, publicador.eventos.get(0));
        assertTrue(repositorio.datos.get("us-1").eventosDominio().isEmpty(),
                "Los eventos se limpian despues de publicarlos");
        assertNotNull(servicio.ultimaActualizacion());
    }

    @Test
    void actualizarCorrigeYPublicaSismoCorregido() {
        Instant tiempo = Instant.now().minus(1, ChronoUnit.HOURS);
        repositorio.datos.put("us-1", sismo("us-1", 4.0, tiempo));
        fuente.sismos = List.of(sismo("us-1", 5.2, tiempo));

        servicio.actualizar();

        assertEquals(1, repositorio.datos.size());
        assertEquals(5.2, repositorio.datos.get("us-1").getMagnitud().valor());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(SismoCorregido.class, publicador.eventos.get(0));
    }

    @Test
    void siLaFuenteFallaConservaLosDatosYNoPublicaEventos() {
        repositorio.datos.put("us-1", sismo("us-1", 4.0, Instant.now()));
        fuente.error = new IllegalStateException("USGS no responde");

        servicio.actualizar();

        assertEquals(1, repositorio.datos.size());
        assertTrue(publicador.eventos.isEmpty());
        assertEquals("USGS no responde", servicio.ultimoError());
    }

    @Test
    void listarFiltraPorClaseYMagnitudMinima() {
        Instant ahora = Instant.now();
        repositorio.datos.put("rojo", sismo("rojo", 6.5, ahora));
        repositorio.datos.put("naranja", sismo("naranja", 4.5, ahora));
        repositorio.datos.put("verde", sismo("verde", 3.0, ahora));

        assertEquals(1, servicio.listar("rojo", null).size());
        assertEquals(2, servicio.listar(null, 4.0).size());
        assertEquals(0, servicio.listar("verde", 5.0).size());
    }

    @Test
    void actualizarNoDuplicaUnSismoYaGuardado() {
        Instant tiempo = Instant.now().minus(1, ChronoUnit.HOURS);
        repositorio.datos.put("us-1", sismo("us-1", 4.0, tiempo));
        fuente.sismos = List.of(sismo("us-1", 4.0, tiempo));

        servicio.actualizar();

        assertEquals(1, repositorio.datos.size());
        assertTrue(publicador.eventos.isEmpty(),
                "Un sismo sin cambios no debe generar otro evento ni otra fila");
    }

    @Test
    void actualizarSoloGuardaSismosDeLaFuente() {
        fuente.sismos = List.of(sismo("us-1", 4.5, Instant.now()));

        servicio.actualizar();

        assertEquals(Set.of("us-1"), repositorio.datos.keySet(),
                "SAMI no inventa sismos: solo persiste lo que entrega la fuente");
    }

    @Test
    void listarSoloDevuelveLosUltimosSieteDias() {
        Instant ahora = Instant.now();
        repositorio.datos.put("reciente", sismo("reciente", 4.5, ahora.minus(1, ChronoUnit.DAYS)));
        repositorio.datos.put("viejo", sismo("viejo", 4.5, ahora.minus(8, ChronoUnit.DAYS)));

        List<Sismo> visibles = servicio.listar(null, null);

        assertEquals(1, visibles.size());
        assertEquals("reciente", visibles.get(0).getId().valor());
    }

    @Test
    void estadoDelServicioReflejaElUltimoResultado() {
        fuente.sismos = List.of(sismo("us-1", 4.5, Instant.now()));

        servicio.actualizar();

        assertNotNull(servicio.ultimaActualizacion());
        assertNull(servicio.ultimoError());

        fuente.error = new IllegalStateException("USGS no responde");
        servicio.actualizar();

        assertEquals("USGS no responde", servicio.ultimoError());
        assertEquals(1, repositorio.datos.size(), "El error no borra los datos guardados");
    }

    @Test
    void listarFiltraPorAmbitoEcuadorSinPerderLosDelMundo() {
        Instant ahora = Instant.now();
        repositorio.datos.put("ecuador", sismo("ecuador", 4.5, ahora));
        repositorio.datos.put("alaska", Sismo.rehidratar(
                new SismoId("alaska"),
                new Magnitud(5.0),
                new Lugar("70 km al suroeste de Anchorage, Alaska"),
                new Coordenada(61.0, -150.0),
                new Profundidad(30.0),
                ahora));

        assertEquals(1, servicio.listar(null, null, AmbitoGeografico.ECUADOR, null).size());
        assertEquals(2, servicio.listar(null, null, AmbitoGeografico.MUNDO, null).size());
        assertEquals(2, servicio.listar(null, null).size(),
                "El listado historico sigue devolviendo el mundo");
    }

    @Test
    void listarAplicaLimiteDespuesDeFiltrarPorAmbito() {
        Instant ahora = Instant.now();
        repositorio.datos.put("uno", sismo("uno", 4.5, ahora));
        repositorio.datos.put("dos", sismo("dos", 4.5, ahora.minus(1, ChronoUnit.MINUTES)));
        repositorio.datos.put("tres", sismo("tres", 4.5, ahora.minus(2, ChronoUnit.MINUTES)));
        repositorio.datos.put("alaska", Sismo.rehidratar(
                new SismoId("alaska"),
                new Magnitud(5.0),
                new Lugar("Alaska"),
                new Coordenada(61.0, -150.0),
                new Profundidad(30.0),
                ahora));

        List<Sismo> dosPrimeros = servicio.listar(null, null, AmbitoGeografico.ECUADOR, 2);

        assertEquals(2, dosPrimeros.size());
        assertEquals(0, servicio.listar(null, null, AmbitoGeografico.ECUADOR, 0).size());
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class FuenteFalsa implements FuenteSismosPort {
        private List<Sismo> sismos = List.of();
        private RuntimeException error;

        @Override
        public List<Sismo> obtenerSemana() {
            if (error != null) {
                throw error;
            }
            return sismos;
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

    private static class PublicadorFalso implements PublicadorEventosPort {
        private final List<EventoDominio> eventos = new ArrayList<>();

        @Override
        public void publicar(List<EventoDominio> nuevos) {
            eventos.addAll(nuevos);
        }
    }
}
