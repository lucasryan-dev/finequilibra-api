package com.lucasdev.controle_financeiro.auth;

import com.lucasdev.controle_financeiro.usuario.Usuario;

public record UsuarioResponse(Long id, String nome, String email, String descricao, String fotoUrl) {
    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getDescricao(),
                usuario.getFotoUrl()
        );
    }
}
