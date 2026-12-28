/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Date;

/**
 *
 * @author jprfc
 */
@Entity
@Table(name="EMPRESA_TB")
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idEmpresa;
    
    @Column(name ="NOMBRE", length = 255)
    private String nombreEmpresa;
    
    @Column(name="FECHA_AFILIACION")
    private LocalDate fechaAfiliacionEmpresa;
    
    @Column(name="CEDULA_JURIDICA", length = 10)
    private String cedulaJuridicaEmpresa;
    
    @Column(name="CORREO", length = 255)
    private String correoEmpresa;
    
    @Column(name = "SLUG", length = 255)
    private String slugEmpresa;
    
    @Column(name = "TELEFONO",length = 20)
    private String telefonoEmpresa;
    
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="ID_ESTADO")
    private Estado estado;

    public Integer getIdEmpresa() {
        return idEmpresa;
    }

    public void setIdEmpresa(Integer idEmpresa) {
        this.idEmpresa = idEmpresa;
    }

    public String getNombreEmpresa() {
        return nombreEmpresa;
    }

    public void setNombreEmpresa(String nombreEmpresa) {
        this.nombreEmpresa = nombreEmpresa;
    }

    public LocalDate getFechaAfiliacionEmpresa() {
        return fechaAfiliacionEmpresa;
    }

    public void setFechaAfiliacionEmpresa(LocalDate fechaAfiliacionEmpresa) {
        this.fechaAfiliacionEmpresa = fechaAfiliacionEmpresa;
    }

    public String getCedulaJuridicaEmpresa() {
        return cedulaJuridicaEmpresa;
    }

    public void setCedulaJuridicaEmpresa(String cedulaJuridicaEmpresa) {
        this.cedulaJuridicaEmpresa = cedulaJuridicaEmpresa;
    }

    public String getCorreoEmpresa() {
        return correoEmpresa;
    }

    public void setCorreoEmpresa(String correoEmpresa) {
        this.correoEmpresa = correoEmpresa;
    }

    public String getSlugEmpresa() {
        return slugEmpresa;
    }

    public void setSlugEmpresa(String slugEmpresa) {
        this.slugEmpresa = slugEmpresa;
    }

    public String getTelefonoEmpresa() {
        return telefonoEmpresa;
    }

    public void setTelefonoEmpresa(String telefonoEmpresa) {
        this.telefonoEmpresa = telefonoEmpresa;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }



}
