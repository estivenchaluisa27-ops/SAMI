package com.sami.usuarios.infrastructure.outbound.persistence;

import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adaptador de salida: implementa el puerto del dominio usando Spring Data JPA.
 * Traduce entre el modelo de dominio y la entidad de persistencia.
 */
@Repository
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository repositorio;

    public UsuarioPersistenceAdapter(UsuarioJpaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return repositorio.findByEmail(email).map(this::aDominio);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return repositorio.findById(id).map(this::aDominio);
    }

    @Override
    public boolean existePorEmail(String email) {
        return repositorio.existsByEmail(email);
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
        Usuario usuario = new Usuario();
        usuario.setId(entidad.getId());
        usuario.setNombre(entidad.getNombre());
        usuario.setEmail(entidad.getEmail());
        usuario.setPassword(entidad.getPassword());
        usuario.setRol(entidad.getRol());
        usuario.setFechaRegistro(entidad.getFechaRegistro());
        return usuario;
    }

    private void copiarAEntidad(Usuario usuario, UsuarioJpaEntity entidad) {
        entidad.setId(usuario.getId());
        entidad.setNombre(usuario.getNombre());
        entidad.setEmail(usuario.getEmail());
        entidad.setPassword(usuario.getPassword());
        entidad.setRol(usuario.getRol());
        entidad.setFechaRegistro(usuario.getFechaRegistro());
    }
}
