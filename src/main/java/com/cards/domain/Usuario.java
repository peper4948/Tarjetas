/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 *
 * @author jprfc
 */
@Entity
@Table(name="USUARIO_TB")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ID_USUARIO")
    private Integer idUsuario;
    
    @Column(name="NOMBRE", length = 100)
    private String nombreUsuario;
    
    @Column(name="AEPELLIDO_PAT", length = 100)
    private String apellidoPaternoUsuario;    
    
    
    @Column(name="AEPELLIDO_MAT",length = 100)
    private String apellidoMaternoUsuario;
    
    @Column (name="CORREO",length = 255)
    private String correoUsuario;
    
    @Column (name="CONTRASENA_HASH",length = 255)
    private String contrasenaHashUsuario;
    
    @Column(name="FECHA_CREACION")
    private LocalDate fechaCreacionUsuario;
    
    @ManyToOne (fetch=FetchType.LAZY)
    @JoinColumn (name = "ID_ESTADO")
    private Estado estado;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name ="ID_EMPRESA")
    private Empresa empresa;
    
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn (name="ID_ROL")
    private Rol rol;
}
