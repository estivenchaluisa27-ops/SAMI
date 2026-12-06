package com.sami.familia.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de los objetos de valor y enums del contexto Familia y SOS.
 * Cada invariante se protege en el propio objeto, no en el controlador.
 */
class FamiliaValueObjectsTest {

    private static final Instant AHORA = Instant.parse("2026-11-30T12:00:00Z");

    @Test
    void elEmailSeNormalizaYRechazaFormatosInvalidos() {
        assertEquals("ana@sami.test", new Email("  ANA@SAMI.TEST ").valor());
        assertThrows(IllegalArgumentException.class, () -> new Email("sin-arroba"));
        assertThrows(IllegalArgumentException.class, () -> new Email(" "));
        assertThrows(IllegalArgumentException.class, () -> new Email("ana@sami"));
        String largo = "a".repeat(195) + "@x.com";
        assertThrows(IllegalArgumentException.class, () -> new Email(largo));
    }

    @Test
    void laCoordenadaRechazaLatitudesYLongitudesInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(91.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(-91.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(0.0, 181.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(0.0, -181.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(Double.NaN, 0.0));
        assertEquals(-0.2, new Coordenada(-0.2, -78.5).latitud());
    }

    @Test
    void elNombreDeFamiliaSeRecortaYRespetaLaLongitud() {
        assertEquals("Los Perez", new NombreFamilia("  Los Perez  ").valor());
        assertThrows(IllegalArgumentException.class, () -> new NombreFamilia("A"));
        assertThrows(IllegalArgumentException.class, () -> new NombreFamilia("   "));
        assertThrows(IllegalArgumentException.class, () -> new NombreFamilia("x".repeat(101)));
    }

    @Test
    void losIdentificadoresNoPuedenQuedarVacios() {
        assertThrows(IllegalArgumentException.class, () -> new FamiliaId("  "));
        assertThrows(IllegalArgumentException.class, () -> new MiembroId("  "));
        assertThrows(IllegalArgumentException.class, () -> new SosId("  "));
        assertEquals("fam-1", new FamiliaId(" fam-1 ").valor());
        assertEquals("mie-1", new MiembroId(" mie-1 ").valor());
        assertEquals("sos-1", new SosId(" sos-1 ").valor());
    }

    @Test
    void elConsentimientoNaceConcedidoORevocadoYSePuedeConsultar() {
        assertTrue(ConsentimientoUbicacion.concedido().permiteCompartir());
        assertFalse(ConsentimientoUbicacion.revocado().permiteCompartir());
        assertTrue(new ConsentimientoUbicacion(true).otorgado());
    }

    @Test
    void laFrescuraSeDerivaDelInstantEnTresFranjas() {
        assertEquals(FrescuraUbicacion.RECIENTE,
                FrescuraUbicacion.de(AHORA.minus(2, ChronoUnit.MINUTES), AHORA));
        assertEquals(FrescuraUbicacion.RECIENTE,
                FrescuraUbicacion.de(AHORA.minus(30, ChronoUnit.SECONDS), AHORA));
        assertEquals(FrescuraUbicacion.DEL_DIA,
                FrescuraUbicacion.de(AHORA.minus(3, ChronoUnit.MINUTES), AHORA));
        assertEquals(FrescuraUbicacion.DEL_DIA,
                FrescuraUbicacion.de(AHORA.minus(10, ChronoUnit.MINUTES), AHORA));
        assertEquals(FrescuraUbicacion.ANTIGUA,
                FrescuraUbicacion.de(AHORA.minus(11, ChronoUnit.MINUTES), AHORA));
        assertEquals(FrescuraUbicacion.ANTIGUA,
                FrescuraUbicacion.de(null, AHORA));
        assertEquals("verde", FrescuraUbicacion.RECIENTE.color());
        assertEquals("ambar", FrescuraUbicacion.DEL_DIA.color());
    }

    @Test
    void elEstadoSosSoloPermiteCancelarAntesDeSerTomado() {
        assertTrue(EstadoSos.PENDIENTE_CONFIRMACION.permiteCancelacion());
        assertTrue(EstadoSos.PENDIENTE.permiteCancelacion());
        assertFalse(EstadoSos.EN_PROCESO.permiteCancelacion());
        assertFalse(EstadoSos.ATENDIDO.permiteCancelacion());
        assertFalse(EstadoSos.CANCELADO.permiteCancelacion());
        assertTrue(EstadoSos.ATENDIDO.esFinal());
        assertTrue(EstadoSos.CANCELADO.esFinal());
        assertFalse(EstadoSos.PENDIENTE.esFinal());
        assertEquals(EstadoSos.PENDIENTE, EstadoSos.desdeEtiqueta("pendiente"));
    }

    @Test
    void laPrioridadSeLeePorEtiquetaONombre() {
        assertEquals(PrioridadSos.ALTA, PrioridadSos.desdeEtiqueta("alta"));
        assertEquals(PrioridadSos.MEDIA, PrioridadSos.desdeEtiqueta("MEDIA"));
        assertEquals(3, PrioridadSos.ALTA.peso());
        assertThrows(IllegalArgumentException.class, () -> PrioridadSos.desdeEtiqueta("urgente"));
        assertThrows(IllegalArgumentException.class, () -> PrioridadSos.desdeEtiqueta(" "));
    }
}
