# E-mail de confirmação e recuperação de senha

Antes de iniciar a versão atualizada da API, aplique uma vez a migration
`src/main/resources/db/manual/V2__verificacao_email_e_recuperacao_senha.sql`
no banco `farol`. O backend usa `spring.jpa.hibernate.ddl-auto=none` e não tem
um gerenciador automático de migrations. A migration mantém os usuários já
cadastrados verificados e novos cadastros são criados como não verificados.

Configure o SMTP e a URL pública do frontend por variáveis de ambiente:

| Variável | Exemplo local |
| --- | --- |
| `MAIL_HOST` | `localhost` (Mailpit) |
| `MAIL_PORT` | `1025` |
| `MAIL_USERNAME` | vazio no Mailpit |
| `MAIL_PASSWORD` | vazio no Mailpit |
| `MAIL_FROM` | `no-reply@farol.local` |
| `FRONTEND_URL` | `http://localhost:5173` |

O token de confirmação expira em 24 horas e o de redefinição em 1 hora. Os
tokens são aleatórios, enviados apenas no e-mail e armazenados no banco como
hash SHA-256. Reenvios e recuperações são limitados a cinco solicitações por
usuário em uma janela de uma hora. A API sempre responde de forma neutra na
solicitação de recuperação para não revelar se o endereço está cadastrado.

Depois de aplicar a migration e configurar um servidor SMTP, inicie a API e o
frontend. Em desenvolvimento, um servidor local como Mailpit permite conferir
as mensagens sem usar uma conta SMTP real.
