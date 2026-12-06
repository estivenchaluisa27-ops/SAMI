package com.sami.familia.application.service;

import com.sami.familia.domain.event.ConsentimientoRevocado;
import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.event.FamiliaRegistrada;
import com.sami.familia.domain.event.MiembroAgregado;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.exception.MaximoMiembrosExcedidoException;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import com.sami.familia.domain.port.PublicadorEventosPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion con adaptadores en memoria.
 * Verifican que los eventos se publiquen solo despues de persistir.
 */
class FamiliaServiceTest {

    private RepositorioFalso repositorio;
    private PublicadorFalso publicador;
    private FamiliaService servicio;
    private List<String> orden;

    @BeforeEach
    void preparar() {
        orden = new ArrayList<>();
        repositorio = new RepositorioFalso(orden);
        publicador = new PublicadorFalso(orden);
        servicio = new FamiliaService(repositorio, publicador);
    }

    @Test
    void registrarPersisteAntesDePublicarYGeneraFamiliaRegistrada() {
        Familia creada = servicio.registrar("Los Perez", "ana@sami.test");

        assertEquals(List.of("persistir", "publicar"), orden);
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(FamiliaRegistrada.class, publicador.eventos.get(0));
        assertTrue(repositorio.datos.containsKey(creada.getId().valor()));
        assertTrue(repositorio.datos.get(creada.getId().valor()).eventosDominio().isEmpty(),
                "Los eventos se limpian despues de publicarlos");
    }

    @Test
    void agregarMiembroPersisteYPublicaMiembroAgregado() {
        Familia familia = servicio.registrar("Los Perez", "ana@sami.test");
        orden.clear();
        publicador.eventos.clear();

        Miembro miembro = servicio.agregarMiembro(
                familia.getId().valor(), "Mama", "mama@sami.test", true);

        assertEquals(List.of("persistir", "publicar"), orden);
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(MiembroAgregado.class, publicador.eventos.get(0));
        assertEquals("Mama", miembro.getNombre());
        assertEquals(1, servicio.buscar(familia.getId().valor()).orElseThrow().miembros().size());
    }

    @Test
    void unCuartoMiembroLanzaMaximoMiembrosExcedido() {
        Familia familia = servicio.registrar("Los Perez", "ana@sami.test");
        servicio.agregarMiembro(familia.getId().valor(), "Mama", "mama@sami.test", true);
        servicio.agregarMiembro(familia.getId().valor(), "Papa", "papa@sami.test", true);
        servicio.agregarMiembro(familia.getId().valor(), "Hermano", "hermano@sami.test", true);

        assertThrows(MaximoMiembrosExcedidoException.class,
                () -> servicio.agregarMiembro(
                        familia.getId().valor(), "Abuela", "abuela@sami.test", true));
    }

    @Test
    void revocarConsentimientoPersisteYPublicaConsentimientoRevocado() {
        Familia familia = servicio.registrar("Los Perez", "ana@sami.test");
        Miembro miembro = servicio.agregarMiembro(
                familia.getId().valor(), "Mama", "mama@sami.test", true);
        orden.clear();
        publicador.eventos.clear();

        Miembro revocado = servicio.cambiarConsentimiento(
                familia.getId().valor(), miembro.getId().valor(), false);

        assertEquals(List.of("persistir", "publicar"), orden);
        assertFalse(revocado.getConsentimiento().otorgado());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(ConsentimientoRevocado.class, publicador.eventos.get(0));
    }

    @Test
    void actualizarUbicacionPersisteYDevuelveElMiembroConFrescura() {
        Familia familia = servicio.registrar("Los Perez", "ana@sami.test");
        Miembro miembro = servicio.agregarMiembro(
                familia.getId().valor(), "Mama", "mama@sami.test", true);

        Miembro actualizado = servicio.actualizarUbicacion(
                familia.getId().valor(), miembro.getId().valor(), -0.2, -78.5);

        assertEquals(-0.2, actualizado.getUltimaUbicacion().latitud());
        assertEquals(-78.5, actualizado.getUltimaUbicacion().longitud());
        assertTrue(actualizado.tieneUbicacion());
    }

    @Test
    void buscarInexistenteDevuelveVacioYLasMutacionesLanzanNoEncontrada() {
        assertTrue(servicio.buscar("no-existe").isEmpty());
        assertThrows(FamiliaNoEncontradaException.class,
                () -> servicio.agregarMiembro("no-existe", "Mama", "mama@sami.test", true));
    }

    @Test
    void siLaPersistenciaFallaNoSePublicaNada() {
        repositorio.error = new IllegalStateException("base de datos no disponible");

        assertThrows(IllegalStateException.class,
                () -> servicio.registrar("Los Perez", "ana@sami.test"));
        assertTrue(publicador.eventos.isEmpty(),
                "Si la persistencia falla, no se publican eventos");
    }

    @Test
    void eliminarMiembroGuardaLaFamiliaSinGenerarEventos() {
        Familia familia = servicio.registrar("Los Perez", "ana@sami.test");
        Miembro miembro = servicio.agregarMiembro(
                familia.getId().valor(), "Mama", "mama@sami.test", true);
        orden.clear();
        publicador.eventos.clear();

        servicio.eliminarMiembro(familia.getId().valor(), miembro.getId().valor());

        assertEquals(List.of("persistir"), orden);
        assertTrue(publicador.eventos.isEmpty());
        assertTrue(servicio.buscar(familia.getId().valor()).orElseThrow().miembros().isEmpty());
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class RepositorioFalso implements FamiliaRepositoryPort {
        private final Map<String, Familia> datos = new LinkedHashMap<>();
        private final List<String> orden;
        private RuntimeException error;

        private RepositorioFalso(List<String> orden) {
            this.orden = orden;
        }

        @Override
        public Optional<Familia> buscarPorId(FamiliaId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public Familia guardar(Familia familia) {
            if (error != null) {
                throw error;
            }
            orden.add("persistir");
            datos.put(familia.getId().valor(), familia);
            return familia;
        }

        @Override
        public List<Familia> listarTodas() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public long contar() {
            return datos.size();
        }
    }

    private static class PublicadorFalso implements PublicadorEventosPort {
        private final List<EventoDominio> eventos = new ArrayList<>();
        private final List<String> orden;

        private PublicadorFalso(List<String> orden) {
            this.orden = orden;
        }

        @Override
        public void publicar(List<EventoDominio> nuevos) {
            orden.add("publicar");
            eventos.addAll(nuevos);
        }
    }
}
