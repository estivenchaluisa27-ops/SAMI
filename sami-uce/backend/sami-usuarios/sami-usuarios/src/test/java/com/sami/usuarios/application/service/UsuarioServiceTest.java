package com.sami.usuarios.application.service;

import com.sami.usuarios.domain.exception.CredencialesInvalidasException;
import com.sami.usuarios.domain.exception.UsuarioNoEncontradoException;
import com.sami.usuarios.domain.exception.UsuarioYaExisteException;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la capa de aplicacion con adaptadores en memoria.
 * No levantan Spring ni usan una base de datos.
 */
class UsuarioServiceTest {

    private RepositorioEnMemoria repositorio;
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioEnMemoria();
        servicio = new UsuarioService(repositorio, new HasherFalso(), new TokenFalso());
    }

    @Test
    void registraNormalizandoEmailYAsignandoRolUsuario() {
        Usuario creado = servicio.registrar("  Ana Perez  ", "  ANA@SAMI.TEST ", "secreta123");

        assertEquals("Ana Perez", creado.getNombre());
        assertEquals("ana@sami.test", creado.getEmail());
        assertEquals(Rol.USUARIO, creado.getRol());
        assertEquals("hash:secreta123", creado.getPassword());
        assertNotEquals("secreta123", creado.getPassword());
        assertNotNull(creado.getFechaRegistro());
    }

    @Test
    void rechazaUnEmailDuplicado() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");

        assertThrows(UsuarioYaExisteException.class,
                () -> servicio.registrar("Otra Ana", "ANA@SAMI.TEST", "otra123"));
    }

    @Test
    void loginValidoDevuelveTokenYUsuario() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");

        var sesion = servicio.login("ANA@SAMI.TEST", "secreta123");

        assertEquals("token:ana@sami.test:USUARIO", sesion.token());
        assertEquals("Bearer", sesion.tipo());
        assertEquals("ana@sami.test", sesion.usuario().getEmail());
    }

    @Test
    void loginConPasswordIncorrectaLanzaCredencialesInvalidas() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");

        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login("ana@sami.test", "incorrecta"));
    }

    @Test
    void buscarPorEmailInexistenteLanzaUsuarioNoEncontrado() {
        assertThrows(UsuarioNoEncontradoException.class,
                () -> servicio.buscarPorEmail("nadie@sami.test"));
    }

    @Test
    void listarTodosDevuelveLosUsuariosRegistrados() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");
        servicio.registrar("Luis", "luis@sami.test", "secreta456");

        assertEquals(2, servicio.listarTodos().size());
        assertTrue(servicio.listarTodos().stream().anyMatch(u -> u.getEmail().equals("luis@sami.test")));
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class RepositorioEnMemoria implements UsuarioRepositoryPort {
        private final Map<String, Usuario> datos = new HashMap<>();
        private long secuencia = 0;

        @Override
        public Optional<Usuario> buscarPorEmail(String email) {
            return Optional.ofNullable(datos.get(email));
        }

        @Override
        public Optional<Usuario> buscarPorId(Long id) {
            return datos.values().stream().filter(u -> Objects.equals(u.getId(), id)).findFirst();
        }

        @Override
        public boolean existePorEmail(String email) {
            return datos.containsKey(email);
        }

        @Override
        public Usuario guardar(Usuario usuario) {
            if (usuario.getId() == null) {
                usuario.setId(++secuencia);
            }
            datos.put(usuario.getEmail(), usuario);
            return usuario;
        }

        @Override
        public List<Usuario> listarTodos() {
            return new ArrayList<>(datos.values());
        }
    }

    private static class HasherFalso implements PasswordHasherPort {
        @Override
        public String hashear(String passwordEnClaro) {
            return "hash:" + passwordEnClaro;
        }

        @Override
        public boolean coincide(String passwordEnClaro, String hashGuardado) {
            return hashGuardado.equals("hash:" + passwordEnClaro);
        }
    }

    private static class TokenFalso implements TokenPort {
        @Override
        public String generar(String email, String rol) {
            return "token:" + email + ":" + rol;
        }

        @Override
        public boolean esValido(String token) {
            return token != null && token.startsWith("token:");
        }

        @Override
        public String extraerEmail(String token) {
            return token.split(":")[1];
        }
    }
}
