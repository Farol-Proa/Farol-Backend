-- Migration V8: Cadastrar provedores e modelos de IA padrao
-- Registra Google/Gemini e Mock para rastreabilidade de consumo e historico de solicitacoes.

INSERT INTO provedores_ia (nome, ativo)
VALUES ('Google', TRUE)
ON DUPLICATE KEY UPDATE ativo = TRUE;

INSERT INTO provedores_ia (nome, ativo)
VALUES ('Mock', TRUE)
ON DUPLICATE KEY UPDATE ativo = TRUE;

INSERT INTO modelos_ia (provedor_id, nome_modelo, ativo)
SELECT p.id, 'gemini-2.5-flash', TRUE
FROM provedores_ia p
WHERE p.nome = 'Google'
ON DUPLICATE KEY UPDATE ativo = TRUE;

INSERT INTO modelos_ia (provedor_id, nome_modelo, ativo)
SELECT p.id, 'mock-pedagogico', TRUE
FROM provedores_ia p
WHERE p.nome = 'Mock'
ON DUPLICATE KEY UPDATE ativo = TRUE;
