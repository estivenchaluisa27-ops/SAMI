package com.sami.usuarios.application.service;

import com.sami.usuarios.application.result.SesionIniciada;
import com.sami.usuarios.domain.event.EventoDominio;
import com.sami.usuarios.domain.exception.CredencialesInvalidasException;
import com.sami.usuarios.domain.exception.UsuarioNoEncontradoException;
import com.sami.usuarios.domain.exception.UsuarioYaExisteException;
import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.NombreUsuario;
import com.sami.usuarios.domain.model.PasswordHash;
import com.sami.usuarios.domain.model.Rol;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.PasswordHasherPort;
import com.sami.usuarios.domain.port.PublicadorEventosPort;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;

import java.time.Instant;
import java.util.List;

/**
 * Casos de uso del contexto Identidad y Accesos.
 *
 * <p>Orquesta el agregado Usuario y sus puertos; las reglas de negocio viven en
 * el dominio. No depende de Spring, JPA ni Spring Security.</p>
 */
public class UsuarioService {

    private final UsuarioRepositoryPort repositorio;
    private final PasswordHasherPort hasher;
    private final TokenPort tokens;
    private final PublicadorEventosPort publicador;

    public UsuarioService(UsuarioRepositoryPort repositorio,
                          PasswordHasherPort hasher,
                          TokenPort tokens,
                          PublicadorEventosPort publicador) {
        this.repositorio = repositorio;
        this.hasher = hasher;
        this.tokens = tokens;
        this.publicador = publicador;
    }

    /**
     * Registra una cuenta nueva. Valida los datos con los objetos de valor,
     * delega el hash al puerto y publica UsuarioRegistrado tras persistir.
     */
    public Usuario registrar(String nombre, String email, String password) {
        Email correo = new Email(email);
        if (repositorio.existePorEmail(correo)) {
            throw new UsuarioYaExisteException("Ya existe un usuario con ese email");
        }

        Usuario usuario = Usuario.registrar(
                new NombreUsuario(nombre),
                correo,
                new PasswordHash(hasher.hashear(password)),
                Rol.USUARIO,
                Instant.now()
        );

        Usuario guardado = repositorio.guardar(usuario);
        publicarEventos(usuario);
        return guardado;
    }

    /**
     * Verifica las credenciales y emite un token. El agregado decide si las
     * credenciales coinciden; la aplicacion solo traduce a token y evento.
     */
    public SesionIniciada login(String email, String password) {
        Email correo = emailDeLogin(email);
        Usuario usuario = repositorio.buscarPorEmail(correo)
                .orElseThrow(() -> new CredencialesInvalidasException("Credenciales invalidas"));

        if (!usuario.credencialesCoinciden(password, hasher)) {
            throw new CredencialesInvalidasException("Credenciales invalidas");
        }

        String token = tokens.generar(usuario.getEmail().valor(), usuario.getRol().name());
        publicarEventos(usuario);
        return new SesionIniciada(token, "Bearer", usuario);
    }

    public Usuario buscarPorEmail(String email) {
        Email correo;
        try {
            correo = new Email(email);
        } catch (IllegalArgumentException e) {
            throw new UsuarioNoEncontradoException("Usuario no encontrado");
        }
        return repositorio.buscarPorEmail(correo)
                .orElseThrow(() -> new UsuarioNoEncontradoException("Usuario no encontrado"));
    }

    public List<Usuario> listarTodos() {
        return repositorio.listarTodos();
    }

    private Email emailDeLogin(String email) {
        try {
            return new Email(email);
        } catch (IllegalArgumentException e) {
            throw new CredencialesInvalidasException("Credenciales invalidas");
        }
    }

    private void publicarEventos(Usuario usuario) {
        List<EventoDominio> eventos = usuario.eventosDominio();
        if (!eventos.isEmpty()) {
            publicador.publicar(eventos);
            usuario.limpiarEventos();
        }
    }
}
