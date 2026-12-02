package com.example.SteamScrapper.Controller;

import com.example.SteamScrapper.Model.Entities.Usuario;
import com.example.SteamScrapper.Service.EmailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/teste-email")
public class TesteEmailController {

    private final EmailService emailService;

    public TesteEmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping
    public String disparar() {
        Usuario usuario = new Usuario();
        usuario.setEmailUsuario("destinatario@exemplo.com");
        usuario.setNotificacoesEmail(true);

        boolean enviado = emailService.enviarNotificacaoEmail(
                usuario,
                "Assunto de Teste",
                "<h1>Funcionou!</h1><p>Este é um teste do Mailtrap.</p>"
        );

        return enviado ? "E-mail disparado" : "Falha ao enviar (verifique os logs)";
    }
}