package com.sami.alertas.infrastructure.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Representacion JPA del agregado Alerta. Vive solo en infraestructura: el
 * dominio (com.sami.alertas.domain.model.Alerta) no conoce anotaciones de
 * persistencia.
 */
@Entity
@Table(name = "alertas", indexes = @Index(name = "idx_alertas_estado", columnList = "estado"))
public class AlertaJpaEntity {

    @Id
    @Column(name = "id_alerta", length = 100, nullable = false)
    private String idAlerta;

    @Column(name = "sismo_referencia", nullable = false, length = 100)
    private String sismoReferencia;

    @Column(nullable = false)
    private Double magnitud;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(name = "programada_en", nullable = false)
    private Instant programadaEn;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(nullable = false)
    private int intentos;

    public String getIdAlerta() {
        return idAlerta;
    }

    public void setIdAlerta(String idAlerta) {
        this.idAlerta = idAlerta;
    }

    public String getSismoReferencia() {
        return sismoReferencia;
    }

    public void setSismoReferencia(String sismoReferencia) {
        this.sismoReferencia = sismoReferencia;
    }

    public Double getMagnitud() {
        return magnitud;
    }

    public void setMagnitud(Double magnitud) {
        this.magnitud = magnitud;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public Instant getProgramadaEn() {
        return programadaEn;
    }

    public void setProgramadaEn(Instant programadaEn) {
        this.programadaEn = programadaEn;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public int getIntentos() {
        return intentos;
    }

    public void setIntentos(int intentos) {
        this.intentos = intentos;
    }
}
