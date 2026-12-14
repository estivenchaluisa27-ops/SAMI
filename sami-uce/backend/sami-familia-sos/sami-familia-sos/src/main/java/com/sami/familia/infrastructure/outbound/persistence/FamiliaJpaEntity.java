package com.sami.familia.infrastructure.outbound.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Representacion JPA del agregado Familia. Vive solo en infraestructura: el
 * dominio (com.sami.familia.domain.model.Familia) no conoce anotaciones de
 * persistencia.
 */
@Entity
@Table(name = "familias")
public class FamiliaJpaEntity {

    @Id
    @Column(name = "id_familia", length = 100, nullable = false)
    private String idFamilia;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 200)
    private String propietario;

    @OneToMany(mappedBy = "familia", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private List<MiembroJpaEntity> miembros = new ArrayList<>();

    public void agregarMiembro(MiembroJpaEntity miembro) {
        miembros.add(miembro);
        miembro.setFamilia(this);
    }

    public String getIdFamilia() {
        return idFamilia;
    }

    public void setIdFamilia(String idFamilia) {
        this.idFamilia = idFamilia;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPropietario() {
        return propietario;
    }

    public void setPropietario(String propietario) {
        this.propietario = propietario;
    }

    public List<MiembroJpaEntity> getMiembros() {
        return miembros;
    }

    public void setMiembros(List<MiembroJpaEntity> miembros) {
        this.miembros = miembros;
    }
}
