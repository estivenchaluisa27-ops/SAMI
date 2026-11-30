package com.sami.usuarios.infrastructure.outbound.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba el adaptador BCrypt del puerto PasswordHasherPort (RN-15):
 * la contrasena se guarda solo como hash BCrypt, nunca en texto plano.
 * No levanta Spring: usa el encoder de Spring Security directamente.
 */
class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher(new BCryptPasswordEncoder());

    @Test
    void hasheaConBcryptYNuncaDevuelveElTextoPlano() {
        String hash = hasher.hashear("secreta123");

        assertNotEquals("secreta123", hash);
        assertTrue(hash.startsWith("$2"), "Un hash BCrypt empieza por $2: " + hash);
        assertFalse(hash.contains("secreta123"));
    }

    @Test
    void dosHashesDeLaMismaClaveDifierenPorSalPeroCoinciden() {
        String hash1 = hasher.hashear("secreta123");
        String hash2 = hasher.hashear("secreta123");

        assertNotEquals(hash1, hash2, "BCrypt aplica una sal aleatoria");
        assertTrue(hasher.coincide("secreta123", hash1));
        assertTrue(hasher.coincide("secreta123", hash2));
    }

    @Test
    void unaClaveIncorrectaNoCoincide() {
        String hash = hasher.hashear("secreta123");

        assertFalse(hasher.coincide("incorrecta", hash));
    }
}
