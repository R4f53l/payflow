# PayFlow — API de Processamento de Pagamentos

API REST de processamento de pagamentos desenvolvida em **Java 17 + Spring Boot 4**, com foco em **consistência transacional**, **idempotência**, **controle de concorrência**, **segurança stateless (JWT)** e **arquitetura orientada a eventos** com mensageria assíncrona na AWS (**SNS, SQS + DLQ e S3**) emulada localmente via **LocalStack**.

---

## Stack Tecnológica

| Camada | Tecnologia |
| :--- | :--- |
| Linguagem & Runtime | Java 17 |
| Framework Web & Core | Spring Boot 4.1.3 (Spring Framework 7, Jackson 3) |
| Segurança | Spring Security 7 (`STATELESS`), JWT (`com.auth0:java-jwt`, `HMAC256`), `BCrypt` |
| Persistência & Migrations | PostgreSQL 17, Spring Data JPA / Hibernate (`ddl-auto=validate`), Flyway (`V1`–`V5`) |
| Mensageria & Storage (AWS) | Spring Cloud AWS 4.0.0 — SNS, SQS (+ DLQ) e S3 via LocalStack 4.0 |
| Observabilidade & Docs | Spring Boot Actuator (`/actuator/health`), Springdoc OpenAPI / Swagger UI |
| Testes Automatizados | JUnit 5, Mockito, MockMvc e Testcontainers (PostgreSQL 17) |

---

## Arquitetura e Fluxo de Pagamento

O processamento de um pagamento (`POST /api/orders/{id}/pay`) é dividido em **3 fases com transações curtas** (via `TransactionTemplate`) para manter consistência sem travar conexões do banco durante chamadas externas, seguido por um fluxo **assíncrono fan-out (SNS → SQS)** para geração e armazenamento de comprovantes no **S3**:

```mermaid
flowchart LR
    Client["Cliente HTTP (JWT + Idempotency-Key)"] --> API["PayFlow API (OrderController)"]
    API --> F1["Fase 1 - Tx Curta: Valida Idempotency-Key, IDOR, Order -> PROCESSING (@Version)"]
    F1 --> PG[("PostgreSQL 17 (Flyway V1-V5)")]
    F1 --> F2["Fase 2 - Fora de Tx: Gateway de Pagamento"]
    F2 --> F3["Fase 3 - Tx Curta: Order -> PAID / FAILED + Record COMPLETED / FAILED"]
    F3 --> PG
    F3 -. "AFTER_COMMIT" .-> SNS["AWS SNS (payment-events-topic)"]
    SNS -- "RawMessageDelivery" --> SQS["AWS SQS (receipt-generation-queue)"]
    SQS -- "maxReceiveCount = 3" --> DLQ["AWS SQS DLQ (receipt-generation-dlq)"]
    SQS --> Consumer["ReceiptGenerationListener (@SqsListener)"]
    Consumer --> S3["AWS S3 (payflow-receipts)"]
    Consumer --> PG
```

---

## Decisões Arquiteturais

### 1. Defesa em 3 camadas contra cobrança duplicada
- **Idempotência sequencial (`idempotency_keys`):** retentativas de rede com a mesma `Idempotency-Key` retornam a resposta JSON salva (`200 OK`) sem reprocessar o pagamento nem republicar eventos. O vínculo de `order_id` (FK → `orders`) impede a reutilização indevida de uma chave já usada em outro pedido (`422`).
- **Concorrência na mesma chave (`UNIQUE (idempotency_key, user_id)`):** duas requisições simultâneas com a mesma chave colidem na constraint única do PostgreSQL (`409 Conflict`).
- **Concorrência com chaves distintas no mesmo pedido (`@Version` — Optimistic Locking + Máquina de Estados):** a entidade `Order` encapsula suas transições válidas (`PENDING/FAILED → PROCESSING → PAID/FAILED`, sem `setStatus` público). Se duas threads tentarem pagar o mesmo pedido com chaves diferentes simultaneamente, o controle de versão do Hibernate rejeita a segunda com `OptimisticLockingFailureException` (`409 Conflict`).

