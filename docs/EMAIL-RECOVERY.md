# E-mail de confirmação e recuperação de senha

## Schema do banco

O Flyway gerencia o schema do backend. As colunas `email_verificado` e
`versao_seguranca` na tabela `usuarios`, e a tabela `tokens_seguranca`, fazem
parte de `V1__schema_inicial_farol.sql` e são criadas automaticamente em qualquer
banco inicializado pelo Flyway.

Não execute manualmente o script `db/manual/LEGADO__verificacao_email_e_recuperacao_senha.sql`
em bancos gerenciados pelo Flyway com V1 ou superior. Essas estruturas já existem
e a execução causaria erro de coluna ou tabela duplicada.

Para dúvidas sobre inicialização e manutenção do banco, consulte
`docs/database-setup.md`.

## Configuração SMTP

As credenciais e parâmetros de envio são fornecidos exclusivamente por variáveis
de ambiente. Nenhum valor real deve ser colocado em código ou documentação.

| Variável de ambiente | Uso |
|---|---|
| `MAIL_HOST` | Servidor SMTP |
| `MAIL_PORT` | Porta SMTP |
| `MAIL_USERNAME` | Usuário de autenticação SMTP |
| `MAIL_PASSWORD` | Senha de autenticação SMTP |
| `MAIL_FROM` | Endereço remetente |
| `MAIL_AUTH` | Habilitar autenticação SMTP (`true`/`false`) |
| `MAIL_STARTTLS` | Habilitar STARTTLS (`true`/`false`) |
| `FRONTEND_URL` | URL base do frontend, usada para montar os links nos e-mails |

Em desenvolvimento local, um servidor SMTP local como
[Mailpit](https://github.com/axllent/mailpit) permite receber e inspecionar os
e-mails sem usar uma conta real. Exemplo de configuração com Mailpit:

```
MAIL_HOST=localhost
MAIL_PORT=1025
MAIL_AUTH=false
MAIL_STARTTLS=false
FRONTEND_URL=http://localhost:5173
```

Nenhum valor padrão com credencial real deve ser colocado em `application.properties`.

## Comportamento dos tokens

- Tokens de confirmação de e-mail expiram em 24 horas.
- Tokens de redefinição de senha expiram em 1 hora.
- Ambos são gerados com 32 bytes aleatórios (`SecureRandom`), transmitidos apenas
  por e-mail, e armazenados no banco exclusivamente como hash SHA-256.
- Uma nova solicitação invalida tokens ativos do mesmo tipo para o mesmo usuário.
- Reenvios e solicitações de recuperação são limitados a cinco por usuário em
  janela de uma hora.
- A API responde de forma neutra à solicitação de recuperação para não revelar se
  o endereço está cadastrado.
- A redefinição de senha incrementa `versao_seguranca`, invalidando todos os JWTs
  emitidos anteriormente para a conta.
