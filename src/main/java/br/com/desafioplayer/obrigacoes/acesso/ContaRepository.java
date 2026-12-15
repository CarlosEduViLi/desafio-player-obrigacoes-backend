package br.com.desafioplayer.obrigacoes.acesso;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class ContaRepository {

    private final JdbcClient jdbc;

    ContaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Long> buscarResponsavelAtivo(String login) {
        return jdbc.sql("""
                SELECT u.id FROM contas_acesso c JOIN usuarios u ON u.id = c.usuario_id
                WHERE c.login = :login AND c.ativa AND u.situacao = 'ATIVO'
                """).param("login", login).query(Long.class).optional();
    }

    Long responsavelDaConta(long contaId) {
        return jdbc.sql("SELECT usuario_id FROM contas_acesso WHERE id = :id AND usuario_id IS NOT NULL")
                .param("id", contaId).query(Long.class).optional().orElse(null);
    }

    void vincularResponsavel(long contaId, Long usuarioId) {
        jdbc.sql("UPDATE contas_acesso SET usuario_id = :usuario, versao_sessao = versao_sessao + 1 WHERE id = :id")
                .param("usuario", usuarioId, java.sql.Types.BIGINT).param("id", contaId).update();
    }

    List<Long> empresasDoResponsavel(long usuarioId) {
        return jdbc.sql("SELECT empresa_id FROM usuarios_empresas WHERE usuario_id = :id ORDER BY empresa_id")
                .param("id", usuarioId).query(Long.class).list();
    }

    Optional<Credencial> buscarCredencial(String login) {
        return jdbc.sql("""
                SELECT id, login, senha_hash, perfil, ativa, versao_sessao
                FROM contas_acesso
                WHERE login = :login
                """)
                .param("login", login)
                .query((linha, numero) -> new Credencial(
                        linha.getLong("id"),
                        linha.getString("login"),
                        linha.getString("senha_hash"),
                        PerfilAcesso.valueOf(linha.getString("perfil")),
                        linha.getBoolean("ativa"),
                        linha.getLong("versao_sessao")))
                .optional();
    }

    boolean sessaoAtiva(long id, long versaoSessao) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM contas_acesso
                    WHERE id = :id AND ativa AND versao_sessao = :versaoSessao
                )
                """).param("id", id).param("versaoSessao", versaoSessao).query(Boolean.class).single();
    }

    void criarAdministradorSeAusente(String login, String senhaHash) {
        jdbc.sql("""
                INSERT INTO contas_acesso (login, senha_hash, perfil)
                VALUES (:login, :senha, 'ADMINISTRADOR')
                ON DUPLICATE KEY UPDATE id = id
                """)
                .param("login", login)
                .param("senha", senhaHash)
                .update();
    }

    long criarConta(String login, String senhaHash, PerfilAcesso perfil) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO contas_acesso (login, senha_hash, perfil)
                VALUES (:login, :senha, :perfil)
                """)
                .param("login", login)
                .param("senha", senhaHash)
                .param("perfil", perfil.name())
                .update(chave, "id");
        return chave.getKey().longValue();
    }

    List<Conta> listarContas() {
        return jdbc.sql("""
                SELECT id, login, perfil, ativa FROM contas_acesso
                WHERE perfil <> 'ADMINISTRADOR'
                ORDER BY id
                """).query(ContaRepository::lerConta).list();
    }

    Optional<Conta> bloquearConta(long id) {
        return jdbc.sql("""
                SELECT id, login, perfil, ativa FROM contas_acesso
                WHERE id = :id AND perfil <> 'ADMINISTRADOR'
                FOR UPDATE
                """).param("id", id).query(ContaRepository::lerConta).optional();
    }

    Optional<Conta> bloquearConta(String login) {
        return jdbc.sql("""
                SELECT id, login, perfil, ativa FROM contas_acesso
                WHERE login = :login AND perfil <> 'ADMINISTRADOR'
                FOR UPDATE
                """).param("login", login).query(ContaRepository::lerConta).optional();
    }

    private static Conta lerConta(ResultSet linha, int numero) throws SQLException {
        return new Conta(linha.getLong("id"), linha.getString("login"),
                PerfilAcesso.valueOf(linha.getString("perfil")), linha.getBoolean("ativa"));
    }

    void alterarSituacao(long id, boolean ativa) {
        jdbc.sql("""
                UPDATE contas_acesso
                SET ativa = :ativa, versao_sessao = versao_sessao + 1
                WHERE id = :id AND ativa <> :ativa
                """).param("id", id).param("ativa", ativa).update();
    }

    List<Long> listarEmpresas(long contaId) {
        return jdbc.sql("""
                SELECT empresa_id
                FROM contas_empresas
                WHERE conta_id = :contaId
                ORDER BY empresa_id
                """).param("contaId", contaId).query(Long.class).list();
    }

    List<Long> listarEmpresas(String login) {
        return jdbc.sql("""
                SELECT vinculo.empresa_id
                FROM contas_empresas vinculo
                JOIN contas_acesso conta ON conta.id = vinculo.conta_id
                WHERE conta.login = :login AND conta.ativa
                  AND (conta.perfil <> 'FUNCIONARIO' OR EXISTS (
                      SELECT 1 FROM usuarios u JOIN usuarios_empresas ue ON ue.usuario_id = u.id
                      WHERE u.id = conta.usuario_id AND u.situacao = 'ATIVO'
                        AND ue.empresa_id = vinculo.empresa_id))
                ORDER BY vinculo.empresa_id
                """).param("login", login).query(Long.class).list();
    }

    boolean temAcessoEmpresa(String login, long empresaId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1
                    FROM contas_empresas vinculo
                    JOIN contas_acesso conta ON conta.id = vinculo.conta_id
                    WHERE conta.login = :login AND conta.ativa AND vinculo.empresa_id = :empresaId
                      AND (conta.perfil <> 'FUNCIONARIO' OR EXISTS (
                          SELECT 1 FROM usuarios u JOIN usuarios_empresas ue ON ue.usuario_id = u.id
                          WHERE u.id = conta.usuario_id AND u.situacao = 'ATIVO'
                            AND ue.empresa_id = vinculo.empresa_id))
                )
                """)
                .param("login", login)
                .param("empresaId", empresaId)
                .query(Boolean.class).single();
    }

    boolean existemTodasAsEmpresas(Set<Long> empresas) {
        if (empresas.isEmpty()) {
            return true;
        }
        long quantidade = jdbc.sql("SELECT COUNT(*) FROM empresas WHERE id IN (:empresas)")
                .param("empresas", empresas)
                .query(Long.class).single();
        return quantidade == empresas.size();
    }

    boolean todasAsEmpresasEstaoAtivas(Set<Long> empresas) {
        if (empresas.isEmpty()) {
            return true;
        }
        return jdbc.sql("""
                SELECT id FROM empresas
                WHERE id IN (:empresas) AND situacao = 'ATIVO'
                FOR SHARE
                """).param("empresas", empresas).query(Long.class).list().size() == empresas.size();
    }

    void vincularEmpresa(long contaId, long empresaId) {
        jdbc.sql("INSERT INTO contas_empresas (conta_id, empresa_id) VALUES (:contaId, :empresaId)")
                .param("contaId", contaId).param("empresaId", empresaId).update();
    }

    void substituirEmpresas(long contaId, Set<Long> empresas) {
        jdbc.sql("DELETE FROM contas_empresas WHERE conta_id = :contaId").param("contaId", contaId).update();
        for (Long empresaId : empresas) {
            vincularEmpresa(contaId, empresaId);
        }
    }

    record Credencial(long id, String login, String senhaHash, PerfilAcesso perfil, boolean ativa, long versaoSessao) {
    }

    record Conta(long id, String login, PerfilAcesso perfil, boolean ativa) {
    }
}
