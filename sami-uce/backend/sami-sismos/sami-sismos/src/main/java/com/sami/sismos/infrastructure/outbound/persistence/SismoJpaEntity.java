package com.sami.sismos.infrastructure.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Representacion JPA de un sismo. Vive solo en infraestructura: el dominio
 * (com.sami.sismos.domain.model.Sismo) no conoce anotaciones de persistencia.
 */
@Entity
@Table(name = "sismos", indexes = @Index(name = "idx_sismos_tiempo", columnList = "tiempo"))
public class SismoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idInterno;

    @Column(unique = true, nullable = false)
    private String idUsgs;

    private Double magnitud;

    @Column(length = 300)
    private String lugar;

    private Double latitud;
    private Double longitud;
    private Double profundidad;
    private Instant tiempo;

    public Long getIdInterno() { return idInterno; }
    public void setIdInterno(Long idInterno) { this.idInterno = idInterno; }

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
