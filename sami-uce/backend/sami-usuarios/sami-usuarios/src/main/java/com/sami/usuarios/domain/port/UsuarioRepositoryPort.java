package com.sami.usuarios.domain.port;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de salida para persistir el agregado Usuario. La implementacion JPA
 * vive en infrastructure/outbound/persistence.
 */
public interface UsuarioRepositoryPort {

    Optional<Usuario> buscarPorEmail(Email email);

    Optional<Usuario> buscarPorId(Long id);

    boolean existePorEmail(Email email);

    Usuario guardar(Usuario usuario);

    List<Usuario> listarTodos();
}
