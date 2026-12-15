ALTER TABLE contas_acesso
    ADD COLUMN ativa BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN versao_sessao BIGINT NOT NULL DEFAULT 0;

INSERT INTO contas_acesso (login, senha_hash, perfil)
SELECT pedido.login, pedido.senha_hash, pedido.perfil
FROM solicitacoes_acesso pedido
WHERE NOT EXISTS (
    SELECT 1 FROM contas_acesso conta WHERE conta.login = pedido.login
);

CREATE TABLE convites_acesso (
    codigo_hash CHAR(64) NOT NULL,
    empresa_id BIGINT NOT NULL,
    perfil VARCHAR(15) NOT NULL,
    expira_em TIMESTAMP(6) NOT NULL,
    usado_por BIGINT NULL,
    PRIMARY KEY (codigo_hash),
    CONSTRAINT fk_convite_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id),
    CONSTRAINT fk_convite_conta FOREIGN KEY (usado_por) REFERENCES contas_acesso (id),
    CONSTRAINT chk_convite_perfil CHECK (perfil IN ('FUNCIONARIO', 'GESTOR_EMPRESA'))
);
