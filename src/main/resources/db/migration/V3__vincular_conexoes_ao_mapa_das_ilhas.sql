-- Garante no próprio banco que cada endpoint da conexão pertence ao mapa indicado.
ALTER TABLE etapas
  ADD CONSTRAINT uk_etapas_id_objetivo UNIQUE (id, objetivo_id);

ALTER TABLE conexoes_etapas
  DROP FOREIGN KEY fk_conexoes_origem,
  DROP FOREIGN KEY fk_conexoes_destino,
  ADD CONSTRAINT fk_conexoes_origem_mapa
    FOREIGN KEY (origem_etapa_id, objetivo_id)
    REFERENCES etapas(id, objetivo_id) ON DELETE CASCADE,
  ADD CONSTRAINT fk_conexoes_destino_mapa
    FOREIGN KEY (destino_etapa_id, objetivo_id)
    REFERENCES etapas(id, objetivo_id) ON DELETE CASCADE;
