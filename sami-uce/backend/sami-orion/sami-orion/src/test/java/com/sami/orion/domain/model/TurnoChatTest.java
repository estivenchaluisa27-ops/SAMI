package com.sami.orion.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TurnoChatTest {

    @Test
    void recortaEspaciosYValidaRol() {
        TurnoChat turno = new TurnoChat(RolMensaje.USUARIO, "  Hola  ");

        assertEquals("Hola", turno.contenido());
        assertEquals(RolMensaje.USUARIO, turno.rol());
        assertEquals(RolMensaje.ASISTENTE, RolMensaje.desde("assistant"));
    }

    @Test
    void rechazaContenidoVacioYMasDe500Caracteres() {
        assertThrows(IllegalArgumentException.class,
                () -> new TurnoChat(RolMensaje.USUARIO, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> TurnoChat.usuario("x".repeat(501)));
    }

    @Test
    void aceptaExactamente500Caracteres() {
        TurnoChat turno = TurnoChat.usuario("x".repeat(500));
        assertEquals(500, turno.contenido().length());
    }
}
