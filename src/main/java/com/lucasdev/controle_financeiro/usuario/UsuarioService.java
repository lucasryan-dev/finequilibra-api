package com.lucasdev.controle_financeiro.usuario;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.exception.ConflitoException;
import com.lucasdev.controle_financeiro.exception.RecursoNaoEncontradoException;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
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


}
