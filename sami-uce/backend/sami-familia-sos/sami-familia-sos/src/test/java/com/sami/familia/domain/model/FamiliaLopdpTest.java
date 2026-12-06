package com.sami.familia.domain.model;

import com.sami.familia.domain.event.ConsentimientoRevocado;
import com.sami.familia.domain.event.MiembroAgregado;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas LOPDP: el consentimiento de ubicacion es explicito, revocable y la
 * revocacion excluye al miembro de la notificacion masiva del SOS.
 */
class FamiliaLopdpTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");

    private Familia familiaConTresMiembros() {
        Familia familia = Familia.registrar(
                new FamiliaId("fam-lopdp"),
                new NombreFamilia("Familia LOPDP"),
                new Email("titular@sami.test")
        );
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-comparte"),
                "Ana",
                new Email("ana@sami.test"),
                ConsentimientoUbicacion.concedido()
        ));
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-tambien"),
                "Luis",
                new Email("luis@sami.test"),
                ConsentimientoUbicacion.concedido()
        ));
        familia.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-privado"),
                "Carla",
                new Email("carla@sami.test"),
                ConsentimientoUbicacion.revocado()
        ));
        familia.limpiarEventos();
        return familia;
    }

    @Test
    void revocarConsentimientoGeneraElEventoParaAuditoria() {
        Familia familia = familiaConTresMiembros();
        familia.revocarConsentimiento(new MiembroId("mie-comparte"));

        List<com.sami.familia.domain.event.EventoDominio> eventos = familia.eventosDominio();

        assertEquals(1, eventos.size());
        assertInstanceOf(ConsentimientoRevocado.class, eventos.get(0));
        assertFalse(familia.buscarMiembro(new MiembroId("mie-comparte"))
                .orElseThrow().getConsentimiento().otorgado());
    }

    @Test
    void revocarDosVecesNoDuplicaElEventoNiElCambio() {
        Familia familia = familiaConTresMiembros();

        familia.revocarConsentimiento(new MiembroId("mie-comparte"));
        familia.revocarConsentimiento(new MiembroId("mie-comparte"));

        assertEquals(1, familia.eventosDominio().size());
    }

    @Test
    void laNotificacionMasivaExcluyeAQuienesNoCompartenUbicacion() {
        Familia familia = familiaConTresMiembros();

        List<Miembro> destinatariosIniciales = familia.miembrosConConsentimiento();
        assertEquals(2, destinatariosIniciales.size());
        assertTrue(destinatariosIniciales.stream()
                .noneMatch(m -> m.getId().valor().equals("mie-privado")),
                "Quien nunca otorgo consentimiento no recibe la alerta");

        familia.revocarConsentimiento(new MiembroId("mie-comparte"));

        List<Miembro> destinatarios = familia.miembrosConConsentimiento();
        assertEquals(1, destinatarios.size());
        assertEquals("mie-tambien", destinatarios.get(0).getId().valor());
        assertTrue(destinatarios.stream()
                .noneMatch(m -> m.getId().valor().equals("mie-comparte")),
                "La revocacion excluye de inmediato al miembro");
    }

    @Test
    void revocarConsentimientoBloqueaNuevasUbicaciones() {
        Familia familia = familiaConTresMiembros();
        familia.revocarConsentimiento(new MiembroId("mie-comparte"));

        assertThrows(IllegalArgumentException.class,
                () -> familia.actualizarUbicacion(
                        new MiembroId("mie-comparte"),
                        new Coordenada(-0.2, -78.5),
                        AHORA));
    }

    @Test
    void elMiembroPuedeVolverAOtorarSuConsentimiento() {
        Familia familia = familiaConTresMiembros();
        familia.revocarConsentimiento(new MiembroId("mie-comparte"));

        familia.otorgarConsentimiento(new MiembroId("mie-comparte"));

        assertTrue(familia.buscarMiembro(new MiembroId("mie-comparte"))
                .orElseThrow().getConsentimiento().otorgado());
        assertEquals(2, familia.miembrosConConsentimiento().size());
    }

    @Test
    void agregarUnMiembroSiempreExigeUnConsentimientoExplicito() {
        Familia familia = familiaConTresMiembros();

        assertEquals(3, familia.miembros().size());
        familia.limpiarEventos();
        Familia otra = Familia.registrar(
                new FamiliaId("fam-2"),
                new NombreFamilia("Otra Familia"),
                new Email("otro@sami.test")
        );
        otra.limpiarEventos();
        otra.agregarMiembro(Miembro.nuevo(
                new MiembroId("mie-1"),
                "Sin ubicacion",
                new Email("sinubicacion@sami.test"),
                ConsentimientoUbicacion.revocado()
        ));

        assertInstanceOf(MiembroAgregado.class, otra.eventosDominio().get(0));
        assertFalse(otra.miembros().get(0).getConsentimiento().otorgado());
    }
}
