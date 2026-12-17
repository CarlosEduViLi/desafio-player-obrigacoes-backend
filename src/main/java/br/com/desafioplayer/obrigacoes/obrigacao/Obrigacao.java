package br.com.desafioplayer.obrigacoes.obrigacao;

import br.com.desafioplayer.obrigacoes.erro.ConflitoDeNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "obrigacoes")
public class Obrigacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(length = 2000)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 12)
    private StatusObrigacao status;

    @Column(name = "empresa_id", nullable = false)
    private long empresaId;

    @Column(name = "responsavel_id", nullable = false)
    private long responsavelId;

    @Column(name = "data_vencimento")
    private LocalDate dataVencimento;

    protected Obrigacao() {
    }

    Obrigacao(String titulo, String descricao, long empresaId, long responsavelId, LocalDate dataVencimento) {
        atualizar(titulo, descricao, empresaId, responsavelId, dataVencimento);
        this.status = StatusObrigacao.PENDENTE;
    }

    void atualizar(String titulo, String descricao, long empresaId, long responsavelId, LocalDate dataVencimento) {
        this.titulo = titulo.strip();
        this.descricao = descricao;
        this.empresaId = empresaId;
        this.responsavelId = responsavelId;
        this.dataVencimento = dataVencimento;
    }

    void alterarStatus(StatusObrigacao destino) {
        if (!status.permiteTransicaoPara(destino)) {
            throw new ConflitoDeNegocioException(
                    "Siga a ordem Pendente, Em andamento e Concluída. Após a conclusão, o status é definitivo.");
        }
        status = destino;
    }

    Long getId() {
        return id;
    }

    String getTitulo() {
        return titulo;
    }

    String getDescricao() {
        return descricao;
    }

    StatusObrigacao getStatus() {
        return status;
    }

    long getEmpresaId() {
        return empresaId;
    }

    long getResponsavelId() {
        return responsavelId;
    }

    LocalDate getDataVencimento() {
        return dataVencimento;
    }
}
