package com.sami.usuarios.infrastructure.outbound.security;

import com.sami.usuarios.domain.port.PasswordHasherPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Adaptador BCrypt del puerto PasswordHasherPort. */
@Component
public class BCryptPasswordHasher implements PasswordHasherPort {

    private final PasswordEncoder encoder;

    public BCryptPasswordHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hashear(String passwordEnClaro) {
        return encoder.encode(passwordEnClaro);
    }

    @Override
    public boolean coincide(String passwordEnClaro, String hashGuardado) {
        return encoder.matches(passwordEnClaro, hashGuardado);
    }
}
