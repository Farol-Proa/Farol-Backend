-- Migração manual e aditiva: confirmar a tabela antes de executar em cada ambiente.
CREATE TABLE IF NOT EXISTS notas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT UNSIGNED NOT NULL,
    texto TEXT NOT NULL,
    concluida BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    INDEX idx_notas_usuario_id (usuario_id),
    CONSTRAINT fk_notas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;