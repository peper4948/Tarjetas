package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "CANJE_TB")
public class Canje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_CANJE")
    private Integer idCanje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_TARJETA", nullable = false)
    private Tarjeta tarjeta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_USUARIO", nullable = false)
    private Usuario usuario;

    @Column(name = "PREMIO", length = 255, nullable = false)
    private String premio;

    @Column(name = "SELLOS_USADOS", nullable = false)
    private Integer sellosUsados;

    @Column(name = "FECHA_CANJE", nullable = false)
    private LocalDateTime fechaCanje;

    public Integer getIdCanje() {
        return idCanje;
    }

    public void setIdCanje(Integer idCanje) {
        this.idCanje = idCanje;
    }

    public Tarjeta getTarjeta() {
        return tarjeta;
    }

    public void setTarjeta(Tarjeta tarjeta) {
        this.tarjeta = tarjeta;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getPremio() {
        return premio;
    }

    public void setPremio(String premio) {
        this.premio = premio;
    }

    public Integer getSellosUsados() {
        return sellosUsados;
    }

    public void setSellosUsados(Integer sellosUsados) {
        this.sellosUsados = sellosUsados;
    }

    public LocalDateTime getFechaCanje() {
        return fechaCanje;
    }

    public void setFechaCanje(LocalDateTime fechaCanje) {
        this.fechaCanje = fechaCanje;
    }
    
    
    
}