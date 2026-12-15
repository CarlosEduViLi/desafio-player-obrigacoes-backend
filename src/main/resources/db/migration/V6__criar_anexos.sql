CREATE TABLE anexos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    obrigacao_id BIGINT NOT NULL,
    nome_original VARCHAR(255) NOT NULL,
    chave_armazenamento VARCHAR(36) NOT NULL,
    tipo_conteudo VARCHAR(255) NOT NULL,
    tamanho_bytes BIGINT NOT NULL,
    enviado_em TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_anexos_chave UNIQUE (chave_armazenamento),
    CONSTRAINT chk_anexos_tamanho CHECK (tamanho_bytes > 0),
    CONSTRAINT fk_anexos_obrigacao FOREIGN KEY (obrigacao_id) REFERENCES obrigacoes (id) ON DELETE RESTRICT
);
