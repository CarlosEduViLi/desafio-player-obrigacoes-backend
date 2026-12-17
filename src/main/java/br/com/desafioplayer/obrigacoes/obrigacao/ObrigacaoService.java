package br.com.desafioplayer.obrigacoes.obrigacao;

import br.com.desafioplayer.obrigacoes.acesso.AcessoEmpresas;
import br.com.desafioplayer.obrigacoes.empresa.EmpresaService;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;
import br.com.desafioplayer.obrigacoes.usuario.UsuarioService;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ObrigacaoService {

    private final ObrigacaoRepository repositorio;
    private final EmpresaService empresas;
    private final UsuarioService usuarios;
    private final AcessoEmpresas acessos;

    ObrigacaoService(ObrigacaoRepository repositorio, EmpresaService empresas, UsuarioService usuarios, AcessoEmpresas acessos) {
        this.repositorio = repositorio;
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.acessos = acessos;
    }

    public List<ObrigacaoResposta> listar(Authentication autenticacao) {
        Sort ordenacao = Sort.by("id");
        if (acessos.administrador(autenticacao)) {
            return repositorio.findAll(ordenacao).stream().map(ObrigacaoResposta::de).toList();
        }
        List<Long> empresasAutorizadas = acessos.listarEmpresas(autenticacao);
        if (acessos.responsavel(autenticacao)) {
            Long responsavelId = acessos.responsavelId(autenticacao);
            return responsavelId == null || empresasAutorizadas.isEmpty() ? List.of()
                    : repositorio.findAllByEmpresaIdInAndResponsavelId(empresasAutorizadas, responsavelId, ordenacao)
                            .stream().map(ObrigacaoResposta::de).toList();
        }
        return empresasAutorizadas.isEmpty() ? List.of()
                : repositorio.findAllByEmpresaIdIn(empresasAutorizadas, ordenacao).stream().map(ObrigacaoResposta::de).toList();
    }

    public ObrigacaoResposta consultar(long id, Authentication autenticacao) {
        Obrigacao obrigacao = repositorio.findById(id).orElseThrow(() -> naoEncontrada(id));
        verificarAcessoObrigacao(obrigacao, autenticacao);
        return ObrigacaoResposta.de(obrigacao);
    }

    @Transactional
    public ObrigacaoResposta cadastrar(ObrigacaoDados dados, Authentication autenticacao) {
        verificarAcessoEmpresa(dados.empresaId(), autenticacao);
        empresas.validarParaAtribuicao(dados.empresaId());
        usuarios.validarParaAtribuicao(dados.responsavelId(), dados.empresaId());
        if (dados.dataVencimento() == null) {
            throw new DadosInvalidosException("Informe a data de vencimento.");
        }
        Obrigacao obrigacao = new Obrigacao(dados.titulo(), dados.descricao(), dados.empresaId(), dados.responsavelId(), dados.dataVencimento());
        return ObrigacaoResposta.de(repositorio.save(obrigacao));
    }

    @Transactional
    public ObrigacaoResposta editar(long id, ObrigacaoDados dados, Authentication autenticacao) {
        Obrigacao obrigacao = buscarParaEdicao(id, autenticacao);

        if (obrigacao.getEmpresaId() != dados.empresaId()) {
            verificarAcessoEmpresa(dados.empresaId(), autenticacao);
            empresas.validarParaAtribuicao(dados.empresaId());
        }
        if (obrigacao.getResponsavelId() != dados.responsavelId() || obrigacao.getEmpresaId() != dados.empresaId()) {
            usuarios.validarParaAtribuicao(dados.responsavelId(), dados.empresaId());
        }

        obrigacao.atualizar(dados.titulo(), dados.descricao(), dados.empresaId(), dados.responsavelId(),
                dados.dataVencimento() == null ? obrigacao.getDataVencimento() : dados.dataVencimento());
        return ObrigacaoResposta.de(obrigacao);
    }

    @Transactional
    public ObrigacaoResposta alterarStatus(long id, StatusObrigacao status, Authentication autenticacao) {
        Obrigacao obrigacao = buscarParaEdicao(id, autenticacao);
        obrigacao.alterarStatus(status);
        return ObrigacaoResposta.de(obrigacao);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void validarAcessoParaAnexo(long id, Authentication autenticacao) {
        buscarParaEdicao(id, autenticacao);
    }

    private Obrigacao buscarParaEdicao(long id, Authentication autenticacao) {
        Obrigacao obrigacao = repositorio.buscarParaEdicao(id).orElseThrow(() -> naoEncontrada(id));
        verificarAcessoObrigacao(obrigacao, autenticacao);
        return obrigacao;
    }

    private void verificarAcessoObrigacao(Obrigacao obrigacao, Authentication autenticacao) {
        if (!acessos.podeAcessar(autenticacao, obrigacao.getEmpresaId())
                || (acessos.responsavel(autenticacao)
                    && !Long.valueOf(obrigacao.getResponsavelId()).equals(acessos.responsavelId(autenticacao)))) {
            throw naoEncontrada(obrigacao.getId());
        }
    }

    private void verificarAcessoEmpresa(long empresaId, Authentication autenticacao) {
        if (!acessos.podeAcessar(autenticacao, empresaId)) {
            throw new RecursoNaoEncontradoException("Empresa %d não encontrada.".formatted(empresaId));
        }
    }

    private RecursoNaoEncontradoException naoEncontrada(long id) {
        return new RecursoNaoEncontradoException("Obrigação %d não encontrada.".formatted(id));
    }
}
