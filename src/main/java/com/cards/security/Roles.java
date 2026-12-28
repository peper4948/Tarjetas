package com.cards.security;

import java.util.Locale;

/** Nombres de rol que usa Spring Security. */
public final class Roles {

    public static final String SUPERADMIN = "SUPERADMIN";
    public static final String ADMIN = "ADMIN";
    public static final String TRABAJADOR = "TRABAJADOR";

    private Roles() {
    }

    /** Pasa "Super-admin", "SUPER_ADMIN" o "super admin" a "SUPERADMIN". */
    public static String normalizar(String nombreRol) {
        if (nombreRol == null) {
            return "";
        }
        return nombreRol.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
    }
}
