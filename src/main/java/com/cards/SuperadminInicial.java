package com.cards.config;

import com.cards.domain.Estado;
import com.cards.domain.Rol;
import com.cards.domain.Usuario;
import com.cards.repository.EstadoRepository;
import com.cards.repository.RolRepository;
import com.cards.repository.UsuarioRepository;
import com.cards.security.Roles;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crea el primer superadministrador al arrancar, si todavía no hay ninguno. */
@Component
public class SuperadminInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperadminInicial.class);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final EstadoRepository estadoRepository;
    private final PasswordEncoder passwordEncoder;
    private final String correo;
    private final String contrasena;

    public SuperadminInicial(UsuarioRepository usuarioRepository, RolRepository rolRepository,
            EstadoRepository estadoRepository, PasswordEncoder passwordEncoder,
            @Value("${ADMIN_CORREO:}") String correo,
            @Value("${ADMIN_PASSWORD:}") String contrasena) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.estadoRepository = estadoRepository;
        this.passwordEncoder = passwordEncoder;
        this.correo = correo.trim();
        this.contrasena = contrasena;
    }

    @Override
    public void run(String... args) {
        Rol rol = rolRepository.findAll().stream()
                .filter(r -> Roles.SUPERADMIN.equals(Roles.normalizar(r.getNombreRol())))
                .findFirst().orElse(null);
        Estado activo = estadoRepository.findAll().stream()
                .filter(e -> "ACTIVO".equalsIgnoreCase(e.getNombreEstado()))
                .findFirst().orElse(null);

        if (rol == null || activo == null) {
            log.warn("Falta el rol de superadministrador en ROL_TB o el estado ACTIVO en ESTADO_TB");
            return;
        }
        if (usuarioRepository.existsByRol(rol)) {
            return;
        }
        if (correo.isEmpty() || contrasena.length() < 8) {
            log.warn("No hay superadministrador. Defina ADMIN_CORREO y ADMIN_PASSWORD (minimo 8 caracteres)");
            return;
        }
        if (usuarioRepository.existsByCorreoUsuario(correo)) {
            log.warn("No se creo el superadministrador: ADMIN_CORREO ya pertenece a otro usuario");
            return;
        }

        Usuario usuario = new Usuario();
        usuario.setNombreUsuario("Superadministrador");
        usuario.setCorreoUsuario(correo);
        usuario.setContrasenaHashUsuario(passwordEncoder.encode(contrasena));
        usuario.setFechaCreacionUsuario(LocalDate.now());
        usuario.setEstado(activo);
        usuario.setRol(rol);
        usuarioRepository.save(usuario);
        log.info("Superadministrador inicial creado");
    }
}
