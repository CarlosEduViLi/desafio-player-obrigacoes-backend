package br.com.desafioplayer.obrigacoes.obrigacao;

public enum StatusObrigacao {
    PENDENTE,
    EM_ANDAMENTO,
    CONCLUIDA;

    boolean permiteTransicaoPara(StatusObrigacao destino) {
        return switch (this) {
            case PENDENTE -> destino == EM_ANDAMENTO;
            case EM_ANDAMENTO -> destino == CONCLUIDA;
            case CONCLUIDA -> false;
        };
    }
}
