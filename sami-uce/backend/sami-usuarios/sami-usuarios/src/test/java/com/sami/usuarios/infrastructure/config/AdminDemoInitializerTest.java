package com.sami.usuarios.infrastructure.config;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * La cuenta de demostracion debe crearse una sola vez aunque el inicializador
 * se ejecute en cada arranque de la aplicacion.
 */
class AdminDemoInitializerTest {

    @Test
    void ejecutarDosVecesNoDuplicaLaCuentaAdministrador() {
        RepositorioEnMemoria repositorio = new RepositorioEnMemoria();
        PasswordHasherPort hasher = new PasswordHasherPort() {
            @Override
            public String hashear(String passwordEnClaro) {
                return "hash:" + passwordEnClaro;
            }

            @Override
            public boolean coincide(String passwordEnClaro, String hashGuardado) {
                return hashGuardado.equals("hash:" + passwordEnClaro);
            }
        };

        AdminDemoInitializer inicializador = new AdminDemoInitializer(
                repositorio, hasher, "Administrador SAMI",
                "admin@sami.test", "Admin123!");

        inicializador.run(null);
        inicializador.run(null);

        assertEquals(1, repositorio.listarTodos().size());
        Usuario admin = repositorio.listarTodos().get(0);
        assertEquals("admin@sami.test", admin.getEmail().valor());
        assertEquals(Rol.ADMINISTRADOR, admin.getRol());
    }

    private static final class RepositorioEnMemoria implements UsuarioRepositoryPort {

        private final Map<String, Usuario> porEmail = new LinkedHashMap<>();
        private long secuencia = 0;

        @Override
        public Optional<Usuario> buscarPorEmail(Email email) {
            return Optional.ofNullable(porEmail.get(email.valor()));
        }

        @Override
        public Optional<Usuario> buscarPorId(Long id) {
            return porEmail.values().stream()
                    .filter(usuario -> Objects.equals(usuario.getId(), id))
                    .findFirst();
        }

        @Override
        public boolean existePorEmail(Email email) {
            return porEmail.containsKey(email.valor());
        }

        @Override
        public Usuario guardar(Usuario usuario) {
            Usuario guardado = usuario.getId() == null
                    ? usuario.conId(++secuencia)
                    : usuario;
            porEmail.put(guardado.getEmail().valor(), guardado);
            return guardado;
        }

        @Override
        public List<Usuario> listarTodos() {
            return List.copyOf(porEmail.values());
        }
    }
}
