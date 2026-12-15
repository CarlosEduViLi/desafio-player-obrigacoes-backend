package br.com.desafioplayer.obrigacoes.empresa;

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
class EmpresaApiTests {

    private static final String EMPRESAS = "/api/empresas";

    @Autowired
    private MockMvc mvc;

    @Test
    void cadastraConsultaEditaEListaEmpresaInativa() throws Exception {
        String endereco = mvc.perform(post(EMPRESAS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":" Empresa do teste "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Empresa do teste"))
                .andExpect(jsonPath("$.situacao").value("INATIVO"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("INATIVO"));

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Empresa do teste","situacao":"ATIVO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ATIVO"));

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Empresa inativa do teste","situacao":"INATIVO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Empresa inativa do teste"))
                .andExpect(jsonPath("$.situacao").value("INATIVO"));

        mvc.perform(get(EMPRESAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nome == 'Empresa inativa do teste' && @.situacao == 'INATIVO')]")
                        .isNotEmpty());
    }

    @Test
    void rejeitaNomeEmBrancoEValoresDeSituacaoDesconhecidos() throws Exception {
        mvc.perform(post(EMPRESAS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());

        mvc.perform(post(EMPRESAS)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Empresa","situacao":"PENDENTE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void retornaNaoEncontradoNaConsultaEEdicaoDeEmpresaInexistente() throws Exception {
        String endereco = EMPRESAS + "/" + Long.MAX_VALUE;

        mvc.perform(get(endereco))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Empresa","situacao":"ATIVO"}
                                """))
                .andExpect(status().isNotFound());
    }
}
