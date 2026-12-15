package br.com.desafioplayer.obrigacoes.validacao;

import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;

public final class ValidacaoTexto {

    private ValidacaoTexto() {
    }

    public static void exigirSemEmojis(String texto, String mensagem) {
        if (texto != null && texto.codePoints().anyMatch(codigo ->
                Character.isExtendedPictographic(codigo)
                        || Character.isEmojiPresentation(codigo)
                        || Character.isEmojiModifier(codigo)
                        || codigo == 0x20E3
                        || codigo == 0xFE0F)) {
            throw new DadosInvalidosException(mensagem);
        }
    }
}
