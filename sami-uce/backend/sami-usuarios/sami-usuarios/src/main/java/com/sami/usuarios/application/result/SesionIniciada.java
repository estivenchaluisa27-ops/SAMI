package com.sami.usuarios.application.result;

import com.sami.usuarios.domain.model.Usuario;

/** Resultado de un login exitoso: token emitido y usuario autenticado. */
public record SesionIniciada(String token, String tipo, Usuario usuario) {
}
