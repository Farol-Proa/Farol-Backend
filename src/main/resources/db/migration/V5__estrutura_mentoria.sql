-- ============================================================
-- FAROL - Estrutura de Mentoria (Fase 1)
-- ============================================================

CREATE TABLE IF NOT EXISTS perfis_mentores (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT UNSIGNED NOT NULL UNIQUE,
  linkedin VARCHAR(255) NOT NULL,
  cargo VARCHAR(150) NOT NULL,
  area VARCHAR(100) NOT NULL,
  habilidades TEXT NOT NULL,
  bio VARCHAR(250) NOT NULL,
  disponibilidade VARCHAR(100) NOT NULL,
  link_reuniao_padrao VARCHAR(500) NOT NULL,
  status ENUM('PENDENTE','APROVADO','REJEITADO') NOT NULL DEFAULT 'PENDENTE',
  motivo_rejeicao VARCHAR(500) NULL,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_perfil_mentor_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  INDEX idx_perfis_mentores_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS solicitacoes_mentoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  mentorado_id BIGINT UNSIGNED NOT NULL,
  mentor_id BIGINT UNSIGNED NOT NULL,
  objetivo TEXT NOT NULL,
  status ENUM('PENDENTE','ACEITA','RECUSADA','CANCELADA') NOT NULL DEFAULT 'PENDENTE',
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  respondido_em DATETIME NULL,
  CONSTRAINT fk_solicitacao_mentorado FOREIGN KEY (mentorado_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_solicitacao_mentor FOREIGN KEY (mentor_id) REFERENCES perfis_mentores(id) ON DELETE CASCADE,
  INDEX idx_solicitacoes_mentor_status (mentor_id, status),
  INDEX idx_solicitacoes_mentorado_status (mentorado_id, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vinculos_mentoria (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  mentorado_id BIGINT UNSIGNED NOT NULL,
  mentor_id BIGINT UNSIGNED NOT NULL,
  solicitacao_id BIGINT UNSIGNED NOT NULL UNIQUE,
  link_reuniao VARCHAR(500) NOT NULL,
  status ENUM('ATIVO','ENCERRADO') NOT NULL DEFAULT 'ATIVO',
  mentorado_ativo_id BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status = 'ATIVO' THEN mentorado_id ELSE NULL END) VIRTUAL,
  iniciado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  encerrado_em DATETIME NULL,
  CONSTRAINT fk_vinculo_mentorado FOREIGN KEY (mentorado_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  CONSTRAINT fk_vinculo_mentor FOREIGN KEY (mentor_id) REFERENCES perfis_mentores(id) ON DELETE CASCADE,
  CONSTRAINT fk_vinculo_solicitacao FOREIGN KEY (solicitacao_id) REFERENCES solicitacoes_mentoria(id),
  UNIQUE KEY uq_mentorado_ativo (mentorado_ativo_id),
  INDEX idx_vinculos_mentor_status (mentor_id, status),
  INDEX idx_vinculos_mentorado_status (mentorado_id, status)
) ENGINE=InnoDB;
