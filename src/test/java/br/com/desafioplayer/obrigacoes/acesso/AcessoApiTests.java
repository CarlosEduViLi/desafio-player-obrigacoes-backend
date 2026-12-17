package br.com.desafioplayer.obrigacoes.acesso;

import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.ATIVO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoDados;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoService;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AcessoApiTests {

    private static final String LOGIN = "funcionario-teste";
    private static final String SENHA = "Senha de integração 123";
    private static final String FUNCIONARIOS = "/api/acessos/funcionarios";
    private static final String OBRIGACOES = "/api/obrigacoes";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaService empresas;

    @Autowired
    private UsuarioService usuarios;

    @Autowired
    private ObrigacaoService obrigacoes;

    @Autowired
    private ContaRepository contas;

    @Autowired
    private PasswordEncoder senhas;

    private long empresaA;
    private long empresaB;
    private long responsavel;
    private long obrigacaoA;
    private long obrigacaoB;

    @BeforeEach
    void prepararEmpresasEObrigacoes() {
        var administrador = UsernamePasswordAuthenticationToken.authenticated(
                "administrador-teste", null, AuthorityUtils.createAuthorityList("ROLE_ADMINISTRADOR"));
        empresaA = empresas.cadastrar("Empresa A de teste", ATIVO).id();
        empresaB = empresas.cadastrar("Empresa B de teste", ATIVO).id();
        responsavel = usuarios.cadastrar("Responsável de teste de acesso", ATIVO, java.util.Set.of(empresaA, empresaB)).id();
        obrigacaoA = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação A", null, empresaA, responsavel, java.time.LocalDate.of(2026, 12, 20)), administrador).id();
        obrigacaoB = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação B", null, empresaB, responsavel, java.time.LocalDate.of(2026, 12, 20)), administrador).id();
    }

    @Test
    void exigeLoginECsrfELiberacaoDeEmpresa() throws Exception {
        mvc.perform(get(OBRIGACOES)).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());

        criarFuncionario();
        ContaRepository.Credencial credencial = contas.buscarCredencial(LOGIN).orElseThrow();
        assertThat(credencial.senhaHash()).isNotEqualTo(SENHA);
        assertThat(senhas.matches(SENHA, credencial.senhaHash())).isTrue();

        mvc.perform(post("/api/sessao/login")
                        .param("username", LOGIN)
                        .param("password", SENHA))
                .andExpect(status().isForbidden());

        MockHttpSession sessao = entrar();

        mvc.perform(get("/api/sessao").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("FUNCIONARIO"));
        mvc.perform(get("/api/empresas").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(empresaA));
        mvc.perform(get(OBRIGACOES).session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(obrigacaoA));
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoA).session(sessao))
                .andExpect(status().isOk());
        mvc.perform(get("/api/empresas/" + empresaB).session(sessao))
                .andExpect(status().isNotFound());
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoB).session(sessao))
                .andExpect(status().isNotFound());
    }

    @Test
    void permissaoValeParaEdicaoStatusTransferenciaERevogacaoNaMesmaSessao() throws Exception {
        cadastrar(LOGIN, "GESTOR_EMPRESA");
        long funcionarioId = contas.buscarCredencial(LOGIN).orElseThrow().id();
        contas.substituirEmpresas(funcionarioId, java.util.Set.of(empresaA));
        MockHttpSession sessao = entrar();

        mvc.perform(put(OBRIGACOES + "/" + obrigacaoA)
                        .session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(dadosObrigacao(empresaA)))
                .andExpect(status().isOk());
        mvc.perform(put(OBRIGACOES + "/" + obrigacaoB)
                        .session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(dadosObrigacao(empresaA)))
                .andExpect(status().isNotFound());
        mvc.perform(put(OBRIGACOES + "/" + obrigacaoA)
                        .session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(dadosObrigacao(empresaB)))
                .andExpect(status().isNotFound());
        mvc.perform(post(OBRIGACOES)
                        .session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(dadosObrigacao(empresaB)))
                .andExpect(status().isNotFound());
        mvc.perform(patch(OBRIGACOES + "/" + obrigacaoB + "/status")
                        .session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"EM_ANDAMENTO"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(get(FUNCIONARIOS).session(sessao)).andExpect(status().isForbidden());

        mvc.perform(put("/api/acessos/contas/" + funcionarioId + "/empresas")
                        .with(user("administrador-teste").roles("ADMINISTRADOR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"empresaIds":[]}
                                """))
                .andExpect(status().isNoContent());

        mvc.perform(get(OBRIGACOES).session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoA).session(sessao))
                .andExpect(status().isNotFound());
    }

    @Test
    void cadastroImediatoPreservaEscopoERevogacaoComSessaoAberta() throws Exception {
        String registro = dadosCadastro("inscricao-teste", "FUNCIONARIO");
        mvc.perform(post("/api/sessao/cadastro").contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(dadosCadastro("admin-publico", "ADMINISTRADOR")))
                .andExpect(status().isBadRequest());
        cadastrar("inscricao-teste", "FUNCIONARIO");
        MockHttpSession sessao = entrar("inscricao-teste");
        mvc.perform(get("/api/sessao").session(sessao)).andExpect(jsonPath("$.empresaIds").isEmpty());
        mvc.perform(get("/api/empresas").session(sessao)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/usuarios").session(sessao)).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/" + responsavel).session(sessao)).andExpect(status().isForbidden());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoA).session(sessao)).andExpect(status().isNotFound());

        var admin = user("administrador-teste").roles("ADMINISTRADOR");
        mvc.perform(post("/api/acessos/convites").session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosConvite(empresaA, "FUNCIONARIO")))
                .andExpect(status().isForbidden());
        String codigo = convite(empresaA, "FUNCIONARIO");
        mvc.perform(resgatar(sessao, codigo)).andExpect(status().isNoContent());
        mvc.perform(resgatar(sessao, codigo)).andExpect(status().isNotFound());
        long contaPublica = contas.buscarCredencial("inscricao-teste").orElseThrow().id();
        mvc.perform(put("/api/acessos/contas/" + contaPublica + "/responsavel").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"responsavelId\":" + responsavel + "}"))
                .andExpect(status().isNoContent());
        sessao = entrar("inscricao-teste");
        contas.substituirEmpresas(contaPublica, java.util.Set.of(empresaA));
        mvc.perform(get("/api/sessao").session(sessao)).andExpect(jsonPath("$.empresaIds[0]").value(empresaA));
        mvc.perform(get("/api/usuarios").session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoA).session(sessao)).andExpect(status().isOk());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoB).session(sessao)).andExpect(status().isNotFound());

        long id = contas.buscarCredencial("inscricao-teste").orElseThrow().id();
        mvc.perform(put("/api/acessos/contas/" + id + "/empresas").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"empresaIds\":[]}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoA).session(sessao)).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios").session(sessao)).andExpect(status().isForbidden());
    }

    @Test
    void conviteRespeitaPerfilEGestorGerenciaVariasEmpresas() throws Exception {
        cadastrar("gestor-teste", "GESTOR_EMPRESA");
        cadastrar("funcionario-teste-convite", "FUNCIONARIO");
        MockHttpSession gestor = entrar("gestor-teste");
        MockHttpSession funcionario = entrar("funcionario-teste-convite");
        String codigoA = convite(empresaA, "GESTOR_EMPRESA");
        mvc.perform(resgatar(funcionario, codigoA)).andExpect(status().isForbidden());
        mvc.perform(resgatar(gestor, codigoA)).andExpect(status().isNoContent());
        mvc.perform(resgatar(gestor, convite(empresaB, "GESTOR_EMPRESA"))).andExpect(status().isNoContent());
        mvc.perform(get("/api/empresas").session(gestor))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(empresaA));
        mvc.perform(get("/api/empresas/" + empresaB).session(gestor)).andExpect(status().isOk());
        mvc.perform(get("/api/obrigacoes/" + obrigacaoA).session(gestor)).andExpect(status().isOk());
        mvc.perform(put("/api/obrigacoes/" + obrigacaoA).session(gestor).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosObrigacao(empresaA)))
                .andExpect(status().isOk());
    }

    @Test
    void administradorCriaContaEInativacaoInvalidaSessaoAposReativar() throws Exception {
        var admin = user("administrador-teste").roles("ADMINISTRADOR");
        mvc.perform(post("/api/acessos/contas").with(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosCadastro("gestor-inativado", "GESTOR_EMPRESA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativa").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist());
        MockHttpSession antiga = entrar("gestor-inativado");
        var id = contas.buscarCredencial("gestor-inativado").orElseThrow().id();
        String situacao = "/api/acessos/contas/" + id + "/situacao";
        mvc.perform(put(situacao).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativa\":false}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/sessao/login").with(csrf()).param("username", "gestor-inativado").param("password", SENHA))
                .andExpect(status().isUnauthorized());
        mvc.perform(put(situacao).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativa\":true}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/sessao").session(antiga)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/sessao").session(entrar("gestor-inativado"))).andExpect(status().isOk());
    }

    private void cadastrar(String login, String perfil) throws Exception {
        mvc.perform(post("/api/sessao/cadastro").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosCadastro(login, perfil)))
                .andExpect(status().isCreated());
    }

    private String convite(long empresa, String perfil) throws Exception {
        String resposta = mvc.perform(post("/api/acessos/convites")
                        .with(user("administrador-teste").roles("ADMINISTRADOR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosConvite(empresa, perfil)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.codigo");
    }

    private MockHttpServletRequestBuilder resgatar(
            MockHttpSession sessao, String codigo) {
        return post("/api/sessao/convite").session(sessao).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"%s\"}".formatted(codigo));
    }

    private String dadosConvite(long empresa, String perfil) {
        return "{\"empresaId\":%d,\"perfil\":\"%s\"}".formatted(empresa, perfil);
    }

    private String dadosCadastro(String login, String perfil) {
        return "{\"login\":\"%s\",\"senha\":\"%s\",\"perfil\":\"%s\"}".formatted(login, SENHA, perfil);
    }

    private long criarFuncionario() throws Exception {
        String resposta = mvc.perform(post(FUNCIONARIOS)
                        .with(user("administrador-teste").roles("ADMINISTRADOR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"%s","empresaIds":[%d]}
                                """.formatted(LOGIN, SENHA, empresaA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");
        contas.vincularResponsavel(id.longValue(), responsavel);
        return id.longValue();
    }

    private MockHttpSession entrar() throws Exception {
        return entrar(LOGIN);
    }

    private MockHttpSession entrar(String login) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/sessao/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", login)
                        .param("password", SENHA))
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession(false);
    }

    private String dadosObrigacao(long empresaId) {
        return """
                {"titulo":"Título editado","empresaId":%d,"responsavelId":%d,"dataVencimento":"2026-12-20"}
                """.formatted(empresaId, responsavel);
    }
}
