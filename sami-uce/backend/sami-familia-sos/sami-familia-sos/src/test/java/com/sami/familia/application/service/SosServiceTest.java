package com.sami.familia.application.service;

import com.sami.familia.application.result.SosResultado;
import com.sami.familia.domain.event.EventoDominio;
import com.sami.familia.domain.event.SosActivado;
import com.sami.familia.domain.event.SosAtendido;
import com.sami.familia.domain.event.SosCancelado;
import com.sami.familia.domain.event.SosConfirmado;
import com.sami.familia.domain.exception.EstadoSosInvalidoException;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.exception.SosNoEncontradoException;
import com.sami.familia.domain.model.ConsentimientoUbicacion;
import com.sami.familia.domain.model.Email;
import com.sami.familia.domain.model.EstadoSos;
import com.sami.familia.domain.model.Familia;
import com.sami.familia.domain.model.FamiliaId;
import com.sami.familia.domain.model.Miembro;
import com.sami.familia.domain.model.MiembroId;
import com.sami.familia.domain.model.NombreFamilia;
import com.sami.familia.domain.model.Sos;
import com.sami.familia.domain.model.SosId;
import com.sami.familia.domain.port.FamiliaRepositoryPort;
import com.sami.familia.domain.port.NotificadorContactosPort;
import com.sami.familia.domain.port.PublicadorEventosPort;
import com.sami.familia.domain.port.SosRepositoryPort;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion del SOS con adaptadores en memoria.
 * Verifican el flujo anti-disparo y la notificacion masiva LOPDP.
 */
class SosServiceTest {

    private RepositorioSosFalso sosRepositorio;
    private RepositorioFamiliaFalso familiaRepositorio;
    private NotificadorFalso notificador;
    private PublicadorFalso publicador;
    private SosService servicio;
    private Familia familia;

