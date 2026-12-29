package com.lucasdev.controle_financeiro.recuperacao;

import com.lucasdev.controle_financeiro.email.EmailService;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.usuario.Usuario;
import com.lucasdev.controle_financeiro.usuario.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RecuperacaoSenhaService {

    private static final Duration VALIDADE = Duration.ofMinutes(30);

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final String frontUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperacaoSenhaService(UsuarioRepository usuarioRepository,
                                   TokenRecuperacaoSenhaRepository tokenRepository,
                                   PasswordEncoder passwordEncoder,
                                   EmailService emailService,
                                   @Value("${app.front-url}") String frontUrl) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.frontUrl = frontUrl;
    }

    @Transactional
    public void solicitarRecuperacao(String email) {
        String emailNormalizado = email.trim().toLowerCase();

        usuarioRepository.findByEmail(emailNormalizado).ifPresent(usuario -> {
            String token = gerarToken();
            String tokenHash = gerarHash(token);
            Instant expiraEm = Instant.now().plus(VALIDADE);

            tokenRepository.save(new TokenRecuperacaoSenha(usuario, tokenHash, expiraEm));

            String link = frontUrl + "/redefinir-senha.html?token=" + token;
            emailService.enviarRecuperacaoSenha(usuario.getEmail(), usuario.getNome(), link);
        });
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        TokenRecuperacaoSenha tokenSalvo = tokenRepository.findByTokenHash(gerarHash(token))
                .filter(TokenRecuperacaoSenha::estaValido)
                .orElseThrow(() -> new RegraNegocioException("Link inválido ou expirado. Solicite um novo."));

        Usuario usuario = tokenSalvo.getUsuario();
        usuario.setSenha(passwordEncoder.encode(novaSenha));

        tokenSalvo.marcarComoUsado();
    }

    private String gerarToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    String gerarHash(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }
}