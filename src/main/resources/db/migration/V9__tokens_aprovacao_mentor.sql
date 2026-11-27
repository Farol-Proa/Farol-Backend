-- ============================================================
-- FAROL - Tokens de Decisão Administrativa de Mentores
-- ============================================================

CREATE TABLE IF NOT EXISTS tokens_aprovacao_mentor (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  mentor_id BIGINT UNSIGNED NOT NULL,
  token_hash VARCHAR(64) NOT NULL UNIQUE,
  acao VARCHAR(20) NOT NULL,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expira_em DATETIME NOT NULL,
  usado_em DATETIME NULL,
  origem_decisao VARCHAR(50) NULL DEFAULT 'EMAIL',
  CONSTRAINT fk_tokens_aprovacao_mentor FOREIGN KEY (mentor_id) REFERENCES perfis_mentores(id) ON DELETE CASCADE,
  INDEX idx_tokens_aprovacao_mentor_id (mentor_id),
  INDEX idx_tokens_aprovacao_token_hash (token_hash)
) ENGINE=InnoDB;
