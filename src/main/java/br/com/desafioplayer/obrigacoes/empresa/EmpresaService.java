package br.com.desafioplayer.obrigacoes.empresa;

import br.com.desafioplayer.obrigacoes.acesso.AcessoEmpresas;
import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.validacao.ValidacaoTexto;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmpresaService {

    private final EmpresaRepository repositorio;
    private final AcessoEmpresas acessos;

    EmpresaService(EmpresaRepository repositorio, AcessoEmpresas acessos) {
        this.repositorio = repositorio;
        this.acessos = acessos;
    }

    public List<EmpresaResposta> listar(Authentication autenticacao) {
        Sort ordenacao = Sort.by("id");
        if (acessos.administrador(autenticacao)) {
            return repositorio.findAll(ordenacao).stream().map(EmpresaResposta::de).toList();
        }
        List<Long> empresas = acessos.listarEmpresas(autenticacao);
        return empresas.isEmpty() ? List.of()
                : repositorio.findAllByIdIn(empresas, ordenacao).stream().map(EmpresaResposta::de).toList();
    }

    public EmpresaResposta consultar(long id, Authentication autenticacao) {
        if (!acessos.podeAcessar(autenticacao, id)) {
            throw empresaNaoEncontrada(id);
        }
        return EmpresaResposta.de(buscarEmpresa(id));
    }

    @Transactional
    public EmpresaResposta cadastrar(String nome, SituacaoCadastro situacao) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de empresa sem emojis.");
        SituacaoCadastro situacaoInicial = situacao == null ? SituacaoCadastro.INATIVO : situacao;
        return EmpresaResposta.de(repositorio.save(new Empresa(nome, situacaoInicial)));
    }

    @Transactional
    public EmpresaResposta editar(long id, String nome, SituacaoCadastro situacao) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de empresa sem emojis.");
        Empresa empresa = buscarEmpresa(id);
        empresa.atualizar(nome, situacao);
        return EmpresaResposta.de(empresa);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void validarParaAtribuicao(long id) {
        Empresa empresa = repositorio.buscarParaAtribuicao(id)
                .orElseThrow(() -> empresaNaoEncontrada(id));
        if (empresa.getSituacao() != SituacaoCadastro.ATIVO) {
            throw new ConflitoDeNegocioException("Selecione uma empresa ativa para a obrigação.");
        }
    }

    private Empresa buscarEmpresa(long id) {
        return repositorio.findById(id).orElseThrow(() -> empresaNaoEncontrada(id));
    }

    private RecursoNaoEncontradoException empresaNaoEncontrada(long id) {
        return new RecursoNaoEncontradoException("Empresa %d não encontrada.".formatted(id));
    }
}
