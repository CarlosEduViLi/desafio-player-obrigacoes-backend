CREATE TABLE usuarios_empresas (
    usuario_id BIGINT NOT NULL,
    empresa_id BIGINT NOT NULL,
    PRIMARY KEY (usuario_id, empresa_id),
    CONSTRAINT fk_usuarios_empresas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_usuarios_empresas_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id)
);

-- Preserva os vínculos conhecidos sem presumir a identidade das contas existentes.
INSERT INTO usuarios_empresas (usuario_id, empresa_id)
SELECT DISTINCT responsavel_id, empresa_id FROM obrigacoes;

ALTER TABLE contas_acesso
    ADD COLUMN usuario_id BIGINT NULL,
    ADD CONSTRAINT uk_contas_usuario UNIQUE (usuario_id),
    ADD CONSTRAINT fk_contas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    ADD CONSTRAINT chk_contas_usuario_perfil CHECK (usuario_id IS NULL OR perfil = 'FUNCIONARIO');
