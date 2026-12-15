package br.com.desafioplayer.obrigacoes.usuario;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import br.com.desafioplayer.obrigacoes.erro.RecursoNaoEncontradoException;
import br.com.desafioplayer.obrigacoes.validacao.ValidacaoTexto;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository repositorio;

    UsuarioService(UsuarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<UsuarioResposta> listar() {
        return repositorio.findAll(Sort.by("id")).stream().map(UsuarioResposta::de).toList();
    }

    public UsuarioResposta consultar(long id) {
        return UsuarioResposta.de(buscarUsuario(id));
    }

    @Transactional
    public UsuarioResposta cadastrar(String nome, SituacaoCadastro situacao) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de responsável sem emojis.");
        SituacaoCadastro situacaoInicial = situacao == null ? SituacaoCadastro.INATIVO : situacao;
        return UsuarioResposta.de(repositorio.save(new Usuario(nome, situacaoInicial)));
    }

    @Transactional
    public UsuarioResposta editar(long id, String nome, SituacaoCadastro situacao) {
        ValidacaoTexto.exigirSemEmojis(nome, "Use um nome de responsável sem emojis.");
        Usuario usuario = buscarUsuario(id);
        usuario.atualizar(nome, situacao);
        return UsuarioResposta.de(usuario);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void validarParaAtribuicao(long id) {
        Usuario usuario = repositorio.buscarParaAtribuicao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário %d não encontrado.".formatted(id)));
        if (usuario.getSituacao() != SituacaoCadastro.ATIVO) {
            throw new ConflitoDeNegocioException("Selecione um responsável ativo para a obrigação.");
        }
    }

    private Usuario buscarUsuario(long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário %d não encontrado.".formatted(id)));
    }
}
