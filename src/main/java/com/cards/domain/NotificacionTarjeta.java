package com.cards.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "NOTIFICACION_TARJETA_TB")
public class NotificacionTarjeta {

    @EmbeddedId
    private NotificacionTarjetaId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idNotificacion")
    @JoinColumn(name = "ID_NOTIFICACION")
    private Notificacion notificacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("idTarjeta")
    @JoinColumn(name = "ID_TARJETA")
    private Tarjeta tarjeta;

    @Column(name = "FECHA_ENVIO")
    private LocalDateTime fechaEnvio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ESTADO")
    private Estado estado;

    public NotificacionTarjeta() {
    }

    public NotificacionTarjeta(Notificacion notificacion, Tarjeta tarjeta) {
        this.id = new NotificacionTarjetaId(
                notificacion.getIdNotificacion(), tarjeta.getIdTarjeta());
        this.notificacion = notificacion;
        this.tarjeta = tarjeta;
    }

    public NotificacionTarjetaId getId() {
        return id;
    }

    public void setId(NotificacionTarjetaId id) {
        this.id = id;
    }

    public Notificacion getNotificacion() {
        return notificacion;
    }

    public void setNotificacion(Notificacion notificacion) {
        this.notificacion = notificacion;
    }

    public Tarjeta getTarjeta() {
        return tarjeta;
    }

    public void setTarjeta(Tarjeta tarjeta) {
        this.tarjeta = tarjeta;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }
}
