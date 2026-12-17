package br.com.desafioplayer.obrigacoes.acesso;

import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.ATIVO;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoDados;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoService;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import com.jayway.jsonpath.JsonPath;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.anexos.diretorio=${java.io.tmpdir}/obrigacoes-testes-gestao")
@AutoConfigureMockMvc
@Transactional
class PermissoesGestaoApiTests {
    @Autowired MockMvc mvc;
    @Autowired EmpresaService empresas;
    @Autowired UsuarioService usuarios;
    @Autowired ObrigacaoService obrigacoes;
    @Autowired ContaService contas;
    private long empresaA, empresaB, responsavelA, responsavelB, outroA, obrigacaoA, obrigacaoB, obrigacaoOutroA;
    private final UserRequestPostProcessor gestor = user("gestor.escopo").roles("GESTOR_EMPRESA");
    private final UserRequestPostProcessor responsavel = user("responsavel.escopo").roles("FUNCIONARIO");
    private final UserRequestPostProcessor admin = user("admin.escopo").roles("ADMINISTRADOR");

    @BeforeEach
    void preparar() {
        empresaA = empresas.cadastrar("Empresa A", ATIVO).id();
        empresaB = empresas.cadastrar("Empresa B", ATIVO).id();
        responsavelA = usuarios.cadastrar("Responsável A", ATIVO, Set.of(empresaA)).id();
        outroA = usuarios.cadastrar("Outro responsável A", ATIVO, Set.of(empresaA)).id();
        responsavelB = usuarios.cadastrar("Responsável B", ATIVO, Set.of(empresaB)).id();
        var gestorCriado = contas.criarConta("gestor.escopo", "SenhaDeTeste123!", PerfilAcesso.GESTOR_EMPRESA);
        contas.alterarVinculos(gestorCriado.id(), Set.of(empresaA));
        contas.criarContaResponsavel(responsavelA, "responsavel.escopo", "SenhaDeTeste123!");
        var autenticacao = UsernamePasswordAuthenticationToken.authenticated("admin.escopo", null,
                AuthorityUtils.createAuthorityList("ROLE_ADMINISTRADOR"));
        obrigacaoA = obrigacoes.cadastrar(new ObrigacaoDados("Minha obrigação", null, empresaA, responsavelA, java.time.LocalDate.of(2026, 12, 20)), autenticacao).id();
        obrigacaoOutroA = obrigacoes.cadastrar(new ObrigacaoDados("Outra pessoa", null, empresaA, outroA, java.time.LocalDate.of(2026, 12, 20)), autenticacao).id();
        obrigacaoB = obrigacoes.cadastrar(new ObrigacaoDados("Outra empresa", null, empresaB, responsavelB, java.time.LocalDate.of(2026, 12, 20)), autenticacao).id();
    }

    @Test
    void administradorListaContasComESemResponsavelAssociado() throws Exception {
        mvc.perform(get("/api/acessos/contas").with(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.login == 'responsavel.escopo' && @.responsavelId == %d)]".formatted(responsavelA)).isNotEmpty())
                .andExpect(jsonPath("$[?(@.login == 'gestor.escopo')]").isNotEmpty());
    }

