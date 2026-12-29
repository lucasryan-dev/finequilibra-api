package com.lucasdev.controle_financeiro.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String remetente;

    public EmailService(JavaMailSender mailSender,
                        @Value("${spring.mail.username}") String remetente) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    public void enviarRecuperacaoSenha(String paraEmail, String paraNome, String link) {
        if (remetente == null || remetente.isBlank()) {
            log.info("EMAIL_USUARIO ausente. Link de recuperação (DEV): {}", link);
            return;
        }

        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, "UTF-8");

            helper.setFrom(remetente, "FinEquilibra");
            helper.setTo(paraEmail);
            helper.setSubject("Redefinição de senha · FinEquilibra");
            helper.setText(montarHtml(paraNome, link), true);

            mailSender.send(mensagem);
        } catch (MessagingException | MailException | UnsupportedEncodingException e) {
            log.error("Falha ao enviar e-mail de recuperação: {}", e.getMessage());
        }
    }

    private String montarHtml(String nome, String link) {
        return """
                <p>Olá, %s!</p>
                <p>Recebemos um pedido para redefinir a senha da sua conta no FinEquilibra.</p>
                <p><a href="%s">Clique aqui para criar uma nova senha</a></p>
                <p>O link vale por 30 minutos e só pode ser usado uma vez.</p>
                <p>Se não foi você, ignore este e-mail. Sua senha continua a mesma.</p>
                """.formatted(nome, link);
    }
}