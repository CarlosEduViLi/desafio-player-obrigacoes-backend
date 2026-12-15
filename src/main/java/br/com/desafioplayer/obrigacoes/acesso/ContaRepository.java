package br.com.desafioplayer.obrigacoes.acesso;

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

    Optional<Credencial> buscarCredencial(String login) {
        return jdbc.sql("""
                SELECT login, senha_hash, perfil
                FROM contas_acesso
                WHERE login = :login
                """)
                .param("login", login)
                .query((linha, numero) -> new Credencial(
                        linha.getString("login"),
                        linha.getString("senha_hash"),
                        PerfilAcesso.valueOf(linha.getString("perfil"))))
                .optional();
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

    List<Funcionario> listarFuncionarios() {
        return jdbc.sql("""
                SELECT id, login
                FROM contas_acesso
                WHERE perfil = 'FUNCIONARIO'
                ORDER BY id
                """)
                .query(Funcionario.class)
                .list();
    }

    Optional<Funcionario> bloquearFuncionario(long id) {
        return jdbc.sql("""
                SELECT id, login
                FROM contas_acesso
                WHERE id = :id AND perfil = 'FUNCIONARIO'
                FOR UPDATE
                """)
                .param("id", id)
                .query(Funcionario.class)
                .optional();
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
                WHERE conta.login = :login
                ORDER BY vinculo.empresa_id
                """).param("login", login).query(Long.class).list();
    }

    boolean temAcessoEmpresa(String login, long empresaId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1
                    FROM contas_empresas vinculo
                    JOIN contas_acesso conta ON conta.id = vinculo.conta_id
                    WHERE conta.login = :login AND vinculo.empresa_id = :empresaId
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
        return jdbc.sql("""
                SELECT id FROM empresas
                WHERE id IN (:empresas) AND situacao = 'ATIVO'
                FOR SHARE
                """).param("empresas", empresas).query(Long.class).list().size() == empresas.size();
    }

    void substituirEmpresas(long contaId, Set<Long> empresas) {
        jdbc.sql("DELETE FROM contas_empresas WHERE conta_id = :contaId").param("contaId", contaId).update();
        for (Long empresaId : empresas) {
            jdbc.sql("INSERT INTO contas_empresas (conta_id, empresa_id) VALUES (:contaId, :empresaId)")
                    .param("contaId", contaId)
                    .param("empresaId", empresaId)
                    .update();
        }
    }

    record Credencial(String login, String senhaHash, PerfilAcesso perfil) {
    }

    record Funcionario(long id, String login) {
    }
}
