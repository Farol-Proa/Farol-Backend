-- ============================================================
-- FAROL - Expansão de Mentoria: Mensagens, Reuniões e Orientações
-- ============================================================
-- Reaplica a V10 idempotente para bancos cujo historico V10 ja estava
-- registrado antes de receber as tabelas de mentoria.

CREATE TABLE IF NOT EXISTS mensagens_mentoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  vinculo_id BIGINT UNSIGNED NOT NULL,
  remetente_id BIGINT UNSIGNED NOT NULL,
  destinatario_id BIGINT UNSIGNED NOT NULL,
  conteudo TEXT NOT NULL,
  lida BOOLEAN NOT NULL DEFAULT FALSE,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_msg_vinculo FOREIGN KEY (vinculo_id) REFERENCES vinculos_mentoria(id) ON DELETE CASCADE,
  CONSTRAINT fk_msg_remetente FOREIGN KEY (remetente_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_msg_destinatario FOREIGN KEY (destinatario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  INDEX idx_msg_vinculo_criado (vinculo_id, criado_em),
  INDEX idx_msg_destinatario_lida (destinatario_id, lida)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reunioes_mentoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  vinculo_id BIGINT UNSIGNED NOT NULL,
  titulo VARCHAR(180) NOT NULL,
  pauta TEXT NULL,
  data_hora DATETIME NOT NULL,
  duracao_minutos INT UNSIGNED NOT NULL DEFAULT 60,
  link_reuniao VARCHAR(500) NULL,
  status ENUM('AGENDADA', 'REALIZADA', 'CANCELADA') NOT NULL DEFAULT 'AGENDADA',
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_reuniao_vinculo FOREIGN KEY (vinculo_id) REFERENCES vinculos_mentoria(id) ON DELETE CASCADE,
  INDEX idx_reuniao_vinculo_data (vinculo_id, data_hora),
  INDEX idx_reuniao_vinculo_status (vinculo_id, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS orientacoes_mentoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  vinculo_id BIGINT UNSIGNED NOT NULL,
  titulo VARCHAR(180) NOT NULL,
  conteudo TEXT NOT NULL,
  recomendacoes TEXT NULL,
  objetivo_id BIGINT UNSIGNED NULL,
  prazo DATE NULL,
  status ENUM('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA') NOT NULL DEFAULT 'PENDENTE',
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_orientacao_vinculo FOREIGN KEY (vinculo_id) REFERENCES vinculos_mentoria(id) ON DELETE CASCADE,
  CONSTRAINT fk_orientacao_objetivo FOREIGN KEY (objetivo_id) REFERENCES objetivos(id) ON DELETE SET NULL,
  INDEX idx_orientacao_vinculo_status (vinculo_id, status)
) ENGINE=InnoDB;
