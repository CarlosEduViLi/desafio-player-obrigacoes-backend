package br.com.desafioplayer.obrigacoes.acesso;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SolicitacaoAcessoRepository {

    private final JdbcClient jdbc;

    SolicitacaoAcessoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void criarSeAusente(String login, String senhaHash, PerfilAcesso perfil, String empresaInformada) {
        jdbc.sql("""
                INSERT INTO solicitacoes_acesso (login, senha_hash, perfil, empresa_informada)
                VALUES (:login, :senhaHash, :perfil, :empresaInformada)
                ON DUPLICATE KEY UPDATE id = id
                """)
                .param("login", login)
                .param("senhaHash", senhaHash)
                .param("perfil", perfil.name())
                .param("empresaInformada", empresaInformada)
                .update();
    }

    List<SolicitacaoResposta> listar() {
        return jdbc.sql("""
                SELECT id, login, perfil, empresa_informada
                FROM solicitacoes_acesso
                ORDER BY id
                """)
                .query((linha, numero) -> new SolicitacaoResposta(
                        linha.getLong("id"),
                        linha.getString("login"),
                        PerfilAcesso.valueOf(linha.getString("perfil")),
                        linha.getString("empresa_informada")))
                .list();
    }

    Optional<ContaRepository.Credencial> bloquear(long id) {
        return jdbc.sql("""
                SELECT login, senha_hash, perfil
                FROM solicitacoes_acesso
                WHERE id = :id
                FOR UPDATE
                """).param("id", id)
                .query((linha, numero) -> new ContaRepository.Credencial(
                        linha.getString("login"),
                        linha.getString("senha_hash"),
                        PerfilAcesso.valueOf(linha.getString("perfil"))))
                .optional();
    }

    boolean remover(long id) {
        return jdbc.sql("DELETE FROM solicitacoes_acesso WHERE id = :id")
                .param("id", id).update() == 1;
    }

    record SolicitacaoResposta(long id, String login, PerfilAcesso perfil, String empresaInformada) {
    }
}
