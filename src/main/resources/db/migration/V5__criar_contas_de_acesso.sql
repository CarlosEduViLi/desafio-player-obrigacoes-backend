CREATE TABLE contas_acesso (
    id BIGINT NOT NULL AUTO_INCREMENT,
    login VARCHAR(100) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(15) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_contas_acesso_login UNIQUE (login),
    CONSTRAINT chk_contas_acesso_perfil CHECK (perfil IN ('ADMINISTRADOR', 'FUNCIONARIO'))
);

CREATE TABLE contas_empresas (
    conta_id BIGINT NOT NULL,
    empresa_id BIGINT NOT NULL,
    PRIMARY KEY (conta_id, empresa_id),
    CONSTRAINT fk_contas_empresas_conta FOREIGN KEY (conta_id) REFERENCES contas_acesso (id),
    CONSTRAINT fk_contas_empresas_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id)
);
