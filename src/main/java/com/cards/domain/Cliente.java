package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "CLIENTE_TB")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_CLIENTE")
    private Integer idCliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_EMPRESA", nullable = false)
    private Empresa empresa;

    @Column(name = "NOMBRE", length = 100)
    private String nombreCliente;

    @Column(name = "APELLIDO_PAT", length = 100)
    private String apellidoPatCliente;

    @Column(name = "APELLIDO_MAT", length = 100)
    private String apellidoMatCliente;

    @Column(name = "TELEFONO", length = 20)
    private String telefonoCliente;

    @Column(name = "CORREO", length = 255)
    private String correoCliente;

    @Column(name = "ACEPTA_TERMINOS")
    private Boolean aceptaTerminosCliente = false;

    @Column(name = "FECHA_REGISTRO")
    private LocalDate fechaRegistroCliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ESTADO")
    private Estado estado;

    public Integer getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Integer idCliente) {
        this.idCliente = idCliente;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public String getApellidoPatCliente() {
        return apellidoPatCliente;
    }

    public void setApellidoPatCliente(String apellidoPatCliente) {
        this.apellidoPatCliente = apellidoPatCliente;
    }

    public String getApellidoMatCliente() {
        return apellidoMatCliente;
    }

    public void setApellidoMatCliente(String apellidoMatCliente) {
        this.apellidoMatCliente = apellidoMatCliente;
    }

    public String getTelefonoCliente() {
        return telefonoCliente;
    }

    public void setTelefonoCliente(String telefonoCliente) {
        this.telefonoCliente = telefonoCliente;
    }

    public String getCorreoCliente() {
        return correoCliente;
    }

    public void setCorreoCliente(String correoCliente) {
        this.correoCliente = correoCliente;
    }

    public Boolean getAceptaTerminosCliente() {
        return aceptaTerminosCliente;
    }

    public void setAceptaTerminosCliente(Boolean aceptaTerminosCliente) {
        this.aceptaTerminosCliente = aceptaTerminosCliente;
    }

    public LocalDate getFechaRegistroCliente() {
        return fechaRegistroCliente;
    }

    public void setFechaRegistroCliente(LocalDate fechaRegistroCliente) {
        this.fechaRegistroCliente = fechaRegistroCliente;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }
}
