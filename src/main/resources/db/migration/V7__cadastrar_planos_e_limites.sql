-- ==============================================================================
-- FAROL - Migration V7: Cadastrar Planos Padrão e Respectivos Limites
-- Modelo: Freemium (R$ 0,00), Premium Mensal (R$ 14,90), Premium Anual (R$ 99,00)
-- Idempotente: seguro para execução única ou repetida via ON DUPLICATE KEY UPDATE
-- ==============================================================================

-- 1. Inserir ou atualizar os planos padrão na tabela 'planos'
INSERT INTO planos (nome, descricao, preco, moeda, ativo)
VALUES 
  (
    'Freemium',
    'Organize seus objetivos, acompanhe seu progresso e transforme grandes metas em pequenas etapas.',
    0.00,
    'BRL',
    TRUE
  ),
  (
    'PREMIUM MENSAL',
    'Todos os recursos Premium, com pagamento mensal e mais espaço para organizar seus objetivos.',
    14.90,
    'BRL',
    TRUE
  ),
  (
    'PREMIUM ANUAL',
    'Todos os recursos Premium com pagamento anual e melhor custo-benefício.',
    99.00,
    'BRL',
    TRUE
  )
ON DUPLICATE KEY UPDATE 
  descricao = VALUES(descricao),
  preco = VALUES(preco),
  moeda = VALUES(moeda),
  ativo = VALUES(ativo);

-- 2. Inserir ou atualizar os limites de cada plano na tabela 'limites_plano'

-- Plano Freemium: limite de 4 mapas ativos, 10 solicitações de IA/mês e 500.000 tokens/mês
INSERT INTO limites_plano (plano_id, max_objetivos, max_etapas, max_tarefas, max_solicitacoes_ia_mes, max_tokens_ia_mes)
SELECT id, 4, NULL, NULL, 10, 500000
FROM planos WHERE nome = 'Freemium'
ON DUPLICATE KEY UPDATE 
  max_objetivos = 4,
  max_etapas = NULL,
  max_tarefas = NULL,
  max_solicitacoes_ia_mes = 10,
  max_tokens_ia_mes = 500000;

-- Plano Premium Mensal: limite de 8 mapas ativos, 100 solicitações de IA/mês e 5.000.000 tokens/mês
INSERT INTO limites_plano (plano_id, max_objetivos, max_etapas, max_tarefas, max_solicitacoes_ia_mes, max_tokens_ia_mes)
SELECT id, 8, NULL, NULL, 100, 5000000
FROM planos WHERE nome = 'PREMIUM MENSAL'
ON DUPLICATE KEY UPDATE 
  max_objetivos = 8,
  max_etapas = NULL,
  max_tarefas = NULL,
  max_solicitacoes_ia_mes = 100,
  max_tokens_ia_mes = 5000000;

-- Plano Premium Anual: limite de 8 mapas ativos, 100 solicitações de IA/mês e 5.000.000 tokens/mês
INSERT INTO limites_plano (plano_id, max_objetivos, max_etapas, max_tarefas, max_solicitacoes_ia_mes, max_tokens_ia_mes)
SELECT id, 8, NULL, NULL, 100, 5000000
FROM planos WHERE nome = 'PREMIUM ANUAL'
ON DUPLICATE KEY UPDATE 
  max_objetivos = 8,
  max_etapas = NULL,
  max_tarefas = NULL,
  max_solicitacoes_ia_mes = 100,
  max_tokens_ia_mes = 5000000;
