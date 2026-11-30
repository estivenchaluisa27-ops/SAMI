package com.sami.usuarios.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de los objetos de valor del contexto Identidad y Accesos.
 * Cada invariante se protege en el propio objeto, no en el controlador.
 */
class UsuarioValueObjectsTest {

    @Test
    void elEmailSeNormalizaYRechazaFormatosInvalidos() {
        assertEquals("ana@sami.test", new Email("  ANA@SAMI.TEST  ").valor());
        assertThrows(IllegalArgumentException.class, () -> new Email("sin-arroba"));
        assertThrows(IllegalArgumentException.class, () -> new Email("ana@sin-punto"));
        assertThrows(IllegalArgumentException.class, () -> new Email("  "));
        assertThrows(IllegalArgumentException.class, () -> new Email(null));
    }

    @Test
    void elEmailRechazaMasDeDoscientosCaracteres() {
        String largo = "a".repeat(195) + "@sami.test";
        assertThrows(IllegalArgumentException.class, () -> new Email(largo));
    }

    @Test
    void elNombreRecortaEspaciosYValidaLaLongitud() {
        assertEquals("Ana Perez", new NombreUsuario("  Ana Perez  ").valor());
        assertThrows(IllegalArgumentException.class, () -> new NombreUsuario("A"));
        assertThrows(IllegalArgumentException.class, () -> new NombreUsuario("   "));
        assertThrows(IllegalArgumentException.class, () -> new NombreUsuario(null));
        assertThrows(IllegalArgumentException.class,
                () -> new NombreUsuario("a".repeat(NombreUsuario.LONGITUD_MAXIMA + 1)));
    }

    @Test
    void elHashNoPuedeQuedarVacioNiExponerseEnTexto() {
        PasswordHash hash = new PasswordHash("hash:secreta123");
        assertEquals("hash:secreta123", hash.valor());
        assertEquals("PasswordHash[oculto]", hash.toString());
        assertThrows(IllegalArgumentException.class, () -> new PasswordHash("  "));
        assertThrows(IllegalArgumentException.class, () -> new PasswordHash(null));
        assertThrows(IllegalArgumentException.class,
                () -> new PasswordHash("x".repeat(101)));
    }

    @Test
    void losRolesDelContextoSonLosTresDelNegocio() {
        assertEquals(3, Rol.values().length);
        assertEquals(Rol.USUARIO, Rol.valueOf("USUARIO"));
        assertEquals(Rol.RESCATISTA, Rol.valueOf("RESCATISTA"));
        assertEquals(Rol.ADMINISTRADOR, Rol.valueOf("ADMINISTRADOR"));
    }
}
