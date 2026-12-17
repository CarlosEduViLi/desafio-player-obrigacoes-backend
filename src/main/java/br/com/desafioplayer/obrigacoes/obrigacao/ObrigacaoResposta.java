package br.com.desafioplayer.obrigacoes.obrigacao;

import java.time.LocalDate;

public record ObrigacaoResposta(
        long id,
        String titulo,
        String descricao,
        StatusObrigacao status,
        long empresaId,
        long responsavelId,
        LocalDate dataVencimento) {

    static ObrigacaoResposta de(Obrigacao obrigacao) {
        return new ObrigacaoResposta(
                obrigacao.getId(),
                obrigacao.getTitulo(),
                obrigacao.getDescricao(),
                obrigacao.getStatus(),
                obrigacao.getEmpresaId(),
                obrigacao.getResponsavelId(),
                obrigacao.getDataVencimento());
    }
}
