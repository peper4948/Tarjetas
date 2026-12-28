package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "USUARIO_TB")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_USUARIO")
    private Integer idUsuario;

    @Column(name = "NOMBRE", length = 100)
    private String nombreUsuario;

    @Column(name = "APELLIDO_PAT", length = 100)
    private String apellidoPaternoUsuario;

    @Column(name = "APELLIDO_MAT", length = 100)
    private String apellidoMaternoUsuario;

    @Column(name = "CORREO", length = 255, unique = true)
    private String correoUsuario;

    @Column(name = "CONTRASENA_HASH", length = 255)
    private String contrasenaHashUsuario;

    @Column(name = "FECHA_CREACION")
    private LocalDate fechaCreacionUsuario;

    @Column(name = "INTENTOS_FALLIDOS", nullable = false)
    private Integer intentosFallidosUsuario = 0;

    @Column(name = "BLOQUEADO_HASTA")
    private LocalDateTime bloqueadoHastaUsuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ESTADO")
    private Estado estado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_EMPRESA")
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ROL")
    private Rol rol;

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getApellidoPaternoUsuario() {
        return apellidoPaternoUsuario;
    }

    public void setApellidoPaternoUsuario(String apellidoPaternoUsuario) {
        this.apellidoPaternoUsuario = apellidoPaternoUsuario;
    }

    public String getApellidoMaternoUsuario() {
        return apellidoMaternoUsuario;
    }

    public void setApellidoMaternoUsuario(String apellidoMaternoUsuario) {
        this.apellidoMaternoUsuario = apellidoMaternoUsuario;
    }

    public String getCorreoUsuario() {
        return correoUsuario;
    }

    public void setCorreoUsuario(String correoUsuario) {
        this.correoUsuario = correoUsuario;
    }

    public String getContrasenaHashUsuario() {
        return contrasenaHashUsuario;
    }

    public void setContrasenaHashUsuario(String contrasenaHashUsuario) {
        this.contrasenaHashUsuario = contrasenaHashUsuario;
    }

    public LocalDate getFechaCreacionUsuario() {
        return fechaCreacionUsuario;
    }

    public void setFechaCreacionUsuario(LocalDate fechaCreacionUsuario) {
        this.fechaCreacionUsuario = fechaCreacionUsuario;
    }

    public Integer getIntentosFallidosUsuario() {
        return intentosFallidosUsuario;
    }

    public void setIntentosFallidosUsuario(Integer intentosFallidosUsuario) {
        this.intentosFallidosUsuario = intentosFallidosUsuario;
    }

    public LocalDateTime getBloqueadoHastaUsuario() {
        return bloqueadoHastaUsuario;
    }

    public void setBloqueadoHastaUsuario(LocalDateTime bloqueadoHastaUsuario) {
        this.bloqueadoHastaUsuario = bloqueadoHastaUsuario;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }
}
