-- IF NOT EXISTS preserva quizzes criados pela antiga V10 local durante a convergencia.
CREATE TABLE IF NOT EXISTS quizzes (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  etapa_id BIGINT UNSIGNED NOT NULL UNIQUE,
  titulo VARCHAR(180) NOT NULL,
  descricao TEXT NULL,
  perguntas_json JSON NOT NULL,
  gabarito_json JSON NOT NULL,
  criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_quizzes_etapa FOREIGN KEY (etapa_id) REFERENCES etapas(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS tentativas_quiz (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  quiz_id BIGINT UNSIGNED NOT NULL,
  usuario_id BIGINT UNSIGNED NOT NULL,
  respostas_json JSON NOT NULL,
  resultado_json JSON NOT NULL,
  pontuacao DECIMAL(5,2) NOT NULL,
  acertos INT UNSIGNED NOT NULL,
  total_perguntas INT UNSIGNED NOT NULL,
  enviado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_tentativas_quiz_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id) ON DELETE CASCADE,
  CONSTRAINT fk_tentativas_quiz_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
  INDEX idx_tentativas_quiz_usuario_data (quiz_id, usuario_id, enviado_em)
) ENGINE=InnoDB;
