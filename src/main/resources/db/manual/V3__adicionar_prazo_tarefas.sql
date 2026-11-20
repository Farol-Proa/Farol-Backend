-- Adiciona a coluna prazo na tabela tarefas para vínculo com o calendário do usuário
ALTER TABLE tarefas
    ADD COLUMN prazo DATE NULL;
