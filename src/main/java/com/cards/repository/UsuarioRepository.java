package com.cards.repository;

import com.cards.domain.Rol;
import com.cards.domain.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    // Trae de una vez lo que ocupa el login
    @EntityGraph(attributePaths = {"rol", "estado", "empresa", "empresa.estado"})
    Optional<Usuario> findByCorreoUsuario(String correoUsuario);

    boolean existsByCorreoUsuario(String correoUsuario);

    boolean existsByRol(Rol rol);
}
