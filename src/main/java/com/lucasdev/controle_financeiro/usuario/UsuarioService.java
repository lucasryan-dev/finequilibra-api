package com.lucasdev.controle_financeiro.usuario;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.exception.RecursoNaoEncontradoException;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

@Service

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public UsuarioResponse buscaPerfil(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        return UsuarioResponse.from(usuario);
    }

    private Usuario buscarUsuario(Long usuarioId){
        return usuarioRepository.findById(usuarioId).
                orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }


}
