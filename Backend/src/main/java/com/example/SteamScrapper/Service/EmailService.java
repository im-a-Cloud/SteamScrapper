package com.example.SteamScrapper.Service;

import com.example.SteamScrapper.Model.Entities.Usuario;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public class EmailService {
    private static final Logger LOGGER = Logger.getLogger(EmailService.class.getName());

    private final JavaMailSender mailSender;
    private final String remetente;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:noreply@steamscrapper.local}") String remetente
    ) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    public boolean enviarNotificacaoEmail(Usuario usuario, String assunto, String corpoHtml) {
        if (usuario == null || !usuario.isNotificacoesEmail()) {
            return false;
        }
        if (usuario.getEmailUsuario() == null || usuario.getEmailUsuario().isBlank()) {
            return false;
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(remetente);
            helper.setTo(usuario.getEmailUsuario());
            helper.setSubject(assunto);
            helper.setText(corpoHtml, true);

            mailSender.send(mimeMessage);
            return true;
        } catch (MessagingException | MailException e) {
            LOGGER.log(Level.SEVERE,
                    "Falha ao enviar e-mail para " + usuario.getEmailUsuario(), e);
            return false;
        }
    }
}