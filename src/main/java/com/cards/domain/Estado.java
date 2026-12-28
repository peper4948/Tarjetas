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
@Table(name="ESTADO_TB")
public class Estado {
    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    @Column (name="ID_ESTADO")
    private Integer idEstado;
    
    @Column(name = "NOMBRE", length = 100)
    private String nombreEstado;
    
    @Column(name = "DESCRIPCION", length = 255)
    private String descripcionEstado;

    public Integer getIdEstado() {
        return idEstado;
    }

    public void setIdEstado(Integer idEstado) {
        this.idEstado = idEstado;
    }

    public String getNombreEstado() {
        return nombreEstado;
    }

    public void setNombreEstado(String nombreEstado) {
        this.nombreEstado = nombreEstado;
    }

    public String getDescripcionEstado() {
        return descripcionEstado;
    }

    public void setDescripcionEstado(String descripcionEstado) {
        this.descripcionEstado = descripcionEstado;
    }
    
    
}