    @BeforeEach
    void preparar() {
        sosRepositorio = new RepositorioSosFalso();
        familiaRepositorio = new RepositorioFamiliaFalso();
        notificador = new NotificadorFalso();
        publicador = new PublicadorFalso();
        servicio = new SosService(sosRepositorio, familiaRepositorio, notificador, publicador);

        familia = Familia.registrar(
                new FamiliaId("fam-1"),
                new NombreFamilia("Los Perez"),
                new Email("ana@sami.test")
        );
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-1"),
                "Mama",
                new Email("mama@sami.test"),
                ConsentimientoUbicacion.concedido()
        ));
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-2"),
                "Hermano",
                new Email("hermano@sami.test"),
                ConsentimientoUbicacion.revocado()
        ));
        familia.limpiarEventos();
        familiaRepositorio.guardar(familia);
    }

    @Test
    void activarPersisteYDevuelveTokenSinNotificarNiPublicar() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");

        assertEquals(EstadoSos.PENDIENTE_CONFIRMACION, resultado.sos().getEstado());
        assertNotNull(resultado.tokenConfirmacion());
        assertEquals(resultado.tokenConfirmacion(), resultado.sos().getTokenConfirmacion());
        assertTrue(sosRepositorio.datos.containsKey(resultado.sos().getId().valor()));
        assertTrue(notificador.llamadas.isEmpty(),
                "El primer paso anti-disparo no notifica a nadie");
        assertTrue(publicador.eventos.isEmpty(),
                "El primer paso anti-disparo no publica eventos");
    }

    @Test
    void confirmarDisparaNotificacionMasivaSoloTrasConfirmacion() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");
        assertTrue(notificador.llamadas.isEmpty());

        Sos confirmado = servicio.confirmar(
                resultado.sos().getId().valor(), resultado.tokenConfirmacion());

        assertEquals(EstadoSos.PENDIENTE, confirmado.getEstado());
        assertEquals(1, notificador.llamadas.size(),
                "Al confirmar se dispara la notificacion masiva");
        assertEquals(1, notificador.destinatariosPorLlamada.get(0).size(),
                "Solo recibe la alerta quien tiene consentimiento otorgado");
        assertEquals("mama@sami.test", notificador.destinatariosPorLlamada.get(0).get(0));
        assertTrue(publicador.eventos.stream().anyMatch(e -> e instanceof SosConfirmado));
        assertTrue(publicador.eventos.stream().anyMatch(e -> e instanceof SosActivado));
    }

    @Test
    void confirmarConTokenIncorrectoNoPersisteNoNotificaNiPublica() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "media");

        assertThrows(IllegalArgumentException.class,
                () -> servicio.confirmar(resultado.sos().getId().valor(), "000000"));

        Sos persistido = sosRepositorio.buscarPorId(resultado.sos().getId()).orElseThrow();
        assertEquals(EstadoSos.PENDIENTE_CONFIRMACION, persistido.getEstado());
        assertTrue(notificador.llamadas.isEmpty());
        assertTrue(publicador.eventos.isEmpty());
    }

    @Test
    void noSePuedeConfirmarDosVeces() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");
        servicio.confirmar(resultado.sos().getId().valor(), resultado.tokenConfirmacion());

        assertThrows(EstadoSosInvalidoException.class,
                () -> servicio.confirmar(
                        resultado.sos().getId().valor(), resultado.tokenConfirmacion()));
    }

    @Test
    void tomarYcerrarRecorrenElFlujoDelRescatista() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");
        servicio.confirmar(resultado.sos().getId().valor(), resultado.tokenConfirmacion());
        publicador.eventos.clear();

        Sos tomado = servicio.tomar(resultado.sos().getId().valor(), "rescatista-7");

        assertEquals(EstadoSos.EN_PROCESO, tomado.getEstado());
        assertEquals("rescatista-7", tomado.getRescatistaId());
        assertTrue(publicador.eventos.stream().anyMatch(e -> e instanceof SosAtendido));

        Sos cerrado = servicio.cerrar(resultado.sos().getId().valor());
        assertEquals(EstadoSos.ATENDIDO, cerrado.getEstado());
    }

    @Test
    void cancelarSoloEsValidoAntesDeQueUnRescatistaTomeElSos() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "baja");
        servicio.confirmar(resultado.sos().getId().valor(), resultado.tokenConfirmacion());
        servicio.tomar(resultado.sos().getId().valor(), "rescatista-7");
        publicador.eventos.clear();

        assertThrows(EstadoSosInvalidoException.class,
                () -> servicio.cancelar(resultado.sos().getId().valor()));
        assertTrue(publicador.eventos.isEmpty());
    }

    @Test
    void cancelarUnSosConfirmadoGeneraSosCancelado() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "baja");
        servicio.confirmar(resultado.sos().getId().valor(), resultado.tokenConfirmacion());
        publicador.eventos.clear();

        Sos cancelado = servicio.cancelar(resultado.sos().getId().valor());

        assertEquals(EstadoSos.CANCELADO, cancelado.getEstado());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(SosCancelado.class, publicador.eventos.get(0));
    }

    @Test
    void activarConFamiliaInexistenteLanzaFamiliaNoEncontrada() {
        assertThrows(FamiliaNoEncontradaException.class,
                () -> servicio.activar("no-existe", "ciudadano@sami.test", -0.2, -78.5, "alta"));
    }

    @Test
    void buscarSosInexistenteDevuelveVacioYLasMutacionesLanzanNoEncontrado() {
        assertTrue(servicio.buscar("no-existe").isEmpty());
        assertThrows(SosNoEncontradoException.class,
                () -> servicio.tomar("no-existe", "rescatista-1"));
    }

    @Test
    void siLaPersistenciaFallaAlConfirmarNoSeNotificaNiPublica() {
        SosResultado resultado = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");
        sosRepositorio.error = new IllegalStateException("base de datos no disponible");

        assertThrows(IllegalStateException.class,
                () -> servicio.confirmar(
                        resultado.sos().getId().valor(), resultado.tokenConfirmacion()));
        assertTrue(notificador.llamadas.isEmpty(),
                "Si la persistencia falla, no se notifica a nadie");
        assertTrue(publicador.eventos.isEmpty(),
                "Si la persistencia falla, no se publican eventos");
    }

    @Test
    void listarActivosExcluyeLosPendientesDeConfirmacion() {
        SosResultado pendiente = servicio.activar(
                "fam-1", "ciudadano@sami.test", -0.2, -78.5, "alta");

        assertTrue(servicio.listarActivos().isEmpty());

        servicio.confirmar(pendiente.sos().getId().valor(), pendiente.tokenConfirmacion());
        assertEquals(1, servicio.listarActivos().size());
        assertFalse(servicio.listarActivos().get(0).getEstado()
                == EstadoSos.PENDIENTE_CONFIRMACION);
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class RepositorioSosFalso implements SosRepositoryPort {
        private final Map<String, Sos> datos = new LinkedHashMap<>();
        private RuntimeException error;

        @Override
        public Optional<Sos> buscarPorId(SosId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public Sos guardar(Sos sos) {
            if (error != null) {
                throw error;
            }
            datos.put(sos.getId().valor(), sos);
            return sos;
        }

        @Override
        public List<Sos> listarActivos() {
            return datos.values().stream()
                    .filter(sos -> sos.getEstado() == EstadoSos.PENDIENTE
                            || sos.getEstado() == EstadoSos.EN_PROCESO)
                    .toList();
        }

        @Override
        public List<Sos> listarTodos() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public long contar() {
            return datos.size();
        }
    }

    private static class RepositorioFamiliaFalso implements FamiliaRepositoryPort {
        private final Map<String, Familia> datos = new LinkedHashMap<>();

        @Override
        public Optional<Familia> buscarPorId(FamiliaId id) {
            return Optional.ofNullable(datos.get(id.valor()));
        }

        @Override
        public Familia guardar(Familia familia) {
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

    private static class NotificadorFalso implements NotificadorContactosPort {
        private final List<Familia> llamadas = new ArrayList<>();
        private final List<List<String>> destinatariosPorLlamada = new ArrayList<>();

        @Override
        public void notificarMasivo(Familia familia, Sos sos) {
            llamadas.add(familia);
            destinatariosPorLlamada.add(familia.miembrosConConsentimiento().stream()
                    .map(miembro -> miembro.getContacto().valor())
                    .toList());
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
