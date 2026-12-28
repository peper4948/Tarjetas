package com.cards.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class NotificacionTarjetaId implements Serializable {

    @Column(name = "ID_NOTIFICACION")
    private Integer idNotificacion;

    @Column(name = "ID_TARJETA")
    private Integer idTarjeta;

    public NotificacionTarjetaId() {
    }

    public NotificacionTarjetaId(Integer idNotificacion, Integer idTarjeta) {
        this.idNotificacion = idNotificacion;
        this.idTarjeta = idTarjeta;
    }

    public Integer getIdNotificacion() {
        return idNotificacion;
    }

    public Integer getIdTarjeta() {
        return idTarjeta;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NotificacionTarjetaId otro)) return false;
        return Objects.equals(idNotificacion, otro.idNotificacion)
                && Objects.equals(idTarjeta, otro.idTarjeta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idNotificacion, idTarjeta);
    }
}