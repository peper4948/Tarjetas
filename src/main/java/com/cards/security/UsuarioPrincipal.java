package com.cards.security;

import com.cards.domain.Empresa;
import com.cards.domain.Estado;
import com.cards.domain.Usuario;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Datos del usuario que se guardan en la sesión. No guarda la entidad completa. */
public class UsuarioPrincipal implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Integer idUsuario;
    private final String nombre;
    private final String correo;
    private String contrasenaHash;
    private final String rol;
    private final Integer idEmpresa;
    private final String nombreEmpresa;
    private final boolean activo;
    private final boolean bloqueado;

    public UsuarioPrincipal(Usuario usuario) {
        Empresa empresa = usuario.getEmpresa();
        this.idUsuario = usuario.getIdUsuario();
        this.nombre = usuario.getNombreUsuario();
        this.correo = usuario.getCorreoUsuario();
        this.contrasenaHash = usuario.getContrasenaHashUsuario();
        this.rol = usuario.getRol() == null ? "" : Roles.normalizar(usuario.getRol().getNombreRol());
        this.idEmpresa = empresa == null ? null : empresa.getIdEmpresa();
        this.nombreEmpresa = empresa == null ? null : empresa.getNombreEmpresa();

        // Solo el superadministrador puede no tener empresa
        boolean empresaValida = empresa == null
                ? Roles.SUPERADMIN.equals(rol)
                : esActivo(empresa.getEstado());
        this.activo = esActivo(usuario.getEstado()) && empresaValida;

        LocalDateTime hasta = usuario.getBloqueadoHastaUsuario();
        this.bloqueado = hasta != null && hasta.isAfter(LocalDateTime.now());
    }

    private static boolean esActivo(Estado estado) {
        return estado != null && "ACTIVO".equalsIgnoreCase(estado.getNombreEstado());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Override
    public String getUsername() {
        return correo;
    }

    @Override
    public String getPassword() {
        return contrasenaHash;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !bloqueado;
    }

    /** Spring lo llama después del login, para no dejar el hash en la sesión. */
    @Override
    public void eraseCredentials() {
        this.contrasenaHash = null;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getNombre() {
        return nombre;
    }

    public String getRol() {
        return rol;
    }

    public Integer getIdEmpresa() {
        return idEmpresa;
    }

    public String getNombreEmpresa() {
        return nombreEmpresa;
    }
}
