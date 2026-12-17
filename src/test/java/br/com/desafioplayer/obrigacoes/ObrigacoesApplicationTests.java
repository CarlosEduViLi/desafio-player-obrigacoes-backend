package br.com.desafioplayer.obrigacoes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class ObrigacoesApplicationTests {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void aplicaMigrationDeEmpresasAoIniciar() {
		Integer migrationsAplicadas = jdbc.queryForObject("""
				SELECT COUNT(*)
				FROM flyway_schema_history
				WHERE script = 'V1__criar_empresas.sql' AND success = 1
				""", Integer.class);
		Integer tabelasEmpresas = jdbc.queryForObject("""
				SELECT COUNT(*)
				FROM information_schema.tables
				WHERE table_schema = DATABASE() AND table_name = 'empresas'
				""", Integer.class);

		assertThat(migrationsAplicadas).isEqualTo(1);
		assertThat(tabelasEmpresas).isEqualTo(1);
	}

	@Test
	void aplicaVencimentoOpcionalSemPreencherOHistorico() {
		Integer migration = jdbc.queryForObject("SELECT COUNT(*) FROM flyway_schema_history WHERE version = '10' AND success = 1", Integer.class);
		String permiteNulo = jdbc.queryForObject("""
				SELECT is_nullable FROM information_schema.columns
				WHERE table_schema = DATABASE() AND table_name = 'obrigacoes' AND column_name = 'data_vencimento'
				""", String.class);
		assertThat(migration).isEqualTo(1);
		assertThat(permiteNulo).isEqualTo("YES");
	}

}
