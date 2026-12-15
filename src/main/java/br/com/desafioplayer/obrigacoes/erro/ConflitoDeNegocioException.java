package br.com.desafioplayer.obrigacoes.erro;

public class ConflitoDeNegocioException extends RuntimeException {

    public ConflitoDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
