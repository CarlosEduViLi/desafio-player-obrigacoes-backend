package br.com.desafioplayer.obrigacoes.anexo;

import static br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro.ATIVO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoDados;
import br.com.desafioplayer.obrigacoes.obrigacao.ObrigacaoService;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.anexos.diretorio=${java.io.tmpdir}/obrigacoes-testes-anexos")
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMINISTRADOR")
class AnexoApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EmpresaService empresas;

    @Autowired
    private UsuarioService usuarios;

    @Autowired
    private ObrigacaoService obrigacoes;

    @Autowired
    private JdbcClient banco;

    @Value("${app.anexos.diretorio}")
    private Path diretorio;

    private long empresaA;
    private long responsavelId;
    private long obrigacaoA;
    private long obrigacaoB;
    private String chaveParaVerificarAposRollback;

    @BeforeEach
    void prepararObrigacoes() {
        var administrador = UsernamePasswordAuthenticationToken.authenticated(
                "admin-teste", null, AuthorityUtils.createAuthorityList("ROLE_ADMINISTRADOR"));
        empresaA = empresas.cadastrar("Empresa A de anexos", ATIVO).id();
        long empresaB = empresas.cadastrar("Empresa B de anexos", ATIVO).id();
        responsavelId = usuarios.cadastrar("Responsável de anexos", ATIVO, java.util.Set.of(empresaA, empresaB)).id();
        obrigacaoA = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação A", null, empresaA, responsavelId, java.time.LocalDate.of(2026, 12, 20)), administrador).id();
        obrigacaoB = obrigacoes.cadastrar(new ObrigacaoDados("Obrigação B", null, empresaB, responsavelId, java.time.LocalDate.of(2026, 12, 20)), administrador).id();
    }

    @Test
    void permiteVariosArquivosEPreservaNomeEConteudoNoDownload() throws Exception {
        byte[] texto = "Documento do mês".getBytes(StandardCharsets.UTF_8);
        String primeiro = enviar(obrigacaoA, "relatório.txt", texto);
        String segundo = enviar(obrigacaoA, "recibo.txt", new byte[] {4, 8, 12});

        mvc.perform(get(rotaAnexos(obrigacaoA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nomeOriginal").value("relatório.txt"))
                .andExpect(jsonPath("$[0].chaveArmazenamento").doesNotExist());

        mvc.perform(get(primeiro))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(texto))
                .andExpect(resultado -> {
                    String header = resultado.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION);
                    ContentDisposition disposicao = ContentDisposition.parse(header);
                    assertThat(disposicao.getType()).isEqualTo("attachment");
                    assertThat(disposicao.getFilename()).isEqualTo("relatório.txt");
                });

        mvc.perform(get(segundo))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[] {4, 8, 12}));

        long id = Long.parseLong(primeiro.substring(primeiro.lastIndexOf('/') + 1));
        chaveParaVerificarAposRollback = banco.sql("SELECT chave_armazenamento FROM anexos WHERE id = :id")
                .param("id", id).query(String.class).single();
        assertThat(diretorio.resolve(chaveParaVerificarAposRollback)).exists();
    }

    @AfterTransaction
    void limpaOArquivoQuandoATransacaoForRevertida() {
        if (chaveParaVerificarAposRollback != null) {
            assertThat(diretorio.resolve(chaveParaVerificarAposRollback)).doesNotExist();
        }
    }

    @Test
    void rejeitaArquivoVazioEAcessoPelaObrigacaoErrada() throws Exception {
        String endereco = enviar(obrigacaoA, "recibo.txt", new byte[] {1, 2, 3});
        String id = endereco.substring(endereco.lastIndexOf('/') + 1);
        mvc.perform(get(rotaAnexos(obrigacaoB) + "/" + id)).andExpect(status().isNotFound());

        mvc.perform(multipart(rotaAnexos(obrigacaoB)).file(arquivo("vazio.txt", new byte[0])).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(get(rotaAnexos(obrigacaoB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void funcionarioAcessaAnexosDaEmpresaAutorizada() throws Exception {
        String enderecoEmpresaB = enviar(obrigacaoB, "outro.txt", new byte[] {3, 5, 8});
        mvc.perform(post("/api/acessos/funcionarios").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"teste.anexos","senha":"Senha de teste 123","empresaIds":[%d]}
                                """.formatted(empresaA)))
                .andExpect(status().isCreated());

        long contaId = banco.sql("SELECT id FROM contas_acesso WHERE login = 'teste.anexos'").query(Long.class).single();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/acessos/contas/" + contaId + "/responsavel")
                        .with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"responsavelId\":" + responsavelId + "}"))
                .andExpect(status().isNoContent());
        var funcionario = user("teste.anexos").roles("FUNCIONARIO");
        banco.sql("DELETE FROM contas_empresas WHERE conta_id = :id AND empresa_id <> :empresa")
                .param("id", contaId).param("empresa", empresaA).update();
        mvc.perform(multipart(rotaAnexos(obrigacaoA)).file(arquivo("permitido.txt", new byte[] {5}))
                        .with(funcionario).with(csrf()))
                .andExpect(status().isCreated());
        mvc.perform(get(rotaAnexos(obrigacaoA)).with(funcionario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(rotaAnexos(obrigacaoB)).with(funcionario))
                .andExpect(status().isNotFound());
        mvc.perform(get(enderecoEmpresaB).with(funcionario))
                .andExpect(status().isNotFound());
        mvc.perform(multipart(rotaAnexos(obrigacaoB)).file(arquivo("bloqueado.txt", new byte[] {5}))
                        .with(funcionario).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejeitaNomeDeArquivoComEmojiAntesDeGravarOAnexo() throws Exception {
        for (String nome : new String[]{"documento😀.pdf", "recibo🇧🇷.txt", "nota1️⃣.txt"}) {
            mvc.perform(multipart(rotaAnexos(obrigacaoA)).file(arquivo(nome, new byte[]{1})).with(csrf()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Renomeie o arquivo e remova os emojis antes de enviar."));
        }
        mvc.perform(get(rotaAnexos(obrigacaoA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private String enviar(long obrigacaoId, String nome, byte[] conteudo) throws Exception {
        return mvc.perform(multipart(rotaAnexos(obrigacaoId)).file(arquivo(nome, conteudo)).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
    }

    private MockMultipartFile arquivo(String nome, byte[] conteudo) {
        return new MockMultipartFile("arquivo", nome, MediaType.TEXT_PLAIN_VALUE, conteudo);
    }

    private String rotaAnexos(long obrigacaoId) {
        return "/api/obrigacoes/" + obrigacaoId + "/anexos";
    }
}
