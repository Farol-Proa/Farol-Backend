# Instruções do backend Farol

As instruções da raiz `../AGENTS.md` valem também aqui. Consulte a especificação de implementação e de mapas em `../docs/specifications/`.

- Java/Spring Boot. Controllers definem HTTP, services regras e transações, repositories acesso a dados, models entidades JPA, DTOs contratos externos.
- Validar entradas com Bean Validation e responder erros sem stack traces ou segredos. Não expor entidades JPA diretamente.
- Autenticar com mecanismo configurado e obter identidade do principal autenticado; nunca confiar em `userId` fornecido pelo cliente.
- Autorizar cada recurso aninhado confirmando que pertence ao usuário autenticado, inclusive etapas, tarefas, notas e mapas.
- Usar transações para gravações compostas, particularmente geração e persistência de mapas.
- Flyway é a única estratégia de migração. Criar migrações incrementais e compatíveis com mappings JPA; não usar ddl-auto para alterar schema nem apagar dados.
- IA fica atrás de serviço/provider no backend, com timeout, limite de tentativas, prioridade configurável, fallback controlado e validação antes da persistência. Nunca registrar chaves ou respostas sensíveis.
- Gabaritos de quiz ficam no servidor; receber apenas respostas selecionadas e corrigir no backend.
- Testar services, controllers, validação, transações e autorização entre usuários. Executar testes e build Maven quando a infraestrutura permitir; documentar bloqueios exatos.
