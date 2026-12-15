package br.com.desafioplayer.obrigacoes.obrigacao;

public record ObrigacaoResposta(
        long id,
        String titulo,
        String descricao,
        StatusObrigacao status,
        long empresaId,
        long responsavelId) {

    static ObrigacaoResposta de(Obrigacao obrigacao) {
        return new ObrigacaoResposta(
                obrigacao.getId(),
                obrigacao.getTitulo(),
                obrigacao.getDescricao(),
                obrigacao.getStatus(),
                obrigacao.getEmpresaId(),
                obrigacao.getResponsavelId());
    }
}
