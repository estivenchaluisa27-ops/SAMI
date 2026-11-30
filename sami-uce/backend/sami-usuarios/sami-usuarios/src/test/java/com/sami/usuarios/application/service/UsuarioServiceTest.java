package com.sami.usuarios.application.service;

import com.sami.usuarios.domain.event.AccesoConcedido;
import com.sami.usuarios.domain.event.EventoDominio;
import com.sami.usuarios.domain.event.UsuarioRegistrado;
import com.sami.usuarios.domain.exception.CredencialesInvalidasException;
import com.sami.usuarios.domain.exception.UsuarioNoEncontradoException;
import com.sami.usuarios.domain.exception.UsuarioYaExisteException;
import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.PublicadorEventosPort;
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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
    private PublicadorFalso publicador;
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioEnMemoria();
        publicador = new PublicadorFalso();
        servicio = new UsuarioService(repositorio, new HasherFalso(), new TokenFalso(), publicador);
    }

    @Test
    void registraNormalizandoEmailYAsignandoRolUsuario() {
        Usuario creado = servicio.registrar("  Ana Perez  ", "  ANA@SAMI.TEST ", "secreta123");

        assertEquals("Ana Perez", creado.getNombre().valor());
        assertEquals("ana@sami.test", creado.getEmail().valor());
        assertEquals(Rol.USUARIO, creado.getRol());
        assertEquals("hash:secreta123", creado.getPassword().valor());
        assertNotEquals("secreta123", creado.getPassword().valor());
        assertNotNull(creado.getFechaRegistro());
    }

    @Test
    void registrarPublicaElEventoUsuarioRegistrado() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");

        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(UsuarioRegistrado.class, publicador.eventos.get(0));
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
        publicador.eventos.clear();

        var sesion = servicio.login("ANA@SAMI.TEST", "secreta123");

        assertEquals("token:ana@sami.test:USUARIO", sesion.token());
        assertEquals("Bearer", sesion.tipo());
        assertEquals("ana@sami.test", sesion.usuario().getEmail().valor());
        assertEquals(1, publicador.eventos.size());
        assertInstanceOf(AccesoConcedido.class, publicador.eventos.get(0));
    }

    @Test
    void loginConPasswordIncorrectaLanzaCredencialesInvalidas() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");
        publicador.eventos.clear();

        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login("ana@sami.test", "incorrecta"));
        assertTrue(publicador.eventos.isEmpty());
    }

    @Test
    void loginConEmailInvalidoNoRevelaDetalles() {
        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login("sin-arroba", "secreta123"));
    }

    @Test
    void buscarPorEmailInexistenteLanzaUsuarioNoEncontrado() {
        assertThrows(UsuarioNoEncontradoException.class,
                () -> servicio.buscarPorEmail("nadie@sami.test"));
    }

    @Test
    void buscarPorEmailNormalizaMayusculas() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");

        assertEquals("ana@sami.test",
                servicio.buscarPorEmail("ANA@SAMI.TEST").getEmail().valor());
    }

    @Test
    void listarTodosDevuelveLosUsuariosRegistrados() {
        servicio.registrar("Ana", "ana@sami.test", "secreta123");
        servicio.registrar("Luis", "luis@sami.test", "secreta456");

        assertEquals(2, servicio.listarTodos().size());
        assertTrue(servicio.listarTodos().stream()
                .anyMatch(u -> u.getEmail().valor().equals("luis@sami.test")));
    }

    // --- Adaptadores en memoria, solo para la prueba ---

    private static class RepositorioEnMemoria implements UsuarioRepositoryPort {
        private final Map<String, Usuario> datos = new HashMap<>();
        private long secuencia = 0;

        @Override
        public Optional<Usuario> buscarPorEmail(Email email) {
            return Optional.ofNullable(datos.get(email.valor()));
        }

        @Override
        public Optional<Usuario> buscarPorId(Long id) {
            return datos.values().stream().filter(u -> Objects.equals(u.getId(), id)).findFirst();
        }

        @Override
        public boolean existePorEmail(Email email) {
            return datos.containsKey(email.valor());
        }

        @Override
        public Usuario guardar(Usuario usuario) {
            Usuario guardado = usuario.getId() == null
                    ? usuario.conId(++secuencia)
                    : usuario;
            datos.put(guardado.getEmail().valor(), guardado);
            return guardado;
        }

        @Override
        public List<Usuario> listarTodos() {
            return new ArrayList<>(datos.values());
        }
    }

    private static class PublicadorFalso implements PublicadorEventosPort {
        private final List<EventoDominio> eventos = new ArrayList<>();

        @Override
        public void publicar(List<EventoDominio> nuevos) {
            eventos.addAll(nuevos);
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
