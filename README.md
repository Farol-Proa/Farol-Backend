<h1 align="center">
  <img src="docs/assets/farol-backend-banner.svg" alt="Farol — Backend" width="960">
</h1>

<p align="center"><strong>API da plataforma Farol para orientação e organização dos estudos.</strong></p>

<p align="center">
  <a href="#arquitetura-em-produção">Arquitetura</a> ·
  <a href="#funcionalidades">Funcionalidades</a> ·
  <a href="#comece-por-aqui">Execução local</a> ·
  <a href="#publicação-da-imagem">Deploy</a> ·
  <a href="#equipe">Equipe</a>
</p>

## Sobre o projeto

O Farol organiza jornadas de aprendizagem como mapas compostos por ilhas (etapas), tópicos de estudos, anotações e tarefas. O backend é o que cuida do armazenamento do conteudo do usuario, autenticação, geração de ilhas e da conexão com os mentores.



## Arquitetura em produção

```mermaid
flowchart LR
    navegador([Navegador])
    vercel["Vercel<br/>Frontend · React e Vite"]
    duckdns["DuckDNS<br/>Domínio da API"]

    subgraph oci["Oracle Cloud Infrastructure · OCI"]
        vm["Instância OCI<br/>Backend · Spring Boot em Docker"]
        banco[("MySQL HeatWave<br/>Banco gerenciado")]
        vm -->|MySQL pela rede privada| banco
    end

    subgraph entrega["Publicação do backend"]
        github["GitHub<br/>Repositório do backend"]
        actions["GitHub Actions<br/>Build da imagem Docker"]
        ghcr["GitHub Container Registry<br/>Imagem versionada"]
        github -->|Push para main ou master| actions
        actions -->|Publica imagem| ghcr
    end

    navegador -->|Carrega o frontend| vercel
    navegador -. Consulta DNS .-> duckdns
    duckdns -. Aponta para o IP público .-> vm
    navegador -->|Chama a API por HTTPS| vm
    ghcr ==>|Instância baixa a imagem com Docker Compose| vm

    classDef cliente fill:#142541,stroke:#426bff,color:#f4f6fc,stroke-width:2px
    classDef luz fill:#ffe352,stroke:#e3bd00,color:#061020,stroke-width:2px
    classDef infra fill:#11203a,stroke:#9cb0d1,color:#f4f6fc,stroke-width:2px
    classDef publicacao fill:#18284c,stroke:#426bff,color:#f4f6fc
    style oci fill:#0b1529,stroke:#426bff,color:#f4f6fc
    style entrega fill:#101b33,stroke:#426bff,color:#f4f6fc
    class navegador,vercel cliente
    class vm luz
    class duckdns,banco infra
    class github,actions,ghcr publicacao
```

- **Acesso ao Farol.** O Vercel entrega o frontend. O navegador executa o React e chama a API por HTTPS no domínio DuckDNS, que resolve para o IP público da instância OCI.
- **Dados.** A API roda em um container Docker na instância e se conecta ao MySQL HeatWave pela rede privada da OCI.
- **Deploy do backend.** O GitHub Actions cria e publica no GHCR uma nova imagem para cada push à `main` ou `master`, identificada pelo commit. Ao atualizar o deploy, a instância baixa a imagem do GHCR e recria o container com Docker Compose.

## Funcionalidades

| Área | O que a API oferece |
| --- | --- |
| **Conta** | Cadastro, login, verificação de e-mail e recuperação de conta. |
| **Mapas de estudo** | Criação e edição de mapas, ilhas, conexões, conteúdo, tópicos e tarefas. |
| **IA e quizzes** | Geração opcional com provedores configuráveis e alternância em caso de falha. O backend valida a resposta antes de salvá-la e mantém os gabaritos no servidor. |
| **Acompanhamento** | Anotações, progresso, sequência de estudos e recursos de mentoria. |

A maioria das rotas exige autenticação. Alguns exemplos são `/api/objetivos`, `/api/etapas/{id}/tarefas`, `/api/notas`, `/api/intensivo` e `/api/mentoria/mentores`.

## Tecnologias

| Camada | Tecnologias |
| --- | --- |
| **Aplicação** | Java 25, Spring Boot 4.1.2, Spring MVC, Spring Security, Bean Validation e Spring Mail |
| **Dados** | Spring Data JPA, MySQL 8.4 no ambiente local, MySQL HeatWave na OCI e Flyway para migrações |
| **Geração por IA** | Gemini, NVIDIA, Z.ai e OpenRouter |
| **Build e entrega** | Maven Wrapper, Docker, Docker Compose, GitHub Actions e GHCR |

## Comece por aqui

### 1. Pré-requisitos

- Git e JDK 25.
- Docker Desktop com o mecanismo Linux iniciado, ou Docker Engine com o plugin Compose.
- PowerShell no Windows para rodar `run-local.ps1`.

O repositório inclui Maven Wrapper (`mvnw` e `mvnw.cmd`), que prepara a versão do Maven usada no projeto.

### 2. Clone e inicie pelo PowerShell

```powershell
git clone https://github.com/Farol-Proa/Farol-Backend.git
cd Farol-Backend
Copy-Item .env.local.example .env.local
.\run-local.ps1
```

O script lê `.env.local`, sobe MySQL e Mailpit pelo `compose.dev.yaml` e inicia o Spring Boot assim que o banco estiver pronto. O Flyway aplica as migrações durante a inicialização.

