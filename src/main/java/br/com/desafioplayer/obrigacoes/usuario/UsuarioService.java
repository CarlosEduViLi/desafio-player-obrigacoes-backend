package br.com.desafioplayer.obrigacoes.usuario;

import br.com.desafioplayer.obrigacoes.acesso.AcessoEmpresas;
import br.com.desafioplayer.obrigacoes.acesso.ContaService;
import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.validacao.ValidacaoTexto;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository repositorio;
    private final UsuarioVinculos vinculos;
    private final AcessoEmpresas acessos;
    private final EmpresaService empresas;
    private final ContaService contas;

    UsuarioService(UsuarioRepository repositorio, UsuarioVinculos vinculos, AcessoEmpresas acessos,
            EmpresaService empresas, ContaService contas) {
        this.repositorio = repositorio;
        this.vinculos = vinculos;
        this.acessos = acessos;
        this.empresas = empresas;
        this.contas = contas;
    }

    public List<UsuarioResposta> listar(Authentication autenticacao) {
        acessos.exigirVinculoParaConsultarResponsaveis(autenticacao);
        return repositorio.findAll(Sort.by("id")).stream()
                .filter(usuario -> podeConsultar(usuario.getId(), autenticacao))
                .map(usuario -> resposta(usuario, autenticacao)).toList();
    }

    public UsuarioResposta consultar(long id, Authentication autenticacao) {
        acessos.exigirVinculoParaConsultarResponsaveis(autenticacao);
        if (!podeConsultar(id, autenticacao)) throw naoEncontrado();
        return resposta(buscarUsuario(id), autenticacao);
    }

    @Transactional
    public UsuarioResposta salvar(Long id, String nome, SituacaoCadastro situacao, Set<Long> empresaIds,
            String login, String senha, Authentication autenticacao) {
        Usuario usuario = id == null ? null : repositorio.buscarParaEdicao(id).orElseThrow(this::naoEncontrado);
        if (id != null && !podeEditar(id, autenticacao)) throw naoEncontrado();
        Set<Long> anteriores = id == null ? Set.of() : Set.copyOf(vinculos.empresas(id));
        Set<Long> novas = empresaIds == null ? anteriores : empresaIds;
        if (novas.isEmpty() && !acessos.administrador(autenticacao)) {
            throw new DadosInvalidosException("Selecione uma empresa para o responsável.");
        }
        for (long empresaId : novas) {
            if (!acessos.podeAcessar(autenticacao, empresaId)) throw naoEncontrado();
            if (!anteriores.contains(empresaId)) empresas.validarParaAtribuicao(empresaId);
        }
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de responsável sem emojis.");
        if (usuario == null) {
            usuario = repositorio.saveAndFlush(new Usuario(nome, situacao == null ? SituacaoCadastro.INATIVO : situacao));
        } else {
            usuario.atualizar(nome, situacao);
        }
        vinculos.substituir(usuario.getId(), novas);
        if (login != null || senha != null) {
            if (login == null || senha == null) throw new DadosInvalidosException("Informe o login e a senha para criar o acesso.");
            if (vinculos.login(usuario.getId()) != null) throw new ConflitoDeNegocioException("Este responsável já possui acesso.");
            contas.criarContaResponsavel(usuario.getId(), login, senha);
        }
        return resposta(usuario, autenticacao);
    }

    // Operações internas usadas na preparação de dados e testes, sem exposição HTTP.
    @Transactional
    public UsuarioResposta cadastrar(String nome, SituacaoCadastro situacao) {
        return cadastrar(nome, situacao, Set.of());
    }

    @Transactional
    public UsuarioResposta cadastrar(String nome, SituacaoCadastro situacao, Set<Long> empresas) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de responsável sem emojis.");
        Usuario usuario = repositorio.saveAndFlush(new Usuario(nome, situacao == null ? SituacaoCadastro.INATIVO : situacao));
        vinculos.substituir(usuario.getId(), empresas);
        return new UsuarioResposta(usuario.getId(), usuario.getNome(), usuario.getSituacao(), List.copyOf(empresas), null, true);
    }

    @Transactional
    public UsuarioResposta editar(long id, String nome, SituacaoCadastro situacao) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de responsável sem emojis.");
        Usuario usuario = buscarUsuario(id);
        usuario.atualizar(nome, situacao);
        repositorio.flush();
        return new UsuarioResposta(id, usuario.getNome(), usuario.getSituacao(), vinculos.empresas(id), vinculos.login(id), true);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void validarParaAtribuicao(long id, long empresaId) {
        Usuario usuario = repositorio.buscarParaAtribuicao(id).orElseThrow(this::naoEncontrado);
        if (!vinculos.empresas(id).contains(empresaId)) throw naoEncontrado();
        if (usuario.getSituacao() != SituacaoCadastro.ATIVO) {
            throw new ConflitoDeNegocioException("Selecione um responsável ativo para a obrigação.");
        }
    }

    private boolean podeConsultar(long id, Authentication autenticacao) {
        if (acessos.administrador(autenticacao)) return true;
        if (acessos.responsavel(autenticacao)) return Long.valueOf(id).equals(acessos.responsavelId(autenticacao));
        return vinculos.empresas(id).stream().anyMatch(empresa -> acessos.podeAcessar(autenticacao, empresa));
    }

    private boolean podeEditar(long id, Authentication autenticacao) {
        if (acessos.administrador(autenticacao)) return true;
        var empresas = vinculos.empresas(id);
        return !acessos.responsavel(autenticacao) && !empresas.isEmpty()
                && empresas.stream().allMatch(empresa -> acessos.podeAcessar(autenticacao, empresa));
    }

    private UsuarioResposta resposta(Usuario usuario, Authentication autenticacao) {
        var empresas = vinculos.empresas(usuario.getId()).stream()
                .filter(empresa -> acessos.podeAcessar(autenticacao, empresa)).toList();
        return new UsuarioResposta(usuario.getId(), usuario.getNome(), usuario.getSituacao(), empresas,
                vinculos.login(usuario.getId()), podeEditar(usuario.getId(), autenticacao));
    }

    private Usuario buscarUsuario(long id) {
        return repositorio.findById(id).orElseThrow(this::naoEncontrado);
    }

    private RecursoNaoEncontradoException naoEncontrado() {
        return new RecursoNaoEncontradoException("Responsável não encontrado nas empresas autorizadas.");
    }
}
