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
}