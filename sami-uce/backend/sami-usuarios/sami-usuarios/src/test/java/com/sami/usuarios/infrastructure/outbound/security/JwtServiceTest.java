package com.sami.usuarios.infrastructure.outbound.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del adaptador JWT (RN-18): firma, vigencia y rechazo de tokens
 * invalidos. No levantan el contexto de Spring.
 */
class JwtServiceTest {

    private static final String SECRETO =
            "test-only-secret-para-pruebas-unitarias-1234567890abcdef";
    private static final String OTRO_SECRETO =
            "otro-secreto-de-pruebas-que-no-coincide-1234567890abcdef";

    private JwtService jwt;

    @BeforeEach
    void preparar() {
        jwt = new JwtService();
        ReflectionTestUtils.setField(jwt, "secret", SECRETO);
        ReflectionTestUtils.setField(jwt, "expirationMs", 3_600_000L);
    }

    @Test
    void generaYValidaUnTokenVigente() {
        String token = jwt.generar("ana@sami.test", "USUARIO");

        assertTrue(jwt.esValido(token));
        assertEquals("ana@sami.test", jwt.extraerEmail(token));
    }

    @Test
    void rechazaUnTokenFirmadoConOtroSecreto() {
        JwtService otro = new JwtService();
        ReflectionTestUtils.setField(otro, "secret", OTRO_SECRETO);
        ReflectionTestUtils.setField(otro, "expirationMs", 3_600_000L);

        String token = otro.generar("ana@sami.test", "USUARIO");

        assertFalse(jwt.esValido(token));
    }

    @Test
    void rechazaUnTokenVencido() {
        ReflectionTestUtils.setField(jwt, "expirationMs", -1_000L);

        String token = jwt.generar("ana@sami.test", "USUARIO");

        assertFalse(jwt.esValido(token));
    }

    @Test
    void rechazaUnTokenMalformado() {
        assertFalse(jwt.esValido("no-es-un-jwt"));
    }
}
