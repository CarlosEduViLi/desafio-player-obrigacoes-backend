CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(150) NOT NULL,
    situacao VARCHAR(7) NOT NULL DEFAULT 'INATIVO',
    PRIMARY KEY (id),
    CONSTRAINT chk_usuarios_situacao CHECK (situacao IN ('ATIVO', 'INATIVO'))
);
