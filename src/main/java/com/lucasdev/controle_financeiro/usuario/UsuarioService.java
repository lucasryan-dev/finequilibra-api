package com.lucasdev.controle_financeiro.usuario;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.categoria.CategoriaRepository;
import com.lucasdev.controle_financeiro.exception.ConflitoException;
import com.lucasdev.controle_financeiro.exception.RecursoNaoEncontradoException;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.transacao.TransacaoRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoriaRepository categoriaRepository;
    private final TransacaoRepository transacaoRepository;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, CategoriaRepository categoriaRepository, TransacaoRepository transacaoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoriaRepository = categoriaRepository;
        this.transacaoRepository = transacaoRepository;
    }

    public UsuarioResponse buscaPerfil(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        return UsuarioResponse.from(usuario);
    }

    private Usuario buscarUsuario(Long usuarioId){
        return usuarioRepository.findById(usuarioId).
                orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(Long usuarioId, AtualizarPerfilRequest request){
        Usuario usuario = buscarUsuario(usuarioId);

        String email = request.email().trim().toLowerCase();

        if(usuarioRepository.existsByEmailAndIdNot(email, usuarioId)) {
            throw new ConflitoException("Já existe uma conta com esse e-mail");
        }

        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);

        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public void alterarSenha(Long usuarioId, AlterarSenhaRequest request){
        Usuario usuario = buscarUsuario(usuarioId);

        if(!passwordEncoder.matches(request.senhaAtual(), usuario.getSenha())) {
            throw new RegraNegocioException("A senha atual está incorreta");
        }

        usuario.setSenha(passwordEncoder.encode(request.novaSenha()));
    }

    @Transactional
    public void excluirConta(Long usuarioId){
        Usuario usuario = buscarUsuario(usuarioId);

        transacaoRepository.deleteByUsuarioId(usuarioId);
        categoriaRepository.deleteByUsuarioId(usuarioId);
        usuarioRepository.delete(usuario);
    }

}