### 2. Transações curtas em 3 fases (`TransactionTemplate`)
Em vez de um único `@Transactional` abrangendo toda a requisição, o `PaymentService` usa `TransactionTemplate` para delimitar explicitamente:
1. **Fase 1 (Reserva):** valida chave/propriedade e commita `Order=PROCESSING` + `IdempotencyRecord=PROCESSING`.
2. **Fase 2 (Processamento externo):** executa a chamada ao gateway **fora de transação**, evitando esgotar o pool de conexões do PostgreSQL e garantindo tratamento de exceções (`try/catch`) para nunca deixar o pedido preso em `PROCESSING`.
3. **Fase 3 (Finalização):** recarrega as entidades em nova transação (com a `version` atualizada) e commita `PAID`/`COMPLETED` ou `FAILED`/`FAILED`.

### 3. Publicação pós-commit (`@TransactionalEventListener`)
O `PaymentService` publica um evento interno de domínio (`PaymentApprovedEvent`) via `ApplicationEventPublisher`. O `PaymentApprovedEventListener` só envia a mensagem ao tópico SNS na fase `TransactionPhase.AFTER_COMMIT`, eliminando eventos fantasmas em caso de rollback e race conditions de leitura no consumidor.

### 4. Relacionamento `@OneToOne` unidirecional (`Receipt → Order`)
Em JPA/Hibernate, o lado inverso (`mappedBy`) de um `@OneToOne` não suporta carregamento verdadeiramente `LAZY` sem *bytecode enhancement*, gerando o problema clássico de consultas **N+1**. Por isso, apenas `Receipt` referencia `Order` (onde mora a FK `order_id`), e a consulta de comprovantes ocorre por uma rota dedicada (`GET /api/orders/{id}/receipt`).

### 5. Mensageria resiliente (Fan-out, Idempotência e DLQ)
- **SNS → SQS com `RawMessageDelivery=true`:** desacopla o produtor de futuros consumidores (e-mail, nota fiscal, auditoria) e entrega o JSON limpo na fila.
- **Consumidor idempotente (*at-least-once*):** antes de fazer upload no S3, `ReceiptService` verifica se já existe comprovante para aquele `orderId`, complementado pela constraint `UNIQUE (order_id)` na tabela `receipts`.
- **Dead Letter Queue (DLQ):** a fila `receipt-generation-queue` possui `RedrivePolicy` com `maxReceiveCount=3`, redirecionando mensagens com falha recorrente (*poison pills*) para `receipt-generation-dlq`.

### 6. Segurança e Observabilidade
- **Stateless JWT + BCrypt:** filtro `SecurityFilter` valida o token `HMAC256` por requisição e popula o `SecurityContextHolder`.
- **Proteção contra IDOR e enumeração:**
  - Quando a checagem de acesso ocorre *antes* da consulta ao banco (`GET /api/users/{id}`, `GET /api/orders/users/{user_id}`), retorna **`403 Forbidden`**.
  - Quando ocorre *após* carregar o recurso (`GET /api/orders/{id}`, `POST /api/orders/{id}/pay`, `GET /api/orders/{id}/receipt`), retorna **`404 Not Found`** com a mesma mensagem de recurso inexistente, evitando enumeração de UUIDs.
- **Actuator seguro:** `/actuator/health` é público apenas com `{"status":"UP"}`; detalhes internos (`db`, `diskSpace`) ficam restritos a `ROLE_ADMIN` (`management.endpoint.health.show-details=when-authorized` + `roles=ADMIN`).

---

## Análise Crítica: Limitações Conhecidas e Evoluções Futuras

Como projeto voltado a estudo rigoroso de arquitetura backend, vale registrar explicitamente os limites conhecidos da implementação atual e como resolvê-los em ambientes de produção críticos:

