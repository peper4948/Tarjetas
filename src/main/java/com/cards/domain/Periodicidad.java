/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.cards.domain;

import jakarta.persistence.*;

/**
 *
 * @author jprfc
 */
@Entity
@Table(name="PERIODICIDAD_TB")
public class Periodicidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ID_PERIODICIDAD")
    private Integer idPeriodicidad;
    
    @Column(name="NOMBRE", length = 100)
    private String nombrePeriodicidad;
    
    @Column (name="MESES", length = 100)
    private String mesesPeriodicidad;
    
    @Column(name="PRECIO")
    private Integer precioPeriodicidad;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="ID_ESTADO")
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

    public String getMesesPeriodicidad() {
        return mesesPeriodicidad;
    }

    public void setMesesPeriodicidad(String mesesPeriodicidad) {
        this.mesesPeriodicidad = mesesPeriodicidad;
    }

    public Integer getPrecioPeriodicidad() {
        return precioPeriodicidad;
    }

    public void setPrecioPeriodicidad(Integer precioPeriodicidad) {
        this.precioPeriodicidad = precioPeriodicidad;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }
    
    
    
}
