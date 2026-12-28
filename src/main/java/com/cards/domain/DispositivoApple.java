package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "DISPOSITIVO_APPLE_TB")
public class DispositivoApple {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_DISPOSITIVO")
    private Integer idDispositivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_TARJETA", nullable = false)
    private Tarjeta tarjeta;

    @Column(name = "DEVICE_LIBRARY_ID", length = 255, nullable = false)
    private String deviceLibraryId;

    @Column(name = "PUSH_TOKEN", length = 255, nullable = false)
    private String pushToken;

    @Column(name = "FECHA_REGISTRO", nullable = false)
    private LocalDateTime fechaRegistro;

    public Integer getIdDispositivo() {
        return idDispositivo;
    }

    public void setIdDispositivo(Integer idDispositivo) {
        this.idDispositivo = idDispositivo;
    }

    public Tarjeta getTarjeta() {
        return tarjeta;
    }

    public void setTarjeta(Tarjeta tarjeta) {
        this.tarjeta = tarjeta;
    }

    public String getDeviceLibraryId() {
        return deviceLibraryId;
    }

    public void setDeviceLibraryId(String deviceLibraryId) {
        this.deviceLibraryId = deviceLibraryId;
    }

    public String getPushToken() {
        return pushToken;
    }

    public void setPushToken(String pushToken) {
        this.pushToken = pushToken;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
