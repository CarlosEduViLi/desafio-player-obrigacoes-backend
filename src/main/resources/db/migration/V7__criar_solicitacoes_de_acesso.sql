ALTER TABLE contas_acesso
    DROP CHECK chk_contas_acesso_perfil,
    ADD CONSTRAINT chk_contas_acesso_perfil CHECK (perfil IN ('ADMINISTRADOR', 'FUNCIONARIO', 'GESTOR_EMPRESA'));

CREATE TABLE solicitacoes_acesso (
    id BIGINT NOT NULL AUTO_INCREMENT,
    login VARCHAR(100) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(15) NOT NULL,
    empresa_informada VARCHAR(160) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_solicitacoes_acesso_login UNIQUE (login),
    CONSTRAINT chk_solicitacoes_acesso_perfil CHECK (perfil IN ('FUNCIONARIO', 'GESTOR_EMPRESA'))
);
