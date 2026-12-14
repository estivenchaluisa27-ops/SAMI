package com.sami.alertas.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de los objetos de valor y del enum de estado del contexto Alertas.
 */
class AlertaValueObjectsTest {

    @Test
    void losIdentificadoresNoPuedenQuedarVacios() {
        assertThrows(IllegalArgumentException.class, () -> new AlertaId("  "));
        assertThrows(IllegalArgumentException.class, () -> new ConfigAlertaId("  "));
        assertThrows(IllegalArgumentException.class, () -> new AlertaId(null));
        assertEquals("alerta-1", new AlertaId(" alerta-1 ").valor());
        assertEquals("config-1", new ConfigAlertaId(" config-1 ").valor());
    }

    @Test
    void elEstadoSeLeePorEtiquetaONombre() {
        assertEquals(EstadoAlerta.PROGRAMADA, EstadoAlerta.desdeEtiqueta("programada"));
        assertEquals(EstadoAlerta.ENVIADA, EstadoAlerta.desdeEtiqueta("ENVIADA"));
        assertEquals(EstadoAlerta.FALLIDA, EstadoAlerta.desdeEtiqueta("fallida"));
        assertThrows(IllegalArgumentException.class,
                () -> EstadoAlerta.desdeEtiqueta("cancelada"));
    }

    @Test
    void soloElEstadoEnviadoEsFinal() {
        assertEquals(true, EstadoAlerta.ENVIADA.esFinal());
        assertEquals(false, EstadoAlerta.PROGRAMADA.esFinal());
        assertEquals(false, EstadoAlerta.FALLIDA.esFinal());
    }
}
