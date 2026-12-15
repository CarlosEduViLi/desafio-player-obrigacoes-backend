CREATE TABLE obrigacoes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    titulo VARCHAR(150) NOT NULL,
    descricao VARCHAR(2000),
    status VARCHAR(12) NOT NULL DEFAULT 'PENDENTE',
    empresa_id BIGINT NOT NULL,
    responsavel_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_obrigacoes_status CHECK (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA')),
    CONSTRAINT fk_obrigacoes_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE RESTRICT,
    CONSTRAINT fk_obrigacoes_responsavel FOREIGN KEY (responsavel_id) REFERENCES usuarios (id) ON DELETE RESTRICT
);
