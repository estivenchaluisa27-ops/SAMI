package com.sami.usuarios.domain.port;

import com.sami.usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir usuarios. La implementacion JPA vive en
 * infrastructure/outbound/persistence.
 */
public interface UsuarioRepositoryPort {

    Optional<Usuario> buscarPorEmail(String email);

    Optional<Usuario> buscarPorId(Long id);

    boolean existePorEmail(String email);

    Usuario guardar(Usuario usuario);

    List<Usuario> listarTodos();
}
