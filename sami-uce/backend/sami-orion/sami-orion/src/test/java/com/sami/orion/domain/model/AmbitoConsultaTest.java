package com.sami.orion.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AmbitoConsultaTest {

    @Test
    void porDefectoEsEcuador() {
        assertEquals(AmbitoConsulta.ECUADOR, AmbitoConsulta.POR_DEFECTO);
        assertEquals(AmbitoConsulta.ECUADOR, AmbitoConsulta.desde(null));
        assertEquals(AmbitoConsulta.ECUADOR, AmbitoConsulta.desde("  "));
    }

    @Test
    void leeValoresConMayusculasYEspacios() {
        assertEquals(AmbitoConsulta.MUNDO, AmbitoConsulta.desde(" MUNDO "));
        assertEquals(AmbitoConsulta.ECUADOR, AmbitoConsulta.desde("ecuador"));
    }

    @Test
    void rechazaValoresDesconocidos() {
        assertThrows(IllegalArgumentException.class, () -> AmbitoConsulta.desde("galapagos"));
    }
}
