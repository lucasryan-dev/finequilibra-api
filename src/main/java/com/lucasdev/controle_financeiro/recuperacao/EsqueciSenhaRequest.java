package com.lucasdev.controle_financeiro.recuperacao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EsqueciSenhaRequest(
        @NotBlank @Email @Size(max = 150) String email
) {
}
