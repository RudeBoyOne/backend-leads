# Gerenciador de Leads Imobiliários

API REST para centralizar a operação comercial de imobiliárias: captação de leads, distribuição para corretores, acompanhamento do funil de vendas, gestão de imóveis, equipes, filiais e monitoramento IoT de imóveis.

- Repositório backend: <https://github.com/RudeBoyOne/backend-leads>
- Repositório frontend: <https://github.com/RudeBoyOne/frontend-leads>
- Link vídeo: [https://youtu.be/i5pKlFMzwcE?is=PjC3ThHCgRPY072k](https://youtu.be/i5pKlFMzwcE?is=PjC3ThHCgRPY072k)

## Nome do grupo
100esperança

## Nome do projeto

Gerenciador de Leads Imobiliários (`backend-leads`).

## Nome completo dos integrantes

| Integrante | Entidades principais |
| --- | --- |
| Allan Chagas | `PropertySensor`, `SensorMetric` |
| Gabriel Alves | `Property`, `Lead` |
| Lucas Ferreira Nogueira | `RealEstateAgency`, `BranchOffice` |
| Rafael Mateus | `Team`, `Activity` |
| Ygor Lopes Miranda dos Santos | `Role`, `User` |

---

## Tema escolhido

CRM imobiliário com gestão de leads, corretores, imóveis e sensores IoT.

## Descrição do problema resolvido

Imobiliárias recebem leads de portais diferentes, distribuem esses contatos manualmente e perdem o histórico do atendimento. O sistema centraliza a entrada e a distribuição dos leads, registra as interações, organiza equipes e filiais, acompanha o funil de vendas e gera dados para relatórios e insights. Também integra sensores IoT para monitorar temperatura, umidade, luminosidade e bateria dos dispositivos instalados nos imóveis.

---

## Lista de entidades implementadas

| Entidade | Descrição |
| --- | --- |
| `RealEstateAgency` | Imobiliária, com CNPJ, contato e status |
| `BranchOffice` | Filial vinculada a uma imobiliária e a um proprietário |
| `User` | Usuário base da herança `JOINED` |
| `RealEstateAgent` | Corretor, com CRECI e vínculo com filial |
| `Manager` | Gerente de equipe |
| `BranchOwner` | Proprietário de filial |
| `Role` | Perfil de acesso e nível hierárquico |
| `Team` | Equipe comercial, com meta e limite de corretores |
| `TeamAgent` | Vínculo entre equipe e corretor |
| `Lead` | Lead captado, com origem, portal, etapa do funil e corretor responsável |
| `Property` | Imóvel, com preço, tipo, quartos, banheiros e endereço |
| `Activity` | Atividade/compromisso vinculado a lead e imóvel |
| `PropertySensor` | Sensor IoT instalado em um imóvel |
| `SensorMetric` | Leitura individual de temperatura, umidade, luminosidade e bateria |
| `SensorMetricHourly` | Agregação horária das leituras dos sensores |

As chaves compostas `TeamAgentId` e `SensorMetricHourlyId` também estão implementadas.

> `Plan`, `Subscription`, `Portal`, `FunnelStage` e `LeadInteraction` existem como tabelas criadas pelo Flyway, mas não possuem entidade JPA dedicada nesta versão.

---

## Tecnologias

- Kotlin 2.3.21 / JVM 25
- Spring Boot 4.1.1
- Spring Web MVC, Spring Data JPA, Spring Security, Bean Validation
- JWT (JJWT) e OAuth2 Google
- PostgreSQL 16
- Flyway
- MQTT (HiveMQ Client) para integração IoT
- Springdoc OpenAPI/Swagger
- Gradle Wrapper
- Docker e Docker Compose
- JUnit 5, Mockito Kotlin, Testcontainers e JaCoCo

---

## Instruções para execução

### Pré-requisitos

- JDK 25
- Docker e Docker Compose
- Gradle não é necessário: use o wrapper `./gradlew`

### Com Docker Compose

```bash
cp .env.example .env
# Edite o .env com os valores locais

docker network create lead-network
docker compose up -d --build
```

A aplicação sobe em `http://localhost:8080` e o PostgreSQL em `localhost:5432`.

### Sem Docker

Com um PostgreSQL acessível em `localhost:5432`:

```bash
cp .env.example .env
set -a; source .env; set +a
export DB_URL=localhost:5432
./gradlew bootRun
```

### Testes

```bash
./gradlew test
```

O relatório de cobertura é gerado em `build/reports/jacoco/test/html/index.html`.

### Documentação da API

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

---

## Variáveis de ambiente necessárias

Copie `.env.example` para `.env` e ajuste os valores.

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `DB_URL` | Sim | Host e porta do PostgreSQL. Ex.: `postgres:5432` no Compose ou `localhost:5432` local |
| `DB_NAME` | Sim | Nome do banco |
| `DB_USER` | Sim | Usuário do banco |
| `DB_PASSWORD` | Sim | Senha do banco |
| `MAIL_USERNAME` | Sim | Usuário SMTP |
| `MAIL_PASSWORD` | Sim | Senha SMTP |
| `JWT_SECRET` | Sim | Chave HMAC-SHA256 em Base64 com no mínimo 32 bytes (`openssl rand -base64 32`) |
| `GOOGLE_CLIENT_ID` | Sim | Client ID do OAuth2 Google |
| `GOOGLE_CLIENT_SECRET` | Sim | Client Secret do OAuth2 Google |
| `OAUTH2_ISSUER_URI` | Sim | Emissor OAuth2. Ex.: `https://accounts.google.com` |
| `JWT_ISSUER` | Não | Emissor dos tokens locais. Padrão: `http://backend-leads.local` |
| `FRONTEND_URL` | Não | URL de retorno após login Google. Padrão: `http://localhost:3000` |
| `MQTT_ENABLED` | Não | Habilita a integração MQTT. Padrão: `true` |
| `MQTT_BROKER_HOST` | Não | Host do broker MQTT. Padrão: `localhost` |
| `MQTT_BROKER_PORT` | Não | Porta do broker MQTT. Padrão: `9001` |
| `MQTT_SERVER_PATH` | Não | Caminho WebSocket do broker. Padrão: `/mqtt` |
| `MQTT_TOPIC` | Não | Tópico das métricas. Padrão: `100esperanca/metrics/#` |
| `MQTT_CLIENT_ID` | Não | Client ID MQTT. Padrão: `backend-leads` |
| `MQTT_USERNAME` | Não | Usuário do broker MQTT |
| `MQTT_PASSWORD` | Não | Senha do broker MQTT |
| `MQTT_QOS` | Não | QoS das mensagens. Padrão: `1` |

---

## Exemplos de usuários/senhas para teste

Usuário semeado pela migration `V017__seed_system_agency_and_admins.sql`:

| E-mail | Senha | Perfil |
| --- | --- | --- |
| `admin@semesperanca.com.br` | `admin123` | `FULL_ADMIN` |

Login:

```bash
curl -X POST http://localhost:8080/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@semesperanca.com.br","password":"admin123"}'
```

A resposta contém o token JWT para uso no header `Authorization: Bearer <token>`.

Também é possível criar usuários comuns pelo endpoint `POST /register`, informando `name`, `email`, `password` e `realEstateAgencyId`.

---

## Divisão de responsabilidades por integrante

| Integrante | Responsabilidades |
| --- | --- |
| Allan Chagas | Entidades `PropertySensor`, `SensorMetric` e `SensorMetricHourly`; integração MQTT/IoT; migrations das tabelas de sensores |
| Gabriel Alves | Entidades `Property` e `Lead`; CRUD, DTOs, mappers, buscas por título e regras de inferência de imobiliária pelo corretor |
| Lucas Ferreira Nogueira | Entidades `RealEstateAgency` e `BranchOffice`; base do projeto, CRUDs, controllers e services, autenticação com Spring Security/JWT, testes e cobertura |
| Rafael Mateus | Entidades `Team` e `Activity`; `TeamAgent`, CRUD, DTOs, mappers, repositórios com JPQL e migrations de equipes/atividades |
| Ygor Lopes Miranda dos Santos | Entidades `Role` e `User`; subtipos de usuário, autenticação JWT/OAuth2 Google, e-mail, logging, Swagger e testes |

---

## Organização do código

O código está em `src/main/kotlin`, sob o pacote `com.br.semesperanca.backendleads`:

```text
application/   controllers REST, DTOs e mappers
domain/        entidades JPA, repositories e services
configuration/ segurança, exceções, e-mail, Swagger, async e logging
```

As migrations do banco ficam em `src/main/resources/db/migration`.
