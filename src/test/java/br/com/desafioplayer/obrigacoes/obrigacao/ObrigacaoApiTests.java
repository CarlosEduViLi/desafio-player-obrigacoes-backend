package br.com.desafioplayer.obrigacoes.obrigacao;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.ATIVO;
import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.INATIVO;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMINISTRADOR")
class ObrigacaoApiTests {

    private static final String OBRIGACOES = "/api/obrigacoes";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaService empresas;

    @Autowired
    private UsuarioService usuarios;

    private long empresaId;
    private long responsavelId;

    @BeforeEach
    void prepararVinculosAtivos() {
        empresaId = empresas.cadastrar("Empresa da obrigação", ATIVO).id();
        responsavelId = usuarios.cadastrar("Responsável da obrigação", ATIVO, java.util.Set.of(empresaId)).id();
    }

    @Test
    void cadastraPendenteEditaOsDadosEConsultaPeloIdEPelaLista() throws Exception {
        String endereco = cadastrarPendente();

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dados("Título atualizado", empresaId, responsavelId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        mvc.perform(get(endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Título atualizado"))
                .andExpect(jsonPath("$.empresaId").value(empresaId))
                .andExpect(jsonPath("$.responsavelId").value(responsavelId));

        mvc.perform(get(OBRIGACOES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.titulo == 'Título atualizado')]").isNotEmpty());
    }

    @Test
    void proibeSaltarRetrocederRepetirEReabrirStatus() throws Exception {
        String endereco = cadastrarPendente();

        alterarStatus(endereco, "CONCLUIDA").andExpect(status().isConflict());
        alterarStatus(endereco, "EM_ANDAMENTO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
        alterarStatus(endereco, "PENDENTE").andExpect(status().isConflict());
        alterarStatus(endereco, "EM_ANDAMENTO").andExpect(status().isConflict());
        alterarStatus(endereco, "CONCLUIDA")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
        alterarStatus(endereco, "EM_ANDAMENTO").andExpect(status().isConflict());
        alterarStatus(endereco, "CONCLUIDA").andExpect(status().isConflict());

        mvc.perform(get(endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
    }

    @Test
    void rejeitaEmpresaEResponsavelInativosNoCadastroENaTrocaDeVinculo() throws Exception {
        String endereco = cadastrarPendente();
        long empresaInativa = empresas.cadastrar("Empresa inativa", INATIVO).id();
        long responsavelInativo = usuarios.cadastrar("Responsável inativo", INATIVO, java.util.Set.of(empresaId)).id();

        cadastrarComVinculos(empresaInativa, responsavelId).andExpect(status().isConflict());
        cadastrarComVinculos(empresaId, responsavelInativo).andExpect(status().isConflict());

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dados("Tentativa", empresaInativa, responsavelId)))
                .andExpect(status().isConflict());
        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dados("Tentativa", empresaId, responsavelInativo)))
                .andExpect(status().isConflict());
    }

    @Test
    void preservaVinculoInativoExistenteEValidaSomenteOVinculoQueMuda() throws Exception {
        String endereco = cadastrarPendente();
        empresas.editar(empresaId, "Empresa inativada", INATIVO);
        usuarios.editar(responsavelId, "Responsável inativado", INATIVO);

        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dados("Título com histórico", empresaId, responsavelId)))
                .andExpect(status().isOk());

        mvc.perform(get(endereco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empresaId").value(empresaId))
                .andExpect(jsonPath("$.responsavelId").value(responsavelId));

        long novoResponsavel = usuarios.cadastrar("Novo responsável", ATIVO, java.util.Set.of(empresaId)).id();
        mvc.perform(put(endereco)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dados("Responsável substituído", empresaId, novoResponsavel)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empresaId").value(empresaId))
                .andExpect(jsonPath("$.responsavelId").value(novoResponsavel));
    }

    @Test
    void retornaErrosParaVinculoInexistenteEIdsAusentes() throws Exception {
        cadastrarComVinculos(Long.MAX_VALUE, responsavelId).andExpect(status().isNotFound());
        cadastrarComVinculos(empresaId, Long.MAX_VALUE).andExpect(status().isNotFound());

        mvc.perform(post(OBRIGACOES)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Obrigação sem vínculos"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.empresaId").exists())
                .andExpect(jsonPath("$.campos.responsavelId").exists());
    }

    private String cadastrarPendente() throws Exception {
        return cadastrarComVinculos(empresaId, responsavelId)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn().getResponse().getHeader("Location");
    }

    private ResultActions cadastrarComVinculos(long empresa, long responsavel) throws Exception {
        return mvc.perform(post(OBRIGACOES)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(dados("Obrigação de teste", empresa, responsavel)));
    }

    private ResultActions alterarStatus(String endereco, String destino) throws Exception {
        return mvc.perform(patch(endereco + "/status")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"%s"}
                        """.formatted(destino)));
    }

    private String dados(String titulo, long empresa, long responsavel) {
        return """
                {"titulo":"%s","descricao":"Descrição de teste","empresaId":%d,"responsavelId":%d}
                """.formatted(titulo, empresa, responsavel);
    }
}
