package com.lucasdev.controle_financeiro.usuarios;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.categoria.CategoriaRepository;
import com.lucasdev.controle_financeiro.exception.ConflitoException;
import com.lucasdev.controle_financeiro.exception.RecursoNaoEncontradoException;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.foto.FotoService;
import com.lucasdev.controle_financeiro.transacao.TransacaoRepository;
import com.lucasdev.controle_financeiro.usuario.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final Long USUARIO_ID = 1L;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TransacaoRepository transacaoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private FotoService fotoService;

    @InjectMocks
    private UsuarioService usuarioService;

    private Usuario usuario;

    @BeforeEach
    void prepararUsuario() {
        // roda antes de CADA teste: um usuário "limpo" para cada um
        usuario = new Usuario("Lucas", "lucas@email.com", "hash-da-senha");
        usuario.setId(USUARIO_ID);
    }

    @Test
    void deveRetornarPerfilDoUsuario() {
        // DADO: o usuário existe
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));

        // QUANDO
        UsuarioResponse perfil = usuarioService.buscarPerfil(USUARIO_ID);

        // ENTÃO
        assertThat(perfil.nome()).isEqualTo("Lucas");
        assertThat(perfil.email()).isEqualTo("lucas@email.com");
    }

    @Test
    void deveLancar404QuandoUsuarioNaoExiste() {
        // DADO: o banco não encontra o usuário
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.empty());

        // QUANDO / ENTÃO
        assertThatThrownBy(() -> usuarioService.buscarPerfil(USUARIO_ID))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void naoDeveAtualizarComEmailDeOutraPessoa() {
        // DADO: o e-mail novo já é de outro usuário
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByEmailAndIdNot("outro@email.com", USUARIO_ID)).thenReturn(true);
        AtualizarPerfilRequest request = new AtualizarPerfilRequest("Lucas", "outro@email.com", null);

        // QUANDO / ENTÃO
        assertThatThrownBy(() -> usuarioService.atualizarPerfil(USUARIO_ID, request))
                .isInstanceOf(ConflitoException.class);
        assertThat(usuario.getEmail()).isEqualTo("lucas@email.com"); // o e-mail não mudou
    }

    @Test
    void naoDeveTrocarSenhaQuandoSenhaAtualEstiverErrada() {
        // DADO: a senha atual não confere
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senhaerrada", "hash-da-senha")).thenReturn(false);
        AlterarSenhaRequest request = new AlterarSenhaRequest("senhaerrada", "novasenha123");

        // QUANDO / ENTÃO
        assertThatThrownBy(() -> usuarioService.alterarSenha(USUARIO_ID, request))
                .isInstanceOf(RegraNegocioException.class);
        verify(passwordEncoder, never()).encode(any()); // a nova senha nunca foi criptografada
    }

    @Test
    void deveSalvarNovaSenhaCriptografada() {
        // DADO: a senha atual confere
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senhaatual", "hash-da-senha")).thenReturn(true);
        when(passwordEncoder.encode("novasenha123")).thenReturn("hash-novo");

        // QUANDO
        usuarioService.alterarSenha(USUARIO_ID, new AlterarSenhaRequest("senhaatual", "novasenha123"));

        // ENTÃO: salvou o HASH, nunca a senha em texto
        assertThat(usuario.getSenha()).isEqualTo("hash-novo");
    }

    @Test
    void deveExcluirContaNaOrdemCerta() {
        // DADO: o usuário existe
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));

        // QUANDO
        usuarioService.excluirConta(USUARIO_ID);

        // ENTÃO: transações → categorias → usuário (por causa das chaves estrangeiras)
        InOrder ordem = inOrder(transacaoRepository, categoriaRepository, usuarioRepository);
        ordem.verify(transacaoRepository).deleteByUsuarioId(USUARIO_ID);
        ordem.verify(categoriaRepository).deleteByUsuarioId(USUARIO_ID);
        ordem.verify(usuarioRepository).delete(usuario);
    }

    @Test
    void naoDeveAceitarArquivoQueNaoEImagem() {
        // DADO: um PDF no lugar da foto
        MockMultipartFile pdf = new MockMultipartFile("foto", "documento.pdf", "application/pdf", new byte[]{1, 2, 3});

        // QUANDO / ENTÃO
        assertThatThrownBy(() -> usuarioService.atualizarFoto(USUARIO_ID, pdf))
                .isInstanceOf(RegraNegocioException.class);
        verify(fotoService, never()).enviarFotoPerfil(any(), any()); // nada foi para o Cloudinary
    }

    @Test
    void deveSalvarUrlDaFoto() {
        // DADO: uma imagem válida e o Cloudinary devolvendo uma URL
        MockMultipartFile foto = new MockMultipartFile("foto", "eu.png", "image/png", new byte[]{1, 2, 3});
        when(usuarioRepository.findById(USUARIO_ID)).thenReturn(Optional.of(usuario));
        when(fotoService.enviarFotoPerfil(foto, USUARIO_ID)).thenReturn("https://exemplo.com/usuario-1.png");

        // QUANDO
        UsuarioResponse resposta = usuarioService.atualizarFoto(USUARIO_ID, foto);

        // ENTÃO
        assertThat(resposta.fotoUrl()).isEqualTo("https://exemplo.com/usuario-1.png");
        assertThat(usuario.getFotoUrl()).isEqualTo("https://exemplo.com/usuario-1.png");
    }
}
