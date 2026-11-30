package com.sami.usuarios.domain.model;

import com.sami.usuarios.domain.event.AccesoConcedido;
import com.sami.usuarios.domain.event.UsuarioRegistrado;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado Usuario: no levantan Spring, ni JPA, ni base de datos.
 */
class UsuarioTest {

    private static final Instant FECHA = Instant.parse("2026-11-30T12:00:00Z");
    private static final PasswordHasherPort HASHER = new PasswordHasherPort() {
        @Override
        public String hashear(String passwordEnClaro) {
            return "hash:" + passwordEnClaro;
        }

        @Override
        public boolean coincide(String passwordEnClaro, String hashGuardado) {
            return hashGuardado.equals("hash:" + passwordEnClaro);
        }
    };

    private Usuario usuario(Rol rol) {
        return Usuario.registrar(
                new NombreUsuario("Ana Perez"),
                new Email("ANA@SAMI.TEST"),
                new PasswordHash("hash:secreta123"),
                rol,
                FECHA
        );
    }

    @Test
    void registrarNormalizaYGeneraElEventoUsuarioRegistrado() {
        Usuario usuario = usuario(Rol.USUARIO);

        assertEquals("Ana Perez", usuario.getNombre().valor());
        assertEquals("ana@sami.test", usuario.getEmail().valor());
        assertEquals(Rol.USUARIO, usuario.getRol());
        assertEquals(FECHA, usuario.getFechaRegistro());
        assertEquals(1, usuario.eventosDominio().size());
        assertInstanceOf(UsuarioRegistrado.class, usuario.eventosDominio().get(0));
    }

    @Test
    void rehidratarNoGeneraEventos() {
        Usuario usuario = Usuario.rehidratar(
                7L,
                new NombreUsuario("Ana Perez"),
                new Email("ana@sami.test"),
                new PasswordHash("hash:secreta123"),
                Rol.USUARIO,
                FECHA
        );

        assertEquals(7L, usuario.getId());
        assertTrue(usuario.eventosDominio().isEmpty());
    }

    @Test
    void conIdConservaLosDatosYElRol() {
        Usuario original = usuario(Rol.RESCATISTA);
        Usuario guardado = original.conId(15L);

        assertEquals(15L, guardado.getId());
        assertEquals(original.getEmail(), guardado.getEmail());
        assertEquals(Rol.RESCATISTA, guardado.getRol());
        assertTrue(guardado.eventosDominio().isEmpty());
    }

    @Test
    void credencialesCorrectasGeneranElEventoAccesoConcedido() {
        Usuario usuario = usuario(Rol.USUARIO);

        assertTrue(usuario.credencialesCoinciden("secreta123", HASHER));
        assertEquals(2, usuario.eventosDominio().size());
        assertInstanceOf(AccesoConcedido.class, usuario.eventosDominio().get(1));
    }

    @Test
    void credencialesIncorrectasNoGeneranEvento() {
        Usuario usuario = usuario(Rol.USUARIO);

        assertFalse(usuario.credencialesCoinciden("incorrecta", HASHER));
        assertEquals(1, usuario.eventosDominio().size());
    }

    @Test
    void soloElAdministradorTieneElRolPrivilegiado() {
        assertTrue(usuario(Rol.ADMINISTRADOR).esAdministrador());
        assertFalse(usuario(Rol.USUARIO).esAdministrador());
        assertFalse(usuario(Rol.RESCATISTA).esAdministrador());
    }

    @Test
    void noSePuedeRegistrarSinFecha() {
        assertThrows(IllegalArgumentException.class, () -> Usuario.registrar(
                new NombreUsuario("Ana Perez"),
                new Email("ana@sami.test"),
                new PasswordHash("hash:secreta123"),
                Rol.USUARIO,
                null
        ));
    }
}
