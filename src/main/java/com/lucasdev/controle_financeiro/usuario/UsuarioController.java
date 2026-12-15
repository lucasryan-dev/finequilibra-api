package com.lucasdev.controle_financeiro.usuario;

import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Pefil", description = "Dados da conta do usuário logado")
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Mostrar o perfil do usuário logado")
    @GetMapping("/me")
    public UsuarioResponse buscarPerfil(@AuthenticationPrincipal Jwt jwt) {
        return usuarioService.buscarPerfil(usuarioId(jwt));
    }

    private Long usuarioId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    @Operation(summary = "Atualiza o nome e o e-mail do usuário logado")
    @PutMapping("/me")
    public UsuarioResponse atualizarPerfil(@Valid @RequestBody AtualizarPerfilRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.atualizarPerfil(usuarioId(jwt), request);
    }

    @Operation(summary = "Troca a senha do usuário logado")
    @PutMapping("/me/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarSenha(@Valid @RequestBody AlterarSenhaRequest request,
                                        @AuthenticationPrincipal Jwt jwt) {
        usuarioService.alterarSenha(usuarioId(jwt), request);
    }

    @Operation(summary = "Exclui a conta do usuário logado e todos os seus dados")
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirConta(@AuthenticationPrincipal Jwt jwt){
        usuarioService.excluirConta(usuarioId(jwt));
    }
}
