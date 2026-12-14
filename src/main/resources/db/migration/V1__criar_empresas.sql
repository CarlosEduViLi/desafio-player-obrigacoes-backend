CREATE TABLE empresas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(150) NOT NULL,
    situacao VARCHAR(7) NOT NULL DEFAULT 'ATIVO',
    PRIMARY KEY (id),
    CONSTRAINT chk_empresas_situacao CHECK (situacao IN ('ATIVO', 'INATIVO'))
);
