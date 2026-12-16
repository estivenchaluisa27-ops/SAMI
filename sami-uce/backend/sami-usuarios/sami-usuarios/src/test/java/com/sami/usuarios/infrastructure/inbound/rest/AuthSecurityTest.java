package com.sami.usuarios.infrastructure.inbound.rest;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.NombreUsuario;
import com.sami.usuarios.domain.model.PasswordHash;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import com.sami.usuarios.infrastructure.outbound.persistence.UsuarioJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de seguridad de los endpoints (RN-17, RN-18 y RN-19).
 * Usan el contexto real de Spring Security y JWT, con H2 en memoria.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepositoryPort repositorio;

    @Autowired
    private UsuarioJpaRepository jpa;

    @Autowired
    private TokenPort tokens;

    private String tokenAdministrador;
    private String tokenUsuario;

    @BeforeEach
    void preparar() {
        jpa.deleteAll();

        repositorio.guardar(Usuario.registrar(
                new NombreUsuario("Administrador"),
                new Email("admin@sami.test"),
                new PasswordHash("hash:admin"),
                Rol.ADMINISTRADOR,
                Instant.now()));

        repositorio.guardar(Usuario.registrar(
                new NombreUsuario("Usuario"),
                new Email("usuario@sami.test"),
                new PasswordHash("hash:usuario"),
                Rol.USUARIO,
                Instant.now()));

        tokenAdministrador = tokens.generar("admin@sami.test", "ADMINISTRADOR");
        tokenUsuario = tokens.generar("usuario@sami.test", "USUARIO");
    }

    @Test
    void sinTokenNoSePuedeListarUsuarios() throws Exception {
        mvc.perform(get("/api/auth/usuarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unUsuarioAutenticadoNoPuedeListarUsuarios() throws Exception {
        mvc.perform(get("/api/auth/usuarios")
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAdministradorPuedeListarUsuarios() throws Exception {
        mvc.perform(get("/api/auth/usuarios")
                        .header("Authorization", "Bearer " + tokenAdministrador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].email").exists());
    }

    @Test
    void unTokenInvalidoNoAutentica() throws Exception {
        mvc.perform(get("/api/auth/perfil")
                        .header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unEmailDuplicadoDevuelve409() throws Exception {
        mvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Otro Usuario","email":"admin@sami.test","password":"Clave123!"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe un usuario con ese email"));
    }
}
