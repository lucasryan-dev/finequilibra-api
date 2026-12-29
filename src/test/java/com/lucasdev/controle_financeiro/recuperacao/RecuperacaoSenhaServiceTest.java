package com.lucasdev.controle_financeiro.recuperacao;

import com.lucasdev.controle_financeiro.email.EmailService;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.usuario.Usuario;
import com.lucasdev.controle_financeiro.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecuperacaoSenhaServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TokenRecuperacaoSenhaRepository tokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    private RecuperacaoSenhaService service;

    @BeforeEach
    void setUp() {
        service = new RecuperacaoSenhaService(
                usuarioRepository, tokenRepository, passwordEncoder, emailService, "http://localhost:5500");
    }

    @Test
    void deveSalvarApenasOHashDoTokenEEnviarOLinkPorEmail() {
        Usuario usuario = mock(Usuario.class);
        when(usuarioRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(usuario));

        service.solicitarRecuperacao("  Ana@Email.com ");

        ArgumentCaptor<TokenRecuperacaoSenha> captor = ArgumentCaptor.forClass(TokenRecuperacaoSenha.class);
        verify(tokenRepository).save(captor.capture());

        TokenRecuperacaoSenha salvo = captor.getValue();
        assertThat(salvo.getUsuario()).isEqualTo(usuario);
        assertThat(salvo.getTokenHash()).hasSize(64).matches("[0-9a-f]+");
        assertThat(salvo.getExpiraEm())
                .isAfter(Instant.now().plus(Duration.ofMinutes(29)))
                .isBefore(Instant.now().plus(Duration.ofMinutes(31)));
        assertThat(salvo.isUsado()).isFalse();

        verify(emailService).enviarRecuperacaoSenha(
                any(), any(), startsWith("http://localhost:5500/redefinir-senha.html?token="));
    }

    @Test
    void naoDeveSalvarTokenNemEnviarEmailQuandoEmailNaoExiste() {
        when(usuarioRepository.findByEmail("ninguem@email.com")).thenReturn(Optional.empty());

        service.solicitarRecuperacao("ninguem@email.com");

        verify(tokenRepository, never()).save(any());
        verify(emailService, never()).enviarRecuperacaoSenha(any(), any(), any());
    }

    @Test
    void deveTrocarASenhaEMarcarOTokenComoUsado() {
        Usuario usuario = mock(Usuario.class);
        TokenRecuperacaoSenha token = new TokenRecuperacaoSenha(
                usuario, service.gerarHash("token-valido"), Instant.now().plus(Duration.ofMinutes(10)));

        when(tokenRepository.findByTokenHash(service.gerarHash("token-valido"))).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("novasenha123")).thenReturn("senha-criptografada");

        service.redefinirSenha("token-valido", "novasenha123");

        verify(usuario).setSenha("senha-criptografada");
        assertThat(token.isUsado()).isTrue();
    }

    @Test
    void deveRecusarTokenInexistente() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.redefinirSenha("token-falso", "novasenha123"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Link inválido ou expirado");

        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void deveRecusarTokenJaUsado() {
        Usuario usuario = mock(Usuario.class);
        TokenRecuperacaoSenha token = new TokenRecuperacaoSenha(
                usuario, service.gerarHash("token-usado"), Instant.now().plus(Duration.ofMinutes(10)));
        token.marcarComoUsado();

        when(tokenRepository.findByTokenHash(service.gerarHash("token-usado"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.redefinirSenha("token-usado", "novasenha123"))
                .isInstanceOf(RegraNegocioException.class);

        verify(usuario, never()).setSenha(anyString());
    }

    @Test
    void deveRecusarTokenExpirado() {
        Usuario usuario = mock(Usuario.class);
        TokenRecuperacaoSenha token = new TokenRecuperacaoSenha(
                usuario, service.gerarHash("token-expirado"), Instant.now().minus(Duration.ofMinutes(1)));

        when(tokenRepository.findByTokenHash(service.gerarHash("token-expirado"))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.redefinirSenha("token-expirado", "novasenha123"))
                .isInstanceOf(RegraNegocioException.class);

        verify(usuario, never()).setSenha(anyString());
    }
}