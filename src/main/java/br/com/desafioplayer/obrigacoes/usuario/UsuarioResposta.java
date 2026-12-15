package br.com.desafioplayer.obrigacoes.usuario;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import java.util.List;

public record UsuarioResposta(long id, String nome, SituacaoCadastro situacao,
        List<Long> empresaIds, String login, boolean podeEditar) {
}