| Serviço | Endereço local |
| --- | --- |
| **API** | `http://localhost:8080/api` |
| **MySQL** | `127.0.0.1:3309` |
| **Mailpit** | <http://localhost:8025> para consultar e-mails de desenvolvimento, com SMTP em `localhost:1025` |

> [!TIP]
> Para gerar mapas usando um provedor de IA, configure uma chave autorizada no `.env.local`, por exemplo em `AI_GEMINI_API_KEYS`. Para experimentar com dados simulados, defina `AI_MOCK_ENABLED=true`.

### 3. Execute os testes

```powershell
.\run-local.ps1 -Test
```

Esse modo inicia as dependências locais, usa o banco separado `farol_test`, habilita o mock de IA e executa os testes Maven sem chamadas reais a provedores. Para compilar o pacote sem rodar testes:

```powershell
.\mvnw.cmd -DskipTests package
```

## Configuração

O arquivo versionado `.env.local.example` documenta o ambiente local; copie-o para `.env.local` e mantenha segredos apenas no arquivo ignorado pelo Git. A configuração central das propriedades está em `src/main/resources/application.properties`.

| Variável | Finalidade |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Endereço e credenciais do MySQL. |
| `JWT_SECRET`, `HMAC_SECRET` | Segredos usados para autenticação e proteção de tokens; use valores próprios e fortes fora dos exemplos locais. |
| `MAIL_*` | Servidor SMTP; localmente, Mailpit permite inspecionar mensagens de teste. |
| `AI_PROVIDER_ORDER`, `AI_MAX_ATTEMPTS` | Ordem e limite de tentativas do fallback de IA. |
| `AI_GEMINI_*`, `AI_NVIDIA_*`, `AI_ZAI_*`, `AI_OPENROUTER_*` | Chaves, modelos, endpoints e timeouts dos provedores. |
| `AI_MOCK_ENABLED` | Ativa a implementação simulada de IA quando apropriado para testes. |
| `FRONTEND_URL` | Origem do frontend usada nas integrações do backend. |

Listas de chaves ou modelos aceitam valores separados por vírgula. Não coloque credenciais reais em arquivos versionados, issues, logs ou documentação.

## Estrutura principal

```text
src/
├── main/
│   ├── java/com/farol/farol_backend/
│   │   ├── config/       # Segurança e configuração da aplicação
│   │   ├── controller/   # Endpoints HTTP
│   │   ├── dto/          # Contratos de entrada e saída
│   │   ├── model/        # Entidades JPA
│   │   ├── repository/   # Acesso a dados
│   │   └── service/      # Regras de negócio e integrações
│   └── resources/
│       ├── ai/           # Schema canônico de resposta da IA
│       ├── db/migration/ # Migrações Flyway
│       └── application.properties
└── test/                 # Testes automatizados
```

Outros arquivos úteis: `compose.dev.yaml` inicia dependências locais; `compose.yaml` descreve o container de backend para implantação; `Dockerfile` constrói a imagem; `docs/` contém notas operacionais; e `.github/workflows/docker-publish.yml` publica imagens no GHCR.

## Publicação da imagem

O [workflow do GitHub Actions](.github/workflows/docker-publish.yml) publica a imagem `ghcr.io/farol-proa/farol-backend` usando `GITHUB_TOKEN`. A imagem recebe uma tag com o SHA do commit e, na branch padrão, a tag `latest`. Em pull requests, o workflow apenas verifica se a imagem pode ser construída.

Para aplicar a nova imagem na instância OCI, execute na pasta do Docker Compose da VM:

```bash
docker compose pull backend
docker compose up -d --force-recreate backend
```

## Equipe

<!-- Os sete retratos são recortes circulares da foto da equipe; substitua cada arquivo PNG quando receber fotos individuais. -->
<table align="center">
  <tr>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-01.png" width="144" height="144" alt="Foto do integrante 1">
      <br><strong>[Luiz Mairink]</strong>
      <br>Scrummaster
    </td>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-02.png" width="144" height="144" alt="Foto do integrante 2">
      <br><strong>Ruan Garipuna</strong>
      <br>Vendas
    </td>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-03.png" width="144" height="144" alt="Foto do integrante 3">
      <br><strong>Felipe Alejandro</strong>
      <br>Pesquisa de dados
    </td>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-04.png" width="144" height="144" alt="Foto do integrante 4">
      <br><strong>Douglas Santos</strong>
      <br>Product Owner
    </td>
  </tr>
</table>
<table align="center">
  <tr>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-05.png" width="144" height="144" alt="Foto do integrante 5">
      <br><strong>Kaike Franscisco</strong>
      <br>Financeiro
    </td>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-06.png" width="144" height="144" alt="Foto do integrante 6">
      <br><strong>Henzo Britto William</strong>
      <br>Marketing & Documentarias
    </td>
    <td align="center" valign="top" width="200">
      <img src="docs/assets/integrantes/integrante-07.png" width="144" height="144" alt="Foto do integrante 7">
      <br><strong>Breno Estevo</strong>
      <br>Implementação de IA
    </td>
  </tr>
</table>


## Documentação adicional

- [Configuração do banco](docs/database-setup.md)
- [Recuperação de e-mail](docs/EMAIL-RECOVERY.md)
- [Aplicação frontend](https://github.com/Farol-Proa/Farol-Frontend)

---

<p align="center">Projeto em desenvolvimento · <a href="LICENSE">Licença MIT</a></p>
