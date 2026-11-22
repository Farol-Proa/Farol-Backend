# Farol — Configuração e manutenção do banco de dados

## Flyway no backend

O Flyway é a única estratégia de migração do backend. `spring.jpa.hibernate.ddl-auto=none`
está configurado em `application.properties`, o que impede o Hibernate de criar ou alterar
o schema automaticamente. Toda evolução do schema passa por uma migration Flyway versionada.

## Localização das migrations

As migrations ficam em `src/main/resources/db/migration/`. O Flyway descobre
automaticamente todos os arquivos nesse diretório ao iniciar a aplicação, seguindo
a convenção de nomenclatura `V{versão}__{descrição}.sql`.

O diretório `src/main/resources/db/manual/` contém scripts históricos de upgrade
avulso. Esses arquivos **não estão no classpath de scan do Flyway** e nunca são
executados automaticamente. Consulte a seção "Scripts legados" mais abaixo.

## Migrations atuais (V1–V4)

| Versão | Arquivo | Conteúdo |
|---|---|---|
| V1 | `V1__schema_inicial_farol.sql` | Schema completo inicial: `usuarios` (com `email_verificado`, `versao_seguranca`), `tokens_seguranca`, `objetivos`, `etapas`, `tarefas`, `preferencias_usuario` e tabelas auxiliares de planos, IA, calendário e LGPD |
| V2 | `V2__mapas_conteudo_topicos_conexoes.sql` | Adiciona `posicao_x`, `posicao_y`, `conteudo` a `etapas`; `obrigatoria`, `origem_criacao` a `tarefas`; cria `topicos` e `conexoes_etapas` |
| V3 | `V3__vincular_conexoes_ao_mapa_das_ilhas.sql` | Adiciona chave única composta a `etapas` e substitui FKs simples de `conexoes_etapas` por FKs compostas que garantem que origem e destino pertencem ao mesmo mapa |
| V4 | `V4__criar_notas.sql` | Cria `notas` com suporte a conteúdo JSON, controle de concorrência otimista (`revisao`) e vínculo opcional a mapa ou ilha |

Nunca edite esses arquivos após aplicados. O Flyway armazena o checksum de cada
migration em `flyway_schema_history` e recusa inicialização se detectar divergência.

## Inicializar um banco novo via Flyway (procedimento padrão)

Este é o procedimento correto para qualquer ambiente novo.

1. Criar o schema `farol` no servidor MySQL (apenas o schema, sem tabelas):
   ```sql
   CREATE DATABASE farol CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Garantir que `application.properties` aponta para o servidor correto e que as
   credenciais têm permissão de criação de tabelas.
3. Iniciar a aplicação. O Flyway executará V1 → V2 → V3 → V4 em sequência e
   registrará cada execução em `flyway_schema_history`.
4. Confirmar o resultado:
   ```sql
   SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
   ```
   Esperado: quatro linhas com `success = 1`.

## Trabalhar com um banco já gerenciado pelo Flyway

Se `flyway_schema_history` já existe e V1–V4 estão registradas com `success=true`,
nenhuma ação manual é necessária. A aplicação inicia e o Flyway verifica os
checksums, confirma que não há migrations pendentes e prossegue normalmente.

Nunca aplique scripts SQL manualmente sobre um banco gerenciado pelo Flyway sem
também registrar a mudança como uma migration versionada.

## `banco-atual.sql` — referência de schema consolidado

O arquivo `Farol-Frontend/document/banco-atual.sql` é um snapshot do schema
resultante após todas as migrations V1–V4 aplicadas. Serve como referência de
leitura e para criação manual de bancos em ambientes que não iniciam a aplicação
imediatamente.

**Não é uma migration Flyway.** Executá-lo não cria `flyway_schema_history`.
Se um banco for criado a partir dele, o Flyway tentará aplicar V1 ao iniciar e
falhará com `Table 'usuarios' already exists`.

Para que o Flyway gerencie um banco criado via `banco-atual.sql`, é preciso
estabelecer um baseline — veja a seção "Baseline" abaixo.

## Baseline — quando e como usar

Baseline é um mecanismo para que o Flyway passe a gerenciar um banco existente
sem executar as migrations já aplicadas. Deve ser usado com cautela e apenas após
verificação explícita.

**Quando é apropriado:** um banco foi criado manualmente (por `banco-atual.sql` ou
equivalente), não tem `flyway_schema_history`, e sua estrutura foi confirmada como
equivalente ao schema produzido por V4.

**Quando não usar:**
- Em um banco vazio. Use o procedimento de inicialização via Flyway descrito acima.
- No banco local de desenvolvimento que já tem V1–V4 registradas. O Flyway já gerencia esse banco.
- Em um banco com estrutura diferente da esperada por V4 sem verificação prévia.

**Procedimento:**

1. Confirmar que o banco não tem `flyway_schema_history`:
   ```sql
   SELECT COUNT(*) FROM information_schema.TABLES
   WHERE TABLE_SCHEMA = 'farol' AND TABLE_NAME = 'flyway_schema_history';
   ```
2. Confirmar que as tabelas principais existem e têm as colunas esperadas por V4
   (incluindo `etapas.posicao_x`, `tarefas.obrigatoria`, tabela `notas` com `revisao`).
3. Adicionar temporariamente ao `application.properties` (somente para este start):
   ```properties
   spring.flyway.baselineOnMigrate=true
   spring.flyway.baselineVersion=4
   ```
4. Iniciar a aplicação uma vez. O Flyway criará `flyway_schema_history` e marcará
   V1–V4 como baseline.
5. **Remover imediatamente** as propriedades acima do `application.properties`. Essas
   configurações não devem permanecer ativas; na próxima inicialização, o Flyway
   já encontrará o histórico criado no passo 4.

Nunca use `baselineOnMigrate=true` como configuração permanente. Em um banco vazio,
essa combinação marcaria o baseline sem aplicar as migrations, deixando o schema vazio.

## Criar uma nova migration

1. Verificar qual é a versão mais alta em `flyway_schema_history`:
   ```sql
   SELECT MAX(CAST(version AS UNSIGNED)) FROM flyway_schema_history;
   ```
2. Criar o arquivo `V{n+1}__{descricao_curta}.sql` em `src/main/resources/db/migration/`.
3. Escrever apenas DDL incremental (`ALTER TABLE`, `CREATE TABLE`, `CREATE INDEX`).
   Nunca recriar ou substituir tabelas existentes.
4. Testar em um banco descartável antes de aplicar ao banco de desenvolvimento.
5. Uma vez que o arquivo for commitado e aplicado, não editá-lo. Qualquer correção
   deve ser feita em uma migration nova com versão maior.

## Verificar histórico e checksums

Para confirmar que as migrations aplicadas correspondem exatamente aos arquivos
em `db/migration/`:

```sql
SELECT version, description, checksum, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

Se um checksum divergir do arquivo atual no disco, o Flyway bloqueará a
inicialização. Nesse caso, não execute `flyway repair` sem entender o motivo da
divergência. Edições acidentais nos arquivos de migration são a causa mais comum.

## Scripts legados em `db/manual/`

O arquivo `db/manual/LEGADO__verificacao_email_e_recuperacao_senha.sql` é um
script histórico criado para adicionar as colunas `email_verificado` e
`versao_seguranca` e a tabela `tokens_seguranca` em bancos inicializados com um
schema anterior ao V1 atual.

Desde que V1 já define essas estruturas, esse script não deve ser executado em
nenhum banco gerenciado pelo Flyway com V1 ou superior. Executá-lo causaria erro
de coluna ou tabela duplicada.

Ele é mantido para fins históricos e de rastreabilidade. Consulte os comentários
no próprio arquivo para mais contexto.
