package com.cards.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "DISENO_TARJETA_TB")
public class DisenoTarjeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_DISENO")
    private Integer idDiseno;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_EMPRESA", unique = true)
    private Empresa empresa;

    @Column(name = "NOMBRE_PROGRAMA", length = 255)
    private String nombrePrograma;

    @Column(name = "COLOR_FONDO", length = 7)
    private String colorFondo;

    @Column(name = "COLOR_TEXTO", length = 7)
    private String colorTexto;

    @Column(name = "IMAGEN_URL", length = 2048)
    private String imagenUrl;

    @Column(name = "LOGO_URL", length = 2048)
    private String logoUrl;

    @Column(name = "SELLOS_META", nullable = false)
    private Integer sellosMeta;

    @Column(name = "TEXTO_REVERSO", columnDefinition = "TEXT")
    private String textoReverso;

    @Column(name = "PREMIO", length = 255, nullable = false)
    private String premio;

    public Integer getIdDiseno() {
        return idDiseno;
    }

    public void setIdDiseno(Integer idDiseno) {
        this.idDiseno = idDiseno;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public String getNombrePrograma() {
        return nombrePrograma;
    }

    public void setNombrePrograma(String nombrePrograma) {
        this.nombrePrograma = nombrePrograma;
    }

    public String getColorFondo() {
        return colorFondo;
    }

    public void setColorFondo(String colorFondo) {
        this.colorFondo = colorFondo;
    }

    public String getColorTexto() {
        return colorTexto;
    }

    public void setColorTexto(String colorTexto) {
        this.colorTexto = colorTexto;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public Integer getSellosMeta() {
        return sellosMeta;
    }

    public void setSellosMeta(Integer sellosMeta) {
        this.sellosMeta = sellosMeta;
    }

    public String getTextoReverso() {
        return textoReverso;
    }

    public void setTextoReverso(String textoReverso) {
        this.textoReverso = textoReverso;
    }

    public String getPremio() {
        return premio;
    }

    public void setPremio(String premio) {
        this.premio = premio;
    }
    
    
    
}