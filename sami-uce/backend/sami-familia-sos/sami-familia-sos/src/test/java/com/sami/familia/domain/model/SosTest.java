package com.sami.familia.domain.model;

import com.sami.familia.domain.event.SosActivado;
import com.sami.familia.domain.event.SosAtendido;
import com.sami.familia.domain.event.SosCancelado;
import com.sami.familia.domain.event.SosConfirmado;
import com.sami.familia.domain.exception.EstadoSosInvalidoException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado Sos: anti-disparo accidental y transiciones de estado.
 * No levantan Spring, ni JPA, ni base de datos.
 */
class SosTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");

    private Sos sos() {
        return Sos.activar(
                new SosId("sos-1"),
                new FamiliaId("fam-1"),
                new Email("ciudadano@sami.test"),
                new Coordenada(-0.2, -78.5),
                PrioridadSos.ALTA,
                AHORA
        );
    }

    @Test
    void activarQuedaPendienteDeConfirmacionYNoGeneraEventos() {
        Sos sos = sos();

        assertEquals(EstadoSos.PENDIENTE_CONFIRMACION, sos.getEstado());
        assertTrue(sos.eventosDominio().isEmpty(),
                "El primer paso anti-disparo no notifica ni publica eventos");
        assertNotNull(sos.getTokenConfirmacion());
        assertEquals(6, sos.getTokenConfirmacion().length());
    }

    @Test
    void confirmarConElTokenCorrectoGeneraSosConfirmadoYSosActivado() {
        Sos sos = sos();

        sos.confirmar(sos.getTokenConfirmacion());

        assertEquals(EstadoSos.PENDIENTE, sos.getEstado());
        assertEquals(2, sos.eventosDominio().size());
        assertInstanceOf(SosConfirmado.class, sos.eventosDominio().get(0));
        assertInstanceOf(SosActivado.class, sos.eventosDominio().get(1));
    }

    @Test
    void confirmarConTokenIncorrectoNoCambiaElEstado() {
        Sos sos = sos();

        assertThrows(IllegalArgumentException.class, () -> sos.confirmar("000000"));
        assertEquals(EstadoSos.PENDIENTE_CONFIRMACION, sos.getEstado());
        assertTrue(sos.eventosDominio().isEmpty());
    }

    @Test
    void noSePuedeConfirmarDosVeces() {
        Sos sos = sos();
        sos.confirmar(sos.getTokenConfirmacion());

        assertThrows(EstadoSosInvalidoException.class,
                () -> sos.confirmar(sos.getTokenConfirmacion()));
    }

    @Test
    void noSePuedeTomarUnSosPendienteDeConfirmacion() {
        Sos sos = sos();

        assertThrows(EstadoSosInvalidoException.class, () -> sos.tomar("rescatista-1"));
    }

    @Test
    void tomarPasaAEnProcesoYGeneraSosAtendido() {
        Sos sos = sos();
        sos.confirmar(sos.getTokenConfirmacion());
        sos.limpiarEventos();

        sos.tomar("rescatista-1");

        assertEquals(EstadoSos.EN_PROCESO, sos.getEstado());
        assertEquals("rescatista-1", sos.getRescatistaId());
        assertEquals(1, sos.eventosDominio().size());
        assertInstanceOf(SosAtendido.class, sos.eventosDominio().get(0));
    }

    @Test
    void cerrarSoloEsValidoDesdeEnProceso() {
        Sos sos = sos();
        sos.confirmar(sos.getTokenConfirmacion());

        assertThrows(EstadoSosInvalidoException.class, sos::cerrar);

        sos.tomar("rescatista-1");
        sos.cerrar();

        assertEquals(EstadoSos.ATENDIDO, sos.getEstado());
    }

    @Test
    void cancelarSoloEsValidoAntesDeQueUnRescatistaTomeElSos() {
        Sos pendiente = sos();
        pendiente.cancelar();
        assertEquals(EstadoSos.CANCELADO, pendiente.getEstado());
        assertInstanceOf(SosCancelado.class, pendiente.eventosDominio().get(0));

        Sos enProceso = sos();
        enProceso.confirmar(enProceso.getTokenConfirmacion());
        enProceso.tomar("rescatista-1");
        assertThrows(EstadoSosInvalidoException.class, enProceso::cancelar);
    }

    @Test
    void rehidratarNoGeneraEventos() {
        Sos sos = Sos.rehidratar(
                new SosId("sos-1"),
                new FamiliaId("fam-1"),
                new Email("ciudadano@sami.test"),
                new Coordenada(-0.2, -78.5),
                PrioridadSos.MEDIA,
                AHORA,
                EstadoSos.PENDIENTE,
                "123456",
                null
        );

        assertTrue(sos.eventosDominio().isEmpty());
        assertEquals(EstadoSos.PENDIENTE, sos.getEstado());
    }

    @Test
    void confirmarDisparaNotificacionMasivaSoloTrasConfirmacion() {
        Sos sos = sos();

        assertTrue(sos.eventosDominio().isEmpty(), "Activar no publica SosActivado");
        sos.confirmar(sos.getTokenConfirmacion());

        assertTrue(sos.eventosDominio().stream()
                .anyMatch(evento -> evento instanceof SosActivado),
                "Solo confirmar publica SosActivado");
    }
}