1. **Janela de *Dual-Write* após o commit:** se o processo JVM cair *entre* o commit da Fase 3 no PostgreSQL e a chamada de rede ao SNS (ou se o SNS estiver indisponível), o pedido ficará `PAID`, mas o evento de comprovante não será publicado.
   - *Evolução:* adotar o **Transactional Outbox Pattern** (gravar o evento em uma tabela `outbox_events` na mesma transação da Fase 3 e publicá-lo via worker assíncrono ou CDC/Debezium).
2. ***Crash Recovery* de pedidos em `PROCESSING`:** se a JVM sofrer queda abrupta (OOM/SIGKILL) no meio da Fase 2, o pedido e a chave de idempotência permanecerão em `PROCESSING`.
   - *Evolução:* implementar um job de reconciliação periódico que consulta o status real no gateway para pedidos em `PROCESSING` além de um limite de tempo (*timeout*).
3. **Retenção (TTL) de `idempotency_keys`:** atualmente os registros de idempotência não expiram, crescendo indefinidamente.
   - *Evolução:* política de expiração/arquivamento (ex.: 24h a 7 dias) via job agendado ou camada híbrida com Redis.
4. **Cobertura de testes com LocalStack real e CI/CD:** os testes de integração validam HTTP, JWT, PostgreSQL/Flyway e a invocação pós-commit do `SnsTemplate` (mockado via `@MockitoBean`).
   - *Evolução:* adicionar `LocalStackContainer` nos testes de integração para validar o ciclo SNS → SQS → S3 de ponta a ponta e pipeline de CI no GitHub Actions.

---

## Endpoints da API

| Método | Rota | Acesso | Descrição |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/users` | Público | Cadastra novo usuário (`ROLE_USER`) |
| `GET` | `/api/users` | `ROLE_ADMIN` | Lista todos os usuários |
| `GET` | `/api/users/{id}` | Autenticado (próprio ou `ADMIN`) | Busca usuário por ID |
| `POST` | `/api/auth/login` | Público | Autentica credenciais e retorna JWT |
| `POST` | `/api/orders` | Autenticado | Cria um pedido (`PENDING`) para o usuário autenticado |
| `GET` | `/api/orders/{id}` | Autenticado (dono) | Consulta pedido por ID |
| `GET` | `/api/orders/users/{user_id}` | Autenticado (próprio ou `ADMIN`) | Lista pedidos de um usuário |
| `POST` | `/api/orders/{id}/pay` | Autenticado (dono) + `Idempotency-Key` | Processa pagamento idempotente |
| `GET` | `/api/orders/{id}/receipt` | Autenticado (dono) | Retorna metadados e URL S3 do comprovante |
| `GET` | `/actuator/health` | Público (detalhes só `ADMIN`) | Healthcheck da aplicação e banco |

---

## Como Executar Localmente

### Pré-requisitos
- **Java 17+**
- **Docker** e **Docker Compose**

### 1. Configurar variáveis de ambiente
Copie o arquivo de exemplo e defina uma chave secreta para assinatura dos tokens JWT:
```bash
cp .env.example .env
```

### 2. Subir PostgreSQL 17 e LocalStack (S3, SNS, SQS + DLQ)
```bash
docker compose up -d
```
Na inicialização, o script `localstack-init/init-aws.sh` cria automaticamente:
- Bucket S3: `payflow-receipts`
- Tópico SNS: `payment-events-topic`
- Fila SQS: `receipt-generation-queue` (inscrita no tópico com `RawMessageDelivery=true` e `RedrivePolicy` apontando para a DLQ após 3 falhas)
- Dead Letter Queue: `receipt-generation-dlq`

### 3. Executar a aplicação
```bash
./mvnw spring-boot:run
```
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Healthcheck:** `http://localhost:8080/actuator/health`

### 4. Executar a suíte de testes automatizados
```bash
./mvnw test
```
Executa:
- **Testes unitários** (`OrderTest`, `PaymentServiceTest`) — máquina de estados, idempotência e proteção contra IDOR com JUnit 5 + Mockito.
- **Testes de integração** (`PayflowApplicationTests`, `PaymentIntegrationTest`) — contexto completo + Flyway (`V1`–`V5`) + PostgreSQL 17 real via **Testcontainers** + `MockMvc`.
