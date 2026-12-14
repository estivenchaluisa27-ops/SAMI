package com.sami.familia.infrastructure.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Representacion JPA del agregado Sos. No comparte tablas ni entidades con
 * otros microservicios: la base sami_db es solo una decision de infraestructura.
 */
@Entity
@Table(name = "sos", indexes = @Index(name = "idx_sos_estado", columnList = "estado"))
public class SosJpaEntity {

    @Id
    @Column(name = "id_sos", length = 100, nullable = false)
    private String idSos;

    @Column(name = "familia_origen", nullable = false, length = 100)
    private String familiaOrigen;

    @Column(nullable = false, length = 200)
    private String ciudadano;

    @Column(nullable = false)
    private Double latitud;

    @Column(nullable = false)
    private Double longitud;

    @Column(nullable = false, length = 20)
    private String prioridad;

    @Column(name = "activado_en", nullable = false)
    private Instant activadoEn;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "token_confirmacion", nullable = false, length = 20)
    private String tokenConfirmacion;

    @Column(name = "rescatista_id", length = 100)
    private String rescatistaId;

    public String getIdSos() {
        return idSos;
    }

    public void setIdSos(String idSos) {
        this.idSos = idSos;
    }

    public String getFamiliaOrigen() {
        return familiaOrigen;
    }

    public void setFamiliaOrigen(String familiaOrigen) {
        this.familiaOrigen = familiaOrigen;
    }

    public String getCiudadano() {
        return ciudadano;
    }

    public void setCiudadano(String ciudadano) {
        this.ciudadano = ciudadano;
    }

    public Double getLatitud() {
        return latitud;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public Instant getActivadoEn() {
        return activadoEn;
    }

    public void setActivadoEn(Instant activadoEn) {
        this.activadoEn = activadoEn;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getTokenConfirmacion() {
        return tokenConfirmacion;
    }

    public void setTokenConfirmacion(String tokenConfirmacion) {
        this.tokenConfirmacion = tokenConfirmacion;
    }

    public String getRescatistaId() {
        return rescatistaId;
    }

    public void setRescatistaId(String rescatistaId) {
        this.rescatistaId = rescatistaId;
    }
}
