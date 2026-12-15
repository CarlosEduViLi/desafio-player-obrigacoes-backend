package br.com.desafioplayer.obrigacoes.usuario;

import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class UsuarioVinculos {
    private final JdbcClient jdbc;

    UsuarioVinculos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Long> empresas(long usuarioId) {
        return jdbc.sql("SELECT empresa_id FROM usuarios_empresas WHERE usuario_id = :id ORDER BY empresa_id")
                .param("id", usuarioId).query(Long.class).list();
    }

    void substituir(long usuarioId, Set<Long> empresas) {
        var anteriores = empresas(usuarioId);
        jdbc.sql("DELETE FROM usuarios_empresas WHERE usuario_id = :id").param("id", usuarioId).update();
        for (long empresaId : empresas) {
            jdbc.sql("INSERT INTO usuarios_empresas (usuario_id, empresa_id) VALUES (:id, :empresa)")
                    .param("id", usuarioId).param("empresa", empresaId).update();
            if (!anteriores.contains(empresaId)) {
                jdbc.sql("""
                        INSERT IGNORE INTO contas_empresas (conta_id, empresa_id)
                        SELECT id, :empresa FROM contas_acesso WHERE usuario_id = :id
                        """).param("id", usuarioId).param("empresa", empresaId).update();
            }
        }
        jdbc.sql("""
                DELETE ce FROM contas_empresas ce
                JOIN contas_acesso c ON c.id = ce.conta_id
                LEFT JOIN usuarios_empresas ue ON ue.usuario_id = c.usuario_id AND ue.empresa_id = ce.empresa_id
                WHERE c.usuario_id = :id AND ue.usuario_id IS NULL
                """).param("id", usuarioId).update();
    }

    String login(long usuarioId) {
        return jdbc.sql("SELECT login FROM contas_acesso WHERE usuario_id = :id")
                .param("id", usuarioId).query(String.class).optional().orElse(null);
    }
}
