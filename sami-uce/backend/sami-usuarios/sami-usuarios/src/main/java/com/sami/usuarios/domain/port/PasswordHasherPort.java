package com.sami.usuarios.domain.port;

/**
 * Puerto para hashear y verificar contrasenas. El dominio y la aplicacion no
 * conocen BCrypt ni Spring Security: solo este contrato.
 */
public interface PasswordHasherPort {

    String hashear(String passwordEnClaro);

    boolean coincide(String passwordEnClaro, String hashGuardado);
}
