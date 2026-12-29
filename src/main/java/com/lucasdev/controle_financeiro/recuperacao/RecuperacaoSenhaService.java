package com.lucasdev.controle_financeiro.recuperacao;

import com.lucasdev.controle_financeiro.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(RecuperacaoSenhaService.class);
    private static final Duration VALIDADE = Duration.ofMinutes(30);

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperacaoSenhaService(UsuarioRepository usuarioRepository,
                                   TokenRecuperacaoSenhaRepository tokenRepository) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public void solicitarRecuperacao(String email) {
        String emailNormalizado = email.trim().toLowerCase();

        usuarioRepository.findByEmail(emailNormalizado).ifPresent(usuario -> {
            String token = gerarToken();
            String tokenHash = gerarHash(token);
            Instant expiraEm = Instant.now().plus(VALIDADE);

            tokenRepository.save(new TokenRecuperacaoSenha(usuario, tokenHash, expiraEm));

            log.info("Link de recuperação (DEV): redefinir-senha.html?token={}", token);
        });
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