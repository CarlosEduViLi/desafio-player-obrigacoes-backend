package br.com.desafioplayer.obrigacoes.empresa;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;

public record EmpresaResposta(long id, String nome, SituacaoCadastro situacao) {

    static EmpresaResposta de(Empresa empresa) {
        return new EmpresaResposta(empresa.getId(), empresa.getNome(), empresa.getSituacao());
    }
}
