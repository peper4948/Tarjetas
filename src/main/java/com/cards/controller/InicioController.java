package com.cards.controller;

import com.cards.security.UsuarioPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class InicioController {

    @GetMapping("/")
    public String raiz() {
        return "redirect:/inicio";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return usuario != null ? "redirect:/inicio" : "login";
    }

    @GetMapping("/inicio")
    public String inicio(@AuthenticationPrincipal UsuarioPrincipal usuario, Model model) {
        model.addAttribute("usuario", usuario);
        return "inicio";
    }
}
