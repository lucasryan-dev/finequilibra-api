package com.lucasdev.controle_financeiro.usuario;

import jakarta.validation.constraints.*;

public record AtualizarPerfilRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres")
        String email,

        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
        String descricao
) {
}