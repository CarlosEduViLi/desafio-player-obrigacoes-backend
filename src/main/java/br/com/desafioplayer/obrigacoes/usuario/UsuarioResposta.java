package br.com.desafioplayer.obrigacoes.usuario;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;

public record UsuarioResposta(long id, String nome, SituacaoCadastro situacao) {

    static UsuarioResposta de(Usuario usuario) {
        return new UsuarioResposta(usuario.getId(), usuario.getNome(), usuario.getSituacao());
    }
}
