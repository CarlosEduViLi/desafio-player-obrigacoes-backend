package br.com.desafioplayer.obrigacoes.acesso;

import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.ATIVO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
        responsavel = usuarios.cadastrar("Responsável de teste de acesso", ATIVO).id();
        obrigacaoA = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação A", null, empresaA, responsavel), administrador).id();
        obrigacaoB = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação B", null, empresaB, responsavel), administrador).id();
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
        long funcionarioId = criarFuncionario();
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

        mvc.perform(put(FUNCIONARIOS + "/" + funcionarioId + "/empresas")
                        .with(user("administrador-teste").roles("ADMINISTRADOR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"empresaIds":[]}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get(OBRIGACOES).session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoA).session(sessao))
                .andExpect(status().isNotFound());
    }

    @Test
    void cadastroPublicoExigeAprovacaoEIsolaGestorNaEmpresaAutorizada() throws Exception {
        String login = "gestor-teste";
        String cadastro = """
                {"login":"%s","senha":"%s","perfil":"GESTOR_EMPRESA","empresaInformada":"Empresa A"}
                """.formatted(login, SENHA);
        mvc.perform(post("/api/sessao/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastro))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro.replace("GESTOR_EMPRESA", "ADMINISTRADOR")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro))
                .andExpect(status().isAccepted());
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro.replace(SENHA, "Outra senha de teste segura")))
                .andExpect(status().isAccepted());
        assertThat(contas.buscarCredencial(login)).isEmpty();
        mvc.perform(post("/api/sessao/login").with(csrf()).param("username", login).param("password", SENHA))
                .andExpect(status().isUnauthorized());

        String solicitacoes = "/api/acessos/solicitacoes";
        var admin = user("administrador-teste").roles("ADMINISTRADOR");
        String pendentes = mvc.perform(get(solicitacoes).with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].empresaInformada").value("Empresa A"))
                .andExpect(jsonPath("$[0].senhaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(pendentes, "$[0].id");
        String aprovacao = solicitacoes + "/" + id + "/aprovar";
        long inativa = empresas.cadastrar("Empresa inativa para aprovação", null).id();
        mvc.perform(put(aprovacao).with(user("funcionario-teste").roles("FUNCIONARIO")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"empresaIds\":[%d]}".formatted(empresaA)))
                .andExpect(status().isForbidden());
        mvc.perform(put(aprovacao).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaIds\":[%d,%d]}".formatted(empresaA, empresaB)))
                .andExpect(status().isBadRequest());
        mvc.perform(put(aprovacao).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaIds\":[%d]}".formatted(inativa)))
                .andExpect(status().isConflict());
        mvc.perform(put(aprovacao).with(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"empresaIds\":[%d]}".formatted(empresaA)))
                .andExpect(status().isNoContent());
        mvc.perform(get(solicitacoes).with(admin)).andExpect(jsonPath("$.length()").value(0));

        MockHttpSession sessao = entrar(login);
        mvc.perform(get("/api/sessao").session(sessao)).andExpect(jsonPath("$.perfil").value("GESTOR_EMPRESA"));
        mvc.perform(get("/api/empresas").session(sessao))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(empresaA));
        mvc.perform(get("/api/empresas/" + empresaB).session(sessao)).andExpect(status().isNotFound());
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoA).session(sessao)).andExpect(status().isOk());
        mvc.perform(get(OBRIGACOES + "/" + obrigacaoB).session(sessao)).andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios").session(sessao)).andExpect(status().isForbidden());
        mvc.perform(put(OBRIGACOES + "/" + obrigacaoA).session(sessao).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(dadosObrigacao(empresaA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void funcionarioPodeSolicitarAcessoEAdministradorPodeRecusar() throws Exception {
        String login = "funcionario-para-recusar";
        mvc.perform(post("/api/sessao/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"%s","perfil":"FUNCIONARIO"}
                                """.formatted(login, SENHA)))
                .andExpect(status().isAccepted());
        String caminho = "/api/acessos/solicitacoes";
        var admin = user("administrador-teste").roles("ADMINISTRADOR");
        String resposta = mvc.perform(get(caminho).with(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].perfil").value("FUNCIONARIO"))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$[0].id");
        mvc.perform(delete(caminho + "/" + id).with(admin).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(caminho).with(admin)).andExpect(jsonPath("$.length()").value(0));
        assertThat(contas.buscarCredencial(login)).isEmpty();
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
                {"titulo":"Título editado","empresaId":%d,"responsavelId":%d}
                """.formatted(empresaId, responsavel);
    }
}
