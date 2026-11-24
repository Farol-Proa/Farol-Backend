-- ============================================================
-- FAROL - Controle de tentativas para tokens de segurança
-- Suporte à verificação de e-mail com código numérico de 6 dígitos
-- Migração idempotente compatível com MySQL 8.0.46
-- ============================================================

SET @existe_coluna = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'tokens_seguranca'
      AND COLUMN_NAME = 'tentativas'
);

SET @sql_comando = IF(
    @existe_coluna = 0,
    'ALTER TABLE tokens_seguranca ADD COLUMN tentativas INT UNSIGNED NOT NULL DEFAULT 0 AFTER usado_em',
    'SELECT 1'
);

PREPARE stmt FROM @sql_comando;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @existe_coluna = NULL;
SET @sql_comando = NULL;
