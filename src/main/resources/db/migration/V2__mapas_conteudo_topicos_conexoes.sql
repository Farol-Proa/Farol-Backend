-- Extensões necessárias ao MVP de mapas. V1 representa o modelo base do script oficial.
ALTER TABLE etapas
  ADD COLUMN posicao_x DOUBLE NOT NULL DEFAULT 0,
  ADD COLUMN posicao_y DOUBLE NOT NULL DEFAULT 0,
  ADD COLUMN conteudo JSON NULL;

ALTER TABLE tarefas
  ADD COLUMN obrigatoria BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN origem_criacao ENUM('MANUAL','IA') NOT NULL DEFAULT 'MANUAL';

CREATE TABLE topicos (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  etapa_id BIGINT UNSIGNED NOT NULL,
  chave CHAR(36) NOT NULL,
  titulo VARCHAR(180) NOT NULL,
  descricao TEXT NULL,
  obrigatorio BOOLEAN NOT NULL DEFAULT TRUE,
  concluido BOOLEAN NOT NULL DEFAULT FALSE,
  ordem INT NOT NULL DEFAULT 0,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_topicos_etapa FOREIGN KEY (etapa_id) REFERENCES etapas(id) ON DELETE CASCADE,
  UNIQUE KEY uk_topicos_etapa_chave (etapa_id, chave),
  INDEX idx_topicos_etapa_ordem (etapa_id, ordem)
) ENGINE=InnoDB;

CREATE TABLE conexoes_etapas (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  objetivo_id BIGINT UNSIGNED NOT NULL,
  origem_etapa_id BIGINT UNSIGNED NOT NULL,
  destino_etapa_id BIGINT UNSIGNED NOT NULL,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_conexoes_objetivo FOREIGN KEY (objetivo_id) REFERENCES objetivos(id) ON DELETE CASCADE,
  CONSTRAINT fk_conexoes_origem FOREIGN KEY (origem_etapa_id) REFERENCES etapas(id) ON DELETE CASCADE,
  CONSTRAINT fk_conexoes_destino FOREIGN KEY (destino_etapa_id) REFERENCES etapas(id) ON DELETE CASCADE,
  CONSTRAINT chk_conexoes_sem_auto CHECK (origem_etapa_id <> destino_etapa_id),
  UNIQUE KEY uk_conexoes_sem_duplicatas (
    objetivo_id,
    (LEAST(origem_etapa_id, destino_etapa_id)),
    (GREATEST(origem_etapa_id, destino_etapa_id))
  ),
  INDEX idx_conexoes_objetivo (objetivo_id)
) ENGINE=InnoDB;





