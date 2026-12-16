package com.lucasdev.controle_financeiro.usuario;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.categoria.CategoriaRepository;
import com.lucasdev.controle_financeiro.exception.ConflitoException;
import com.lucasdev.controle_financeiro.exception.RecursoNaoEncontradoException;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.foto.FotoService;
import com.lucasdev.controle_financeiro.transacao.TransacaoRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final TransacaoRepository transacaoRepository;
    private final CategoriaRepository categoriaRepository;
    private final PasswordEncoder passwordEncoder;
    private final FotoService fotoService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          TransacaoRepository transacaoRepository,
                          CategoriaRepository categoriaRepository,
                          PasswordEncoder passwordEncoder,
                          FotoService fotoService) {
        this.usuarioRepository = usuarioRepository;
        this.transacaoRepository = transacaoRepository;
        this.categoriaRepository = categoriaRepository;
        this.passwordEncoder = passwordEncoder;
        this.fotoService = fotoService;
    }

    public UsuarioResponse buscarPerfil(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(Long usuarioId, AtualizarPerfilRequest request) {
        Usuario usuario = buscarUsuario(usuarioId);

        String email = request.email().trim().toLowerCase();

        if (usuarioRepository.existsByEmailAndIdNot(email, usuarioId)) {
            throw new ConflitoException("Já existe uma conta com esse e-mail");
        }

        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setDescricao(limparTexto(request.descricao()));

        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public UsuarioResponse atualizarFoto(Long usuarioId, MultipartFile arquivo) {
        validarFoto(arquivo);
        Usuario usuario = buscarUsuario(usuarioId);

        String url = fotoService.enviarFotoPerfil(arquivo, usuarioId);
        usuario.setFotoUrl(url);

        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public void alterarSenha(Long usuarioId, AlterarSenhaRequest request) {
        Usuario usuario = buscarUsuario(usuarioId);

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenha())) {
            throw new RegraNegocioException("A senha atual está incorreta");
        }

        usuario.setSenha(passwordEncoder.encode(request.novaSenha()));
    }

    @Transactional
    public void excluirConta(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);

        transacaoRepository.deleteByUsuarioId(usuarioId);
        categoriaRepository.deleteByUsuarioId(usuarioId);
        usuarioRepository.delete(usuario);
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    // null ou só espaços viram null; o resto perde os espaços das pontas
    private String limparTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    private static final List<String> TIPOS_DE_FOTO = List.of("image/jpeg", "image/png", "image/webp");

    private void validarFoto(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("Escolha uma foto para enviar");
        }

        if (!TIPOS_DE_FOTO.contains(arquivo.getContentType())) {
            throw new RegraNegocioException("A foto deve ser JPG, PNG ou WEBP");
        }
    }
}