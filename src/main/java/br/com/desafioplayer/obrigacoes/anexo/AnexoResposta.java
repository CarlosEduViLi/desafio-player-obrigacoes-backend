package br.com.desafioplayer.obrigacoes.anexo;

import java.time.Instant;

record AnexoResposta(
        long id,
        long obrigacaoId,
        String nomeOriginal,
        String tipoConteudo,
        long tamanhoBytes,
        Instant enviadoEm) {

    static AnexoResposta de(Anexo anexo) {
        return new AnexoResposta(
                anexo.getId(),
                anexo.getObrigacaoId(),
                anexo.getNomeOriginal(),
                anexo.getTipoConteudo(),
                anexo.getTamanhoBytes(),
                anexo.getEnviadoEm());
    }
}
