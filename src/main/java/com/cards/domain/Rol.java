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
@Table(name = "ROL_TB")
public class Rol {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ID_ROL")
    private Integer idRol;
    
    @Column(name ="NOMBRE_ROL", length = 100)
    private String nombreRol;
    @Column(name= "DESCRIPCION",length = 255)
    private String descripcionRol;

    public Integer getIdRol() {
        return idRol;
    }

    public void setIdRol(Integer idRol) {
        this.idRol = idRol;
    }

    public String getNombreRol() {
        return nombreRol;
    }

    public void setNombreRol(String nombreRol) {
        this.nombreRol = nombreRol;
    }

    public String getDescripcionRol() {
        return descripcionRol;
    }

    public void setDescripcionRol(String descripcionRol) {
        this.descripcionRol = descripcionRol;
    }
    
    
    
}
