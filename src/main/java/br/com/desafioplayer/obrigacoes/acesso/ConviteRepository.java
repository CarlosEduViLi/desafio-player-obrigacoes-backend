package br.com.desafioplayer.obrigacoes.acesso;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ConviteRepository {

    private final JdbcClient jdbc;

    ConviteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void criar(String hash, long empresaId, PerfilAcesso perfil, Instant expiraEm) {
        jdbc.sql("""
                INSERT INTO convites_acesso (codigo_hash, empresa_id, perfil, expira_em)
                VALUES (:hash, :empresaId, :perfil, :expiraEm)
                """).param("hash", hash)
                .param("empresaId", empresaId)
                .param("perfil", perfil.name())
                .param("expiraEm", Timestamp.from(expiraEm))
                .update();
    }

    Optional<Convite> bloquearDisponivel(String hash) {
        return jdbc.sql("""
                SELECT empresa_id, perfil
                FROM convites_acesso
                WHERE codigo_hash = :hash AND usado_por IS NULL AND expira_em > CURRENT_TIMESTAMP(6)
                FOR UPDATE
                """).param("hash", hash)
                .query((linha, numero) -> new Convite(linha.getLong("empresa_id"),
                        PerfilAcesso.valueOf(linha.getString("perfil"))))
                .optional();
    }

    void marcarUso(String hash, long contaId) {
        jdbc.sql("UPDATE convites_acesso SET usado_por = :contaId WHERE codigo_hash = :hash")
                .param("contaId", contaId).param("hash", hash).update();
    }

    record Convite(long empresaId, PerfilAcesso perfil) {
    }
}
