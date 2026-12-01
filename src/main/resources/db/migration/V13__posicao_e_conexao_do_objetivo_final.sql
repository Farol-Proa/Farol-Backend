ALTER TABLE objetivos
  ADD COLUMN destino_final_x DOUBLE NOT NULL DEFAULT 344,
  ADD COLUMN destino_final_y DOUBLE NOT NULL DEFAULT 0,
  ADD COLUMN destino_final_etapa_id BIGINT UNSIGNED NULL,
  ADD CONSTRAINT fk_destino_final_etapa FOREIGN KEY (destino_final_etapa_id)
    REFERENCES etapas(id) ON DELETE SET NULL;

-- Preserva uma vez o destino que os mapas existentes já exibiam no canvas.
UPDATE objetivos o
JOIN (
  SELECT id, objetivo_id, posicao_y,
    MAX(posicao_x) OVER (PARTITION BY objetivo_id) AS ultimo_x,
    ROW_NUMBER() OVER (PARTITION BY objetivo_id ORDER BY ordem DESC, id DESC) AS numero
  FROM etapas
) e ON e.objetivo_id = o.id AND e.numero = 1
SET o.destino_final_x = e.ultimo_x + 344,
    o.destino_final_y = e.posicao_y,
    o.destino_final_etapa_id = e.id;
