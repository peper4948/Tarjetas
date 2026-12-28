package com.cards.config;

import com.cards.security.IntentosLoginService;
import com.cards.security.Roles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, IntentosLoginService intentos)
            throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/error").permitAll()
                .requestMatchers("/empresas/**").hasRole(Roles.SUPERADMIN)
                .requestMatchers("/usuarios/**").hasAnyRole(Roles.SUPERADMIN, Roles.ADMIN)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo")
                .passwordParameter("contrasena")
                .successHandler(alEntrar(intentos))
                .failureHandler(alFallar(intentos)))
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?salir"));
        return http.build();
    }

    private AuthenticationSuccessHandler alEntrar(IntentosLoginService intentos) {
        return (request, response, authentication) -> {
            intentos.limpiar(authentication.getName());
            response.sendRedirect(request.getContextPath() + "/inicio");
        };
    }

    private AuthenticationFailureHandler alFallar(IntentosLoginService intentos) {
        return (request, response, error) -> {
            boolean bloqueado = error instanceof LockedException;
            if (error instanceof BadCredentialsException) {
                bloqueado = intentos.registrarFallo(request.getParameter("correo"));
            }
            response.sendRedirect(request.getContextPath() + (bloqueado ? "/login?bloqueado" : "/login?error"));
        };
    }
}
