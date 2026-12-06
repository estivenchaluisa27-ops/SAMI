package com.sami.alertas.infrastructure.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Representacion JPA del agregado ConfigAlerta. El dominio homonimo no conoce
 * anotaciones de persistencia.
 */
@Entity
@Table(name = "alertas_config", indexes = @Index(name = "idx_config_region", columnList = "region"))
public class ConfigAlertaJpaEntity {

    @Id
    @Column(name = "id_configuracion", length = 100, nullable = false)
    private String idConfiguracion;

    @Column(name = "umbral_magnitud", nullable = false)
    private Double umbralMagnitud;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(nullable = false)
    private boolean activo;

    public String getIdConfiguracion() {
        return idConfiguracion;
    }

    public void setIdConfiguracion(String idConfiguracion) {
        this.idConfiguracion = idConfiguracion;
    }

    public Double getUmbralMagnitud() {
        return umbralMagnitud;
    }

    public void setUmbralMagnitud(Double umbralMagnitud) {
        this.umbralMagnitud = umbralMagnitud;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
