-- Existing accounts remain accessible. New registrations explicitly start unverified.
ALTER TABLE usuarios
    ADD COLUMN email_verificado BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN versao_seguranca INT NOT NULL DEFAULT 0;

CREATE TABLE tokens_seguranca (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT UNSIGNED NOT NULL,
    token_hash CHAR(64) NOT NULL UNIQUE,
    tipo VARCHAR(32) NOT NULL,
    criado_em DATETIME NOT NULL,
    expira_em DATETIME NOT NULL,
    usado_em DATETIME NULL,
    CONSTRAINT fk_tokens_seguranca_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios(id) ON DELETE CASCADE,
    INDEX idx_tokens_usuario_tipo_criado (usuario_id, tipo, criado_em),
    INDEX idx_tokens_validade (token_hash, tipo, expira_em, usado_em)
) ENGINE=InnoDB;
