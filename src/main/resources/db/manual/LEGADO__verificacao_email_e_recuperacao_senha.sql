-- SCRIPT LEGADO DE UPGRADE MANUAL — NÃO EXECUTAR EM BANCOS GERENCIADOS PELO FLYWAY
--
-- Este script foi criado para adicionar email_verificado, versao_seguranca e a
-- tabela tokens_seguranca em bancos inicializados com um schema anterior ao V1
-- atual, que ainda não continha essas estruturas.
--
-- A migration V1__schema_inicial_farol.sql já define essas colunas e tabela.
-- Executar este script sobre qualquer banco gerenciado pelo Flyway com V1 ou
-- superior causará erro de coluna ou tabela duplicada.
--
-- O DEFAULT TRUE em email_verificado era intencional para preservar o acesso
-- das contas existentes em instalações que fizeram upgrade a partir do schema
-- antigo.
--
-- Consulte Farol-Backend/docs/database-setup.md antes de tentar fazer upgrade
-- de uma instalação muito antiga.
--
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
