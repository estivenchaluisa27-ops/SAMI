package com.sami.orion.infrastructure.inbound.rest;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite en memoria: 20 peticiones por minuto e IP. No usa base de datos ni
 * servicios externos. El estado se pierde al reiniciar, aceptable para el MVP
 * y suficiente para controlar el costo del proveedor de IA.
 */
@Component
public class LimitadorTasa {

    public static final int MAXIMO_POR_VENTANA = 20;
    public static final Duration VENTANA = Duration.ofMinutes(1);

    private final Clock reloj;
    private final int maximo;
    private final Map<String, Deque<Instant>> accesos = new ConcurrentHashMap<>();

    public LimitadorTasa() {
        this(Clock.systemUTC(), MAXIMO_POR_VENTANA);
    }

    public LimitadorTasa(Clock reloj, int maximo) {
        this.reloj = reloj;
        this.maximo = maximo;
    }

    public boolean permitir(String ip) {
        String clave = ip == null || ip.isBlank() ? "desconocida" : ip;
        Instant ahora = reloj.instant();
        Instant desde = ahora.minus(VENTANA);

        Deque<Instant> marcas = accesos.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (marcas) {
            while (!marcas.isEmpty() && marcas.peekFirst().isBefore(desde)) {
                marcas.pollFirst();
            }
            if (marcas.size() >= maximo) {
                return false;
            }
            marcas.addLast(ahora);
            return true;
        }
    }

    /** Solo para pruebas y para liberar memoria entre escenarios. */
    public void limpiar() {
        accesos.clear();
    }
}
