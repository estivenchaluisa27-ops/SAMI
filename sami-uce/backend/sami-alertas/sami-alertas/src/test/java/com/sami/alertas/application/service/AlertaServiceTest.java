package com.sami.alertas.application.service;

import com.sami.alertas.domain.event.AlertaEnviada;
import com.sami.alertas.domain.event.AlertaFallida;
import com.sami.alertas.domain.event.AlertaProgramada;
import com.sami.alertas.domain.event.EventoDominio;
import com.sami.alertas.domain.exception.AlertaNoEncontradaException;
import com.sami.alertas.domain.exception.EstadoAlertaInvalidoException;
import com.sami.alertas.domain.exception.MaximoReintentosExcedidoException;
import com.sami.alertas.domain.model.Alerta;
import com.sami.alertas.domain.model.AlertaId;
import com.sami.alertas.domain.model.EstadoAlerta;
import com.sami.alertas.domain.port.AlertaRepositoryPort;
import com.sami.alertas.domain.port.PublicadorEventosPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion con adaptadores en memoria.
 * Verifican que los eventos se publiquen solo despues de persistir.
 */
class AlertaServiceTest {

    private RepositorioFalso repositorio;
    private PublicadorFalso publicador;
    private AlertaService servicio;
    private List<String> orden;

    @BeforeEach
    void preparar() {
        orden = new ArrayList<>();
        repositorio = new RepositorioFalso(orden);
        publicador = new PublicadorFalso(orden);
        servicio = new AlertaService(repositorio, publicador);
    }

    @Test
    void programarPersisteAntesDePublicarYGeneraAlertaProgramada() {
        Alerta alerta = servicio.programar("sismo-1", 6.4, "Costa");

        assertEquals(List.of("persistir", "publicar"), orden);
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(AlertaProgramada.class, publicador.eventos.get(0));
        assertTrue(repositorio.datos.containsKey(alerta.getId().valor()));
        assertTrue(repositorio.datos.get(alerta.getId().valor()).eventosDominio().isEmpty(),
                "Los eventos se limpian despues de publicarlos");
    }

    @Test
    void marcarEnviadaPersisteYPublicaAlertaEnviada() {
        Alerta alerta = servicio.programar("sismo-1", 6.4, "Costa");
        orden.clear();
        publicador.eventos.clear();

        Alerta enviada = servicio.marcarEnviada(alerta.getId().valor());

        assertEquals(List.of("persistir", "publicar"), orden);
        assertEquals(EstadoAlerta.ENVIADA, enviada.getEstado());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(AlertaEnviada.class, publicador.eventos.get(0));
    }

    @Test
    void marcarFallidaPersisteYPublicaAlertaFallida() {
        Alerta alerta = servicio.programar("sismo-1", 6.4, "Costa");
        orden.clear();
        publicador.eventos.clear();

        Alerta fallida = servicio.marcarFallida(alerta.getId().valor());

        assertEquals(List.of("persistir", "publicar"), orden);
        assertEquals(EstadoAlerta.FALLIDA, fallida.getEstado());
        assertEquals(1, fallida.getIntentos());
        assertInstanceOf(AlertaFallida.class, publicador.eventos.get(0));
    }

    @Test
    void noSePuedeEnviarDosVecesLaMismaAlerta() {
        Alerta alerta = servicio.programar("sismo-1", 6.4, "Costa");
        servicio.marcarEnviada(alerta.getId().valor());

        assertThrows(EstadoAlertaInvalidoException.class,
                () -> servicio.marcarEnviada(alerta.getId().valor()));
    }

    @Test
    void elCuartoFalloLanzaMaximoReintentosExcedido() {
        Alerta alerta = servicio.programar("sismo-1", 6.4, "Costa");
        servicio.marcarFallida(alerta.getId().valor());
        servicio.marcarFallida(alerta.getId().valor());
        servicio.marcarFallida(alerta.getId().valor());

        assertThrows(MaximoReintentosExcedidoException.class,
                () -> servicio.marcarFallida(alerta.getId().valor()));
    }

    @Test
    void buscarInexistenteDevuelveVacioYLosCambiosLanzanNoEncontrada() {
        assertTrue(servicio.buscar("no-existe").isEmpty());
        assertThrows(AlertaNoEncontradaException.class,
                () -> servicio.marcarEnviada("no-existe"));
        assertThrows(AlertaNoEncontradaException.class,
                () -> servicio.marcarFallida("no-existe"));
    }

    @Test
    void siLaPersistenciaFallaNoSePublicaNada() {
        repositorio.error = new IllegalStateException("base de datos no disponible");

        assertThrows(IllegalStateException.class,
                () -> servicio.programar("sismo-1", 6.4, "Costa"));
        assertTrue(publicador.eventos.isEmpty(),
                "Si la persistencia falla, no se publican eventos");
    }

    @Test
    void historialYActivasExponenElEstadoPersistido() {
        Alerta primera = servicio.programar("sismo-1", 5.0, "Costa");
        servicio.programar("sismo-2", 6.0, "Sierra");

        assertEquals(2, servicio.historial().size());
        assertEquals(2, servicio.activas().size());
        assertEquals(2, servicio.total());

        servicio.marcarEnviada(primera.getId().valor());

        assertEquals(1, servicio.activas().size());
        assertEquals("sismo-2", servicio.activas().get(0).getSismoReferencia());
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class RepositorioFalso implements AlertaRepositoryPort {
        private final Map<String, Alerta> datos = new LinkedHashMap<>();
        private final List<String> orden;
        private RuntimeException error;

        private RepositorioFalso(List<String> orden) {
            this.orden = orden;
        }

        @Override
        public Optional<Alerta> buscarPorId(AlertaId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public Alerta guardar(Alerta alerta) {
            if (error != null) {
                throw error;
            }
            orden.add("persistir");
            datos.put(alerta.getId().valor(), alerta);
            return alerta;
        }

        @Override
        public List<Alerta> listarTodas() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public List<Alerta> listarProgramadas() {
            return datos.values().stream()
                    .filter(alerta -> alerta.getEstado() == EstadoAlerta.PROGRAMADA)
                    .toList();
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
