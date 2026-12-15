package br.com.desafioplayer.obrigacoes.usuario;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMINISTRADOR")
class UsuarioApiTests {

    private static final String USUARIOS = "/api/usuarios";

    @Autowired
    private MockMvc mvc;

    @Test
    void cadastraAtivoEditaParaInativoEPreservaConsulta() throws Exception {
        String endereco = mvc.perform(post(USUARIOS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Responsável do teste","situacao":"ATIVO"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.situacao").value("ATIVO"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Responsável inativo do teste","situacao":"INATIVO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Responsável inativo do teste"));

        mvc.perform(get(endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("INATIVO"));

        mvc.perform(get(USUARIOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nome == 'Responsável inativo do teste' && @.situacao == 'INATIVO')]")
                        .isNotEmpty());
    }

    @Test
    void atribuiSituacaoInativaQuandoCadastroOmiteASituacao() throws Exception {
        mvc.perform(post(USUARIOS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Responsável sem situação"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.situacao").value("INATIVO"));
    }

    @Test
    void rejeitaNomeVazioERetornaNaoEncontradoParaIdAusente() throws Exception {
        mvc.perform(post(USUARIOS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());

        mvc.perform(get(USUARIOS + "/" + Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());
    }
}
