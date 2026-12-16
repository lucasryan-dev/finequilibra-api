package com.lucasdev.controle_financeiro.usuarios;

import com.lucasdev.controle_financeiro.auth.SecurityConfig;
import com.lucasdev.controle_financeiro.auth.UsuarioResponse;
import com.lucasdev.controle_financeiro.exception.RegraNegocioException;
import com.lucasdev.controle_financeiro.usuario.UsuarioController;
import com.lucasdev.controle_financeiro.usuario.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import(SecurityConfig.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(get("/usuarios/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRetornarPerfilSemSenha() throws Exception {
        when(service.buscarPerfil(1L)).thenReturn(new UsuarioResponse(1L, "Lucas", "lucas@email.com", null, null));

        mockMvc.perform(get("/usuarios/me")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Lucas"))
                .andExpect(jsonPath("$.email").value("lucas@email.com"))
                .andExpect(jsonPath("$.senha").doesNotExist()); // a senha NUNCA sai na resposta
    }

    @Test
    void deveRetornar400QuandoSenhaAtualEstiverErrada() throws Exception {
        doThrow(new RegraNegocioException("A senha atual está incorreta"))
                .when(service).alterarSenha(eq(1L), any());

        mockMvc.perform(put("/usuarios/me/senha")
                        .with(jwt().jwt(token -> token.subject("1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            { "senhaAtual": "senhaerrada", "novaSenha": "novasenha123" }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A senha atual está incorreta"));
    }

    @Test
    void deveExcluirContaERetornar204() throws Exception {
        mockMvc.perform(delete("/usuarios/me")
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isNoContent());

        verify(service).excluirConta(1L);
    }

    @Test
    void deveEnviarFoto() throws Exception {
        MockMultipartFile foto = new MockMultipartFile("foto", "eu.png", "image/png", new byte[]{1, 2, 3});
        when(service.atualizarFoto(eq(1L), any()))
                .thenReturn(new UsuarioResponse(1L, "Lucas", "lucas@email.com", null, "https://exemplo.com/usuario-1.png"));

        mockMvc.perform(multipart("/usuarios/me/foto")
                        .file(foto)
                        .with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").value("https://exemplo.com/usuario-1.png"));
    }
}