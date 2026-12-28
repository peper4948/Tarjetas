package com.cards.security;

import com.cards.domain.Usuario;
import com.cards.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bloquea la cuenta 15 minutos después de 5 intentos fallidos seguidos (HU-01-1). */
@Service
public class IntentosLoginService {

    private static final int MAX_INTENTOS = 5;
    private static final int MINUTOS_BLOQUEO = 15;

    private final UsuarioRepository usuarioRepository;

    public IntentosLoginService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** Suma un intento fallido. Devuelve true si con ese intento se bloqueó la cuenta. */
    @Transactional
    public boolean registrarFallo(String correo) {
        if (correo == null) {
            return false;
        }
        Usuario usuario = usuarioRepository.findByCorreoUsuario(correo.trim()).orElse(null);
        if (usuario == null) {
            return false;
        }
        int intentos = usuario.getIntentosFallidosUsuario() + 1;
        if (intentos < MAX_INTENTOS) {
            usuario.setIntentosFallidosUsuario(intentos);
            return false;
        }
        usuario.setIntentosFallidosUsuario(0);
        usuario.setBloqueadoHastaUsuario(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO));
        return true;
    }

    @Transactional
    public void limpiar(String correo) {
        usuarioRepository.findByCorreoUsuario(correo).ifPresent(usuario -> {
            usuario.setIntentosFallidosUsuario(0);
            usuario.setBloqueadoHastaUsuario(null);
        });
    }
}
