package com.sami.usuarios.application.service;

import com.sami.usuarios.application.result.SesionIniciada;
import com.sami.usuarios.domain.exception.CredencialesInvalidasException;
import com.sami.usuarios.domain.exception.UsuarioNoEncontradoException;
import com.sami.usuarios.domain.exception.UsuarioYaExisteException;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;

import java.time.Instant;
import java.util.List;

/**
 * Casos de uso del contexto Identidad y Accesos.
 * No depende de Spring, JPA ni Spring Security: solo del dominio y sus puertos.
 */
public class UsuarioService {

    private final UsuarioRepositoryPort repositorio;
    private final PasswordHasherPort hasher;
    private final TokenPort tokens;

    public UsuarioService(UsuarioRepositoryPort repositorio,
                          PasswordHasherPort hasher,
                          TokenPort tokens) {
        this.repositorio = repositorio;
        this.hasher = hasher;
        this.tokens = tokens;
    }

    public Usuario registrar(String nombre, String email, String password) {
        String emailNormalizado = normalizar(email);
        if (repositorio.existePorEmail(emailNormalizado)) {
            throw new UsuarioYaExisteException("Ya existe un usuario con ese email");
        }

        Usuario usuario = new Usuario(
                nombre.trim(),
                emailNormalizado,
                hasher.hashear(password),
                Rol.USUARIO
        );
        // El registro publico siempre crea USUARIO; los roles privilegiados
        // requieren asignacion administrativa (propuesta, no implementada aun).
        usuario.setFechaRegistro(Instant.now());
        return repositorio.guardar(usuario);
    }

    public SesionIniciada login(String email, String password) {
        Usuario usuario = repositorio.buscarPorEmail(normalizar(email))
                .orElseThrow(() -> new CredencialesInvalidasException("Credenciales invalidas"));

        if (!hasher.coincide(password, usuario.getPassword())) {
            throw new CredencialesInvalidasException("Credenciales invalidas");
        }

        String token = tokens.generar(usuario.getEmail(), usuario.getRol().name());
        return new SesionIniciada(token, "Bearer", usuario);
    }

    public Usuario buscarPorEmail(String email) {
        return repositorio.buscarPorEmail(normalizar(email))
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
    }

    public List<Usuario> listarTodos() {
        return repositorio.listarTodos();
    }

    private String normalizar(String email) {
        return email == null ? null : email.toLowerCase().trim();
    }
}
