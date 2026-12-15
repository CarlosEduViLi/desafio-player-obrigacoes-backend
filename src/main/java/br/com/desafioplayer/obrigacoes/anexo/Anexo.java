package br.com.desafioplayer.obrigacoes.anexo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "anexos")
class Anexo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "obrigacao_id", nullable = false)
    private long obrigacaoId;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    @Column(name = "chave_armazenamento", nullable = false, length = 36)
    private String chaveArmazenamento;

    @Column(name = "tipo_conteudo", nullable = false, length = 255)
    private String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;

    @Column(name = "enviado_em", nullable = false)
    private Instant enviadoEm;

    protected Anexo() {
    }

    Anexo(long obrigacaoId, String nomeOriginal, String chaveArmazenamento, String tipoConteudo, long tamanhoBytes) {
        this.obrigacaoId = obrigacaoId;
        this.nomeOriginal = nomeOriginal;
        this.chaveArmazenamento = chaveArmazenamento;
        this.tipoConteudo = tipoConteudo;
        this.tamanhoBytes = tamanhoBytes;
        this.enviadoEm = Instant.now();
    }

    long getId() {
        return id;
    }

    long getObrigacaoId() {
        return obrigacaoId;
    }

    String getNomeOriginal() {
        return nomeOriginal;
    }

    String getChaveArmazenamento() {
        return chaveArmazenamento;
    }

    String getTipoConteudo() {
        return tipoConteudo;
    }

    long getTamanhoBytes() {
        return tamanhoBytes;
    }

    Instant getEnviadoEm() {
        return enviadoEm;
    }
}
