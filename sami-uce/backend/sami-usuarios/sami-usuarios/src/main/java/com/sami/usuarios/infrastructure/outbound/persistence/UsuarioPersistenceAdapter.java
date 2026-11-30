package com.sami.usuarios.infrastructure.outbound.persistence;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.NombreUsuario;
import com.sami.usuarios.domain.model.PasswordHash;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida: implementa el puerto del dominio usando Spring Data JPA.
 * Traduce entre el agregado Usuario y la entidad de persistencia.
 */
@Repository
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository repositorio;

    public UsuarioPersistenceAdapter(UsuarioJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Usuario> buscarPorEmail(Email email) {
        return repositorio.findByEmail(email.valor()).map(this::aDominio);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return repositorio.findById(id).map(this::aDominio);
    }

    @Override
    public boolean existePorEmail(Email email) {
        return repositorio.existsByEmail(email.valor());
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        UsuarioJpaEntity entidad = usuario.getId() == null
                ? new UsuarioJpaEntity()
                : repositorio.findById(usuario.getId()).orElseGet(UsuarioJpaEntity::new);
        copiarAEntidad(usuario, entidad);
        return aDominio(repositorio.save(entidad));
    }

    @Override
    public List<Usuario> listarTodos() {
        return repositorio.findAll().stream().map(this::aDominio).toList();
    }

    private Usuario aDominio(UsuarioJpaEntity entidad) {
        Instant fechaRegistro = entidad.getFechaRegistro() == null
                ? Instant.now()
                : entidad.getFechaRegistro();
        return Usuario.rehidratar(
                entidad.getId(),
                new NombreUsuario(entidad.getNombre()),
                new Email(entidad.getEmail()),
                new PasswordHash(entidad.getPassword()),
                entidad.getRol(),
                fechaRegistro
        );
    }

    private void copiarAEntidad(Usuario usuario, UsuarioJpaEntity entidad) {
        entidad.setId(usuario.getId());
        entidad.setNombre(usuario.getNombre().valor());
        entidad.setEmail(usuario.getEmail().valor());
        entidad.setPassword(usuario.getPassword().valor());
        entidad.setRol(usuario.getRol());
        entidad.setFechaRegistro(usuario.getFechaRegistro());
    }
}
