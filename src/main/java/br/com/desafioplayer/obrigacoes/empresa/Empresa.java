package br.com.desafioplayer.obrigacoes.empresa;

import br.com.desafioplayer.obrigacoes.cadastro.SituacaoCadastro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "empresas")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 7)
    private SituacaoCadastro situacao;

    protected Empresa() {
    }

    Empresa(String nome, SituacaoCadastro situacao) {
        atualizar(nome, situacao);
    }

    void atualizar(String nome, SituacaoCadastro situacao) {
        this.nome = nome.strip();
        this.situacao = situacao;
    }

    Long getId() {
        return id;
    }

    String getNome() {
        return nome;
    }

    SituacaoCadastro getSituacao() {
        return situacao;
    }
}