    @Test
    void gestorCriaResponsavelComLoginEEdicaoRespeitaEmpresa() throws Exception {
        String resposta = mvc.perform(post("/api/usuarios").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Nova pessoa","situacao":"ATIVO","empresaIds":[%d],
                                 "login":"nova.pessoa","senha":"SenhaDeTeste123!"}
                                """.formatted(empresaA)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.login").value("nova.pessoa"))
                .andExpect(jsonPath("$.senha").doesNotExist()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");
        mvc.perform(post("/api/sessao/login").with(csrf()).param("username", "nova.pessoa").param("password", "SenhaDeTeste123!"))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/usuarios/" + id).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Pessoa editada", empresaA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Pessoa editada"));
        mvc.perform(put("/api/usuarios/" + responsavelB).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Tentativa", empresaA))).andExpect(status().isNotFound());
        mvc.perform(post("/api/usuarios").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Tentativa", empresaB))).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios").with(gestor)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/usuarios/" + responsavelB).with(gestor)).andExpect(status().isNotFound());
    }

    @Test
    void gestorGerenciaObrigacoesEEmpresaMasNaoPermissoesAdministrativas() throws Exception {
        String rota = "/api/obrigacoes/" + obrigacaoA;
        mvc.perform(put(rota).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaA, outroA))).andExpect(status().isOk());
        mvc.perform(post("/api/obrigacoes").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaA, responsavelA))).andExpect(status().isCreated());
        for (String estado : new String[]{"EM_ANDAMENTO", "CONCLUIDA"}) {
            mvc.perform(patch(rota + "/status").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + estado + "\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(estado));
        }
        mvc.perform(patch(rota + "/status").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDENTE\"}")).andExpect(status().isConflict());
        mvc.perform(put("/api/empresas/" + empresaA).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Empresa atualizada\",\"situacao\":\"ATIVO\"}")).andExpect(status().isOk());
        mvc.perform(put("/api/empresas/" + empresaB).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Tentativa\",\"situacao\":\"ATIVO\"}")).andExpect(status().isNotFound());
        mvc.perform(post("/api/empresas").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Nova empresa\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/acessos/contas").with(gestor)).andExpect(status().isForbidden());
        mvc.perform(put("/api/acessos/contas/999/empresas").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaIds\":[]}")).andExpect(status().isForbidden());
    }

    @Test
    void naoAtribuiResponsavelDeOutraEmpresaNemAcessaObrigacaoExterna() throws Exception {
        mvc.perform(post("/api/obrigacoes").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaA, responsavelB))).andExpect(status().isNotFound());
        mvc.perform(post("/api/obrigacoes").with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaB, responsavelB))).andExpect(status().isNotFound());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoB).with(gestor)).andExpect(status().isNotFound());
        mvc.perform(multipart("/api/obrigacoes/" + obrigacaoB + "/anexos").file(arquivo()).with(gestor).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void responsavelLeSomenteSuasObrigacoesEEnviaArquivosSemPoderGerenciar() throws Exception {
        mvc.perform(get("/api/obrigacoes").with(responsavel)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(obrigacaoA));
        mvc.perform(get("/api/obrigacoes/" + obrigacaoOutroA).with(responsavel)).andExpect(status().isNotFound());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoB).with(responsavel)).andExpect(status().isNotFound());
        String anexo = mvc.perform(multipart("/api/obrigacoes/" + obrigacaoA + "/anexos")
                        .file(arquivo()).with(responsavel).with(csrf())).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(anexo).with(responsavel)).andExpect(status().isOk()).andExpect(content().bytes(new byte[]{1, 2, 3}));
        mvc.perform(multipart("/api/obrigacoes/" + obrigacaoOutroA + "/anexos").file(arquivo()).with(responsavel).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/obrigacoes").with(responsavel).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaA, responsavelA))).andExpect(status().isForbidden());
        mvc.perform(put("/api/obrigacoes/" + obrigacaoA).with(responsavel).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(obrigacao(empresaA, responsavelA))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/obrigacoes/" + obrigacaoA + "/status").with(responsavel).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"EM_ANDAMENTO\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/usuarios/" + responsavelA).with(responsavel).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Tentativa", empresaA))).andExpect(status().isForbidden());
        usuarios.editar(responsavelA, "Pessoa inativa", br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.INATIVO);
        mvc.perform(get("/api/obrigacoes/" + obrigacaoA).with(responsavel)).andExpect(status().isNotFound());
    }

    @Test
    void gestorNaoEditaCadastroCompartilhadoComEmpresaForaDoEscopo() throws Exception {
        long compartilhado = usuarios.cadastrar("Pessoa compartilhada", ATIVO, Set.of(empresaA, empresaB)).id();
        mvc.perform(get("/api/usuarios/" + compartilhado).with(gestor)).andExpect(status().isOk())
                .andExpect(jsonPath("$.empresaIds.length()").value(1)).andExpect(jsonPath("$.podeEditar").value(false));
        mvc.perform(put("/api/usuarios/" + compartilhado).with(gestor).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Tentativa", empresaA))).andExpect(status().isNotFound());
        mvc.perform(put("/api/usuarios/" + compartilhado).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(pessoa("Alterado pelo administrador", empresaA))).andExpect(status().isOk());
    }

    private String pessoa(String nome, long empresa) {
        return "{\"nome\":\"%s\",\"situacao\":\"ATIVO\",\"empresaIds\":[%d]}".formatted(nome, empresa);
    }

    private String obrigacao(long empresa, long pessoa) {
        return "{\"titulo\":\"Obrigação de teste\",\"empresaId\":%d,\"responsavelId\":%d,\"dataVencimento\":\"2026-12-20\"}".formatted(empresa, pessoa);
    }

    private MockMultipartFile arquivo() {
        return new MockMultipartFile("arquivo", "teste.txt", "text/plain", new byte[]{1, 2, 3});
    }
}
