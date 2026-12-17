package br.com.desafioplayer.obrigacoes.validacao;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class ValidacaoTextoApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaService empresas;

    @Autowired
    private UsuarioService usuarios;

    @ParameterizedTest
    @ValueSource(strings = {"😀", "🇧🇷", "👩🏽‍💻", "1️⃣", "❤️", "🏽", "🫨"})
    void rejeitaEmojisEmNomesESenhasEmTodosOsCadastros(String emoji) throws Exception {
        String nome = "{\"nome\":\"Nome %s\"}".formatted(emoji);
        mvc.perform(post("/api/empresas").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(nome))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Use um nome de empresa sem emojis."));
        mvc.perform(post("/api/usuarios").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(nome))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Use um nome de responsável sem emojis."));

        String cadastro = """
                {"login":"conta.emoji.teste","senha":"SenhaTeste123%s","perfil":"FUNCIONARIO","empresaIds":[]}
                """.formatted(emoji);
        for (String caminho : new String[]{"/api/sessao/cadastro", "/api/acessos/contas", "/api/acessos/funcionarios"}) {
            mvc.perform(post(caminho).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cadastro))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Use uma senha sem emojis."));
        }
    }

    @Test
    void preservaNomesComAcentosENumerosERejeitaEdicaoComEmoji() throws Exception {
        long empresa = empresas.cadastrar("João & Filhos 123", SituacaoCadastro.ATIVO).id();
        long responsavel = usuarios.cadastrar("José D'Ávila", SituacaoCadastro.ATIVO).id();
        String edicao = "{\"nome\":\"Nome 😀\",\"situacao\":\"ATIVO\"}";
        mvc.perform(put("/api/empresas/" + empresa).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(edicao))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/usuarios/" + responsavel).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(edicao))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/empresas/" + empresa))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("João & Filhos 123"));
        mvc.perform(get("/api/usuarios/" + responsavel))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("José D'Ávila"));
    }

    @Test
    void permiteEmojisEmTitulosEDescricoesDasObrigacoes() throws Exception {
        long empresa = empresas.cadastrar("Empresa de teste", SituacaoCadastro.ATIVO).id();
        long responsavel = usuarios.cadastrar("Responsável de teste", SituacaoCadastro.ATIVO, java.util.Set.of(empresa)).id();
        String dados = """
                {"titulo":"Conferir documentos 📋","descricao":"Aguardando retorno ✅",
                 "empresaId":%d,"responsavelId":%d,"dataVencimento":"2026-12-20"}
                """.formatted(empresa, responsavel);
        mvc.perform(post("/api/obrigacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(dados))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Conferir documentos 📋"))
                .andExpect(jsonPath("$.descricao").value("Aguardando retorno ✅"));
    }

    @Test
    void permiteSenhasComAcentosNumerosESimbolosComuns() throws Exception {
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"conta.sem.emoji","senha":"Senha á 123!#*","perfil":"FUNCIONARIO"}
                                """))
                .andExpect(status().isCreated());
    }
}
