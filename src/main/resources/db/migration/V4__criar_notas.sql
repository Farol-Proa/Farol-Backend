CREATE TABLE notas (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT UNSIGNED NOT NULL,
  titulo VARCHAR(200) NOT NULL,
  conteudo_json JSON NOT NULL,
  versao_conteudo INT UNSIGNED NOT NULL DEFAULT 1,
  revisao BIGINT UNSIGNED NOT NULL DEFAULT 0,
  objetivo_id BIGINT UNSIGNED NULL,
  etapa_id BIGINT UNSIGNED NULL,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_notas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_notas_objetivo FOREIGN KEY (objetivo_id) REFERENCES objetivos(id) ON DELETE CASCADE,
  CONSTRAINT fk_notas_etapa FOREIGN KEY (etapa_id) REFERENCES etapas(id) ON DELETE CASCADE,
  CONSTRAINT chk_notas_vinculo CHECK (objetivo_id IS NULL OR etapa_id IS NULL),
  INDEX idx_notas_usuario_criado (usuario_id, criado_em),
  INDEX idx_notas_objetivo_criado (objetivo_id, criado_em),
  INDEX idx_notas_etapa_criado (etapa_id, criado_em)
) ENGINE=InnoDB;
