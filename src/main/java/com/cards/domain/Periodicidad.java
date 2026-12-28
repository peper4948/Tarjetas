package com.cards.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "PERIODICIDAD_TB")
public class Periodicidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_PERIODICIDAD")
    private Integer idPeriodicidad;

    @Column(name = "NOMBRE", length = 100)
    private String nombrePeriodicidad;

    @Column(name = "MESES", nullable = false)
    private Integer mesesPeriodicidad;

    @Column(name = "PRECIO", precision = 10, scale = 2, nullable = false)
    private BigDecimal precioPeriodicidad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ESTADO")
    private Estado estado;

    public Integer getIdPeriodicidad() {
        return idPeriodicidad;
    }

    public void setIdPeriodicidad(Integer idPeriodicidad) {
        this.idPeriodicidad = idPeriodicidad;
    }

    public String getNombrePeriodicidad() {
        return nombrePeriodicidad;
    }

    public void setNombrePeriodicidad(String nombrePeriodicidad) {
        this.nombrePeriodicidad = nombrePeriodicidad;
    }

    public Integer getMesesPeriodicidad() {
        return mesesPeriodicidad;
    }

    public void setMesesPeriodicidad(Integer mesesPeriodicidad) {
        this.mesesPeriodicidad = mesesPeriodicidad;
    }

    public BigDecimal getPrecioPeriodicidad() {
        return precioPeriodicidad;
    }

    public void setPrecioPeriodicidad(BigDecimal precioPeriodicidad) {
        this.precioPeriodicidad = precioPeriodicidad;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }
}
