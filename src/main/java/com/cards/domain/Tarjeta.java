package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "TARJETA_TB")
public class Tarjeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_TARJETA")
    private Integer idTarjeta;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_CLIENTE", nullable = false, unique = true)
    private Cliente cliente;

    @Column(name = "MEDIO_REGISTRO", length = 20)
    private String medioRegistro;

    @Column(name = "SELLOS_ACTUALES", nullable = false)
    private Integer sellosActuales = 0;

    @Column(name = "GOOGLE_OBJECT_ID", length = 255, unique = true)
    private String googleObjectId;

    @Column(name = "APPLE_SERIAL", length = 64, unique = true)
    private String appleSerial;

    @Column(name = "APPLE_AUTH_TOKEN", length = 64)
    private String appleAuthToken;

    @Column(name = "FECHA_CREACION")
    private LocalDate fechaCreacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ESTADO")
    private Estado estado;

    public Integer getIdTarjeta() {
        return idTarjeta;
    }

    public void setIdTarjeta(Integer idTarjeta) {
        this.idTarjeta = idTarjeta;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public String getMedioRegistro() {
        return medioRegistro;
    }

    public void setMedioRegistro(String medioRegistro) {
        this.medioRegistro = medioRegistro;
    }

    public Integer getSellosActuales() {
        return sellosActuales;
    }

    public void setSellosActuales(Integer sellosActuales) {
        this.sellosActuales = sellosActuales;
    }

    public String getGoogleObjectId() {
        return googleObjectId;
    }

    public void setGoogleObjectId(String googleObjectId) {
        this.googleObjectId = googleObjectId;
    }

    public String getAppleSerial() {
        return appleSerial;
    }

    public void setAppleSerial(String appleSerial) {
        this.appleSerial = appleSerial;
    }

    public String getAppleAuthToken() {
        return appleAuthToken;
    }

    public void setAppleAuthToken(String appleAuthToken) {
        this.appleAuthToken = appleAuthToken;
    }

    public LocalDate getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDate fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }
    
    
    
}