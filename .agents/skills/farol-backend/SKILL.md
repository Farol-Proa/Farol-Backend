---
name: farol-backend
description: Orientacoes tecnicas especificas do backend Farol com Java, Spring Boot, seguranca, APIs REST e MySQL. Use depois de farol-project-context em tarefas no Farol-Backend.
---

# Farol Backend

## Precedencia
Leia primeiro .agents/skills/farol-project-context/SKILL.md. Esta Skill complementa as regras aprovadas do produto; nao as substitui. Se houver conflito, reporte os arquivos e trechos, siga o contexto Farol para decisoes aprovadas e solicite definicao da equipe para decisoes pendentes.

## Stack e arquitetura observadas
- Java 25 e Spring Boot 4.x; confirme pom.xml antes de alterar versoes.
- Spring Web MVC, Spring Security, OAuth2 Resource Server/JWT, Spring Data JPA, Hibernate, Bean Validation e MySQL.
- Pacotes em src/main/java/com/farol/farol_backend separados em controller, service, repository, model, dto, config e security.
- Mantenha HTTP e orquestracao nos Controllers, regras de negocio nos Services, acesso a dados nos Repositories, persistencia nas entidades e contratos de entrada/saida nos DTOs.
- Use os relacionamentos e verificacoes de propriedade existentes. Nao confiar em IDs fornecidos pelo cliente para autorizar acesso.

## REST, validacao e erros
- Confira controllers, DTOs e frontend antes de assumir endpoint, status HTTP, nomes de campos ou payloads.
- Use Bean Validation e o tratamento de excecoes existente. Evite expor detalhes internos ou credenciais em respostas e logs.
- Proteja endpoints privados com a configuracao de seguranca existente e valide JWT/permissao no servidor.
- Nao altere escopo de CSRF, CORS ou autorizacao sem avaliar os fluxos e registrar o impacto.

## MySQL, esquema e datas
- A aplicacao usa Spring Data JPA/Hibernate e configura ddl-auto=none. Scripts em src/main/resources/db/manual sao manuais; nao assumir migracao automatica nem executar DDL sem autorizacao.
- Antes de alterar tabelas, confirmar nome da tabela, coluna atual, ambiente e script aplicavel; preservar dados.
- Para prazo de tarefa, use LocalDate e preserve YYYY-MM-DD como data civil, sem conversao para timestamp ou fuso no transporte REST.
- Prazo e opcional; aceitar null conforme o contrato atual.

## Testes
- Existem testes de unidade/servico e testes de integracao Spring em src/test/java.
- Use ./mvnw test no Unix ou .\mvnw.cmd test no Windows, de acordo com o ambiente. Se o wrapper falhar, descreva o erro e use Maven instalado apenas quando disponivel.
- Diferencie teste unitario, teste de integracao e validacao manual do sistema completo. Nao declare um fluxo de navegador/DB validado apenas por testes de service.
- Veja AGENTS.md para as instrucoes permanentes do repositorio.