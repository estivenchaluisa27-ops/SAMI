package com.sami.sismos.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Sismo del dominio. No depende de Spring, JPA ni de la base de datos.
 * El color (rojo, naranja, verde) NO se guarda: se calcula a partir de la
 * magnitud (RN-08). La antiguedad gobierna la opacidad (RN-21).
 */
public class Sismo {

    /** Umbrales de magnitud del semaforo (mismos que el frontend: config.js). */
    private static final double MAG_ROJO = 6.0;
    private static final double MAG_NARANJA = 4.0;

    private String idUsgs;
    private Double magnitud;
    private String lugar;
    private Double latitud;
    private Double longitud;
    private Double profundidad;
    private Instant tiempo;

    public Sismo() {
    }

    public Sismo(String idUsgs, Double magnitud, String lugar,
                 Double latitud, Double longitud, Double profundidad, Instant tiempo) {
        this.idUsgs = idUsgs;
        this.magnitud = magnitud;
        this.lugar = lugar;
        this.latitud = latitud;
        this.longitud = longitud;
        this.profundidad = profundidad;
        this.tiempo = tiempo;
    }

    /** Clase por MAGNITUD: rojo = mas grave (>= 6.0), naranja = 4.0-5.9, verde = < 4.0. */
    public String clase(Instant ahora) {
        double mag = magnitud == null ? 0.0 : magnitud;
        if (mag >= MAG_ROJO) return "rojo";
        if (mag >= MAG_NARANJA) return "naranja";
        return "verde";
    }

    /** Antiguedad para la opacidad: 0 = <= 1 h, 1 = <= 24 h, 2 = resto. */
    public int bucketAntiguedad(Instant ahora) {
        if (tiempo == null) return 2;
        Duration edad = Duration.between(tiempo, ahora);
        if (edad.compareTo(Duration.ofHours(1)) <= 0) return 0;
        if (edad.compareTo(Duration.ofHours(24)) <= 0) return 1;
        return 2;
    }

    public String getIdUsgs() { return idUsgs; }
    public void setIdUsgs(String idUsgs) { this.idUsgs = idUsgs; }

    public Double getMagnitud() { return magnitud; }
    public void setMagnitud(Double magnitud) { this.magnitud = magnitud; }

    public String getLugar() { return lugar; }
    public void setLugar(String lugar) { this.lugar = lugar; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public Double getProfundidad() { return profundidad; }
    public void setProfundidad(Double profundidad) { this.profundidad = profundidad; }

    public Instant getTiempo() { return tiempo; }
    public void setTiempo(Instant tiempo) { this.tiempo = tiempo; }
}
