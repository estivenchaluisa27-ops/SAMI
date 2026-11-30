package com.sami.usuarios.domain.model;

import com.sami.usuarios.domain.event.AccesoConcedido;
import com.sami.usuarios.domain.event.EventoDominio;
import com.sami.usuarios.domain.event.UsuarioRegistrado;
import com.sami.usuarios.domain.port.PasswordHasherPort;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Agregado raiz del contexto Identidad y Accesos.
 *
 * <p>Protege sus invariantes: nombre, email y hash son validos; el rol y la
 * fecha de registro son obligatorios; la contrasena en claro nunca se guarda.
 * El agregado registra sus eventos de dominio y la capa de aplicacion los
 * publica despues de persistir.</p>
 *
 * <p>No depende de Spring, JPA ni Spring Security.</p>
 */
public final class Usuario {

    private final Long id;
    private final NombreUsuario nombre;
    private final Email email;
    private final PasswordHash password;
    private final Rol rol;
    private final Instant fechaRegistro;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private Usuario(Long id,
                    NombreUsuario nombre,
                    Email email,
                    PasswordHash password,
                    Rol rol,
                    Instant fechaRegistro) {
        this.id = id;
        this.nombre = Objects.requireNonNull(nombre, "El nombre es obligatorio");
        this.email = Objects.requireNonNull(email, "El email es obligatorio");
        this.password = Objects.requireNonNull(password, "El hash es obligatorio");
        this.rol = Objects.requireNonNull(rol, "El rol es obligatorio");
        if (fechaRegistro == null) {
            throw new IllegalArgumentException("La fecha de registro es obligatoria");
        }
        this.fechaRegistro = fechaRegistro;
    }

    /**
     * Fabrica de una cuenta nueva. El registro publico siempre crea USUARIO;
     * los roles privilegiados requieren asignacion administrativa.
     * Registra el evento UsuarioRegistrado.
     */
    public static Usuario registrar(NombreUsuario nombre,
                                    Email email,
                                    PasswordHash password,
                                    Rol rol,
                                    Instant fechaRegistro) {
        Usuario usuario = new Usuario(null, nombre, email, password, rol, fechaRegistro);
        usuario.eventos.add(new UsuarioRegistrado(email, rol, Instant.now()));
        return usuario;
    }

    /**
     * Reconstruye un usuario ya persistido. No genera eventos: la rehidratacion
     * no es un cambio de negocio.
     */
    public static Usuario rehidratar(Long id,
                                     NombreUsuario nombre,
                                     Email email,
                                     PasswordHash password,
                                     Rol rol,
                                     Instant fechaRegistro) {
        return new Usuario(id, nombre, email, password, rol, fechaRegistro);
    }

    /** Devuelve una copia con el id asignado por la persistencia. */
    public Usuario conId(Long nuevoId) {
        return new Usuario(nuevoId, nombre, email, password, rol, fechaRegistro);
    }

    /**
     * Verifica las credenciales contra el hash guardado. Si coinciden, registra
     * el evento AccesoConcedido. El algoritmo concreto lo aporta el puerto.
     */
    public boolean credencialesCoinciden(String passwordEnClaro, PasswordHasherPort hasher) {
        if (passwordEnClaro == null || passwordEnClaro.isBlank()) {
            return false;
        }
        boolean coincide = hasher.coincide(passwordEnClaro, password.valor());
        if (coincide) {
            eventos.add(new AccesoConcedido(email, Instant.now()));
        }
        return coincide;
    }

    public boolean esAdministrador() {
        return rol == Rol.ADMINISTRADOR;
    }

    /** Copia inmutable de los eventos pendientes de publicar. */
    public List<EventoDominio> eventosDominio() {
        return List.copyOf(eventos);
    }

    /** La aplicacion limpia los eventos una vez publicados. */
    public void limpiarEventos() {
        eventos.clear();
    }

    public Long getId() {
        return id;
    }

    public NombreUsuario getNombre() {
        return nombre;
    }

    public Email getEmail() {
        return email;
    }

    public PasswordHash getPassword() {
        return password;
    }

    public Rol getRol() {
        return rol;
    }

    public Instant getFechaRegistro() {
        return fechaRegistro;
    }
}
