# FulfillX

**FulfillX** — распределённая event-driven платформа для обработки заказов, построенная на Java и Spring.

Проект имитирует backend современной системы fulfillment: от создания заказа и резервирования товаров до оплаты и передачи заказа в службу доставки.

Основная цель проекта — реализовать **отказоустойчивую микросервисную архитектуру** с асинхронным взаимодействием сервисов, гарантированной обработкой событий, идемпотентностью и наблюдаемостью системы.

Проект создаётся как production-like backend для практического изучения и демонстрации современных подходов к разработке распределённых систем.

---

## 🎯 Основные цели

Проект должен продемонстрировать:

* разработку микросервисной архитектуры на Java;
* взаимодействие сервисов через REST и Apache Kafka;
* работу с транзакциями и согласованностью данных;
* построение event-driven архитектуры;
* реализацию Saga Pattern;
* использование Transactional Outbox Pattern;
* идемпотентную обработку сообщений;
* retry-механизмы и Dead Letter Queue;
* отказоустойчивость сервисов;
* distributed locking;
* caching;
* rate limiting;
* мониторинг и distributed tracing;
* нагрузочное тестирование;
* контейнеризацию и запуск всей системы в Docker;
* автоматизированное тестирование с Testcontainers.

---

# 🏗 Архитектура

На первом этапе система состоит из следующих сервисов:

```text
                         ┌───────────────┐
                         │    Client     │
                         └───────┬───────┘
                                 │
                         ┌───────▼───────┐
                         │  API Gateway  │
                         └───────┬───────┘
                                 │
             ┌───────────────────┼───────────────────┐
             │                   │                   │
      ┌──────▼──────┐     ┌──────▼──────┐     ┌──────▼──────┐
      │ Auth Service│     │Order Service│     │ User Service│
      └─────────────┘     └──────┬──────┘     └─────────────┘
                                 │
                              Kafka
                                 │
             ┌───────────────────┼───────────────────┐
             │                   │                   │
      ┌──────▼───────┐    ┌──────▼──────┐    ┌───────▼──────┐
      │   Inventory  │    │   Payment   │    │   Delivery   │
      │    Service   │    │   Service   │    │    Service   │
      └──────┬───────┘    └─────────────┘    └──────────────┘
             │
             │
       PostgreSQL
             │
             ▼
          Outbox
             │
             ▼
           Kafka
             │
             ▼
      ┌──────────────┐
      │ Audit Service│
      └──────┬───────┘
             │
          MongoDB


 ┌─────────────────────────────────────────────────────────┐
 │                    Infrastructure                       │
 │                                                         │
 │ Redis │ Kafka │ PostgreSQL │ MongoDB │ Prometheus       │
 │ Grafana │ Jaeger │ Docker │ Testcontainers              │
 └─────────────────────────────────────────────────────────┘
```

---

# 🧩 Сервисы

## API Gateway

Единая точка входа в систему.

Responsibilities:

* routing запросов;
* authentication;
* authorization;
* rate limiting;
* correlation ID;
* базовое request logging;
* защита внутренних сервисов от прямого доступа.

---

## Auth Service

Отвечает за аутентификацию пользователей.

Основные возможности:

* регистрация;
* login;
* JWT access tokens;
* refresh tokens;
* logout;
* управление ролями и правами доступа.

Основные роли:

```text
CUSTOMER
ADMIN
```

---

## User Service

Отвечает за данные пользователей.

Основные данные:

```text
User
 ├── id
 ├── email
 ├── name
 ├── status
 └── createdAt
```

Auth Service отвечает за authentication, а User Service — за пользовательские данные.

---

## Order Service

Центральный сервис системы.

Отвечает за:

* создание заказов;
* получение информации о заказе;
* изменение статуса;
* отмену заказа;
* запуск процесса fulfillment;
* публикацию domain events.

Пример жизненного цикла:

```text
CREATED
   ↓
RESERVING
   ↓
RESERVED
   ↓
PAYING
   ↓
PAID
   ↓
PROCESSING
   ↓
SHIPPED
   ↓
DELIVERED
```

Возможные ошибки:

```text
INVENTORY_FAILED
PAYMENT_FAILED
DELIVERY_FAILED
CANCELLED
```

---

## Inventory Service

Отвечает за наличие товаров и резервирование.

Основные операции:

* получение информации о товаре;
* проверка наличия;
* резервирование товара;
* подтверждение резервирования;
* освобождение резерва;
* изменение количества товара.

Пример:

```text
available = 10
reserved  = 0

Reserve 3

available = 7
reserved  = 3
```

Особое внимание уделяется конкурентному доступу и предотвращению overselling.

---

## Payment Service

Отвечает за обработку платежей.

На первом этапе используется внутренний mock payment provider.

Система должна поддерживать различные результаты:

```text
SUCCESS
DECLINED
TIMEOUT
TEMPORARY_ERROR
```

Payment Service должен корректно работать при:

* повторной доставке Kafka-сообщения;
* timeout;
* временной недоступности внешнего сервиса;
* повторной попытке оплаты.

---

## Delivery Service

Отвечает за создание и управление доставкой.

Основные операции:

* создание delivery;
* получение статуса доставки;
* изменение статуса;
* имитация отправки;
* обработка ошибок доставки.

Пример:

```text
CREATED
   ↓
PROCESSING
   ↓
SHIPPED
   ↓
IN_TRANSIT
   ↓
DELIVERED
```

---

## Audit Service

Сервис аудита системы.

Получает события из Kafka и сохраняет историю операций.

Пример записи:

```json
{
  "eventId": "uuid",
  "eventType": "PAYMENT_COMPLETED",
  "aggregateId": "order-id",
  "timestamp": "2026-08-31T12:00:00Z",
  "service": "payment-service"
}
```

Audit Service использует MongoDB для хранения event history.

---

# 📨 Event-Driven Architecture

Основное асинхронное взаимодействие между бизнес-сервисами осуществляется через Apache Kafka.

Примеры событий:

```text
OrderCreated
OrderCancelled

InventoryReservationRequested
InventoryReserved
InventoryReservationFailed
InventoryReleased

PaymentRequested
PaymentCompleted
PaymentFailed

DeliveryRequested
DeliveryCreated
DeliveryFailed
```

Каждое событие должно содержать минимум:

```json
{
  "eventId": "uuid",
  "eventType": "OrderCreated",
  "timestamp": "2026-08-31T12:00:00Z",
  "correlationId": "uuid",
  "aggregateId": "uuid",
  "version": 1,
  "payload": {}
}
```

---

# 🔄 Saga Pattern

Процесс создания заказа реализуется как распределённая Saga.

Пример:

```text
OrderCreated
     │
     ▼
Reserve Inventory
     │
     ├── FAILED ──────────────► Cancel Order
     │
     ▼
Inventory Reserved
     │
     ▼
Process Payment
     │
     ├── FAILED ──────────────► Release Inventory
     │                              │
     │                              ▼
     │                         Cancel Order
     │
     ▼
Payment Completed
     │
     ▼
Create Delivery
     │
     ▼
Order Processing
```

Система должна поддерживать **compensating actions** для восстановления согласованного состояния при ошибках.

---

# 📦 Transactional Outbox

Для критически важных событий используется Transactional Outbox Pattern.

Пример:

```text
BEGIN TRANSACTION

    INSERT INTO orders (...)

    INSERT INTO outbox_events (...)

COMMIT
```

После этого отдельный publisher отправляет событие в Kafka:

```text
PostgreSQL
     │
     ▼
outbox_events
     │
     ▼
Outbox Publisher
     │
     ▼
Kafka
```

Это позволяет избежать ситуации, когда транзакция БД успешно завершилась, но публикация Kafka-события потерпела неудачу.

---

# 🔁 Надёжность обработки сообщений

Kafka consumers должны поддерживать:

* idempotent processing;
* retries;
* exponential backoff;
* Dead Letter Queue;
* обработку duplicate events;
* manual replay событий.

Пример:

```text
Event
  │
  ▼
Consumer
  │
  ├── SUCCESS ───────► ACK
  │
  └── ERROR
        │
        ▼
      Retry #1
        │
        ▼
      Retry #2
        │
        ▼
      Retry #3
        │
        ▼
       DLQ
```

---

# 🔐 Idempotency

Каждая операция, которая может быть выполнена повторно, должна быть идемпотентной.

Например:

```text
PaymentRequested
PaymentRequested
PaymentRequested
```

не должна приводить к трём платежам.

Для этого используется уникальный `eventId` / `idempotencyKey`.

Redis может использоваться для быстрого хранения idempotency keys, а критически важные гарантии должны дополнительно обеспечиваться на уровне PostgreSQL.

---

# ⚡ Redis

Redis используется для нескольких задач.

### Cache

```text
product:{id}
user:{id}
```

### Distributed Lock

```text
inventory:lock:{productId}
```

### Idempotency

```text
idempotency:{eventId}
```

### Rate Limiting

Ограничение количества запросов от одного клиента.

---

# 🗄 Databases

## PostgreSQL

Используется для transactional business data.

Основные сущности:

```text
users
orders
order_items
products
inventory
inventory_reservations
payments
deliveries
outbox_events
```

Требования:

* Flyway migrations;
* transactions;
* proper indexes;
* optimistic locking;
* constraint-based data integrity;
* connection pooling.

---

## MongoDB

Используется для Audit Service.

MongoDB хранит:

* историю событий;
* audit records;
* технические metadata;
* историю изменения состояния заказов.

MongoDB не используется вместо PostgreSQL для transactional business data.

---

# 🛡 Отказоустойчивость

Система должна корректно работать при отказе отдельных компонентов.

Примеры сценариев:

### Kafka временно недоступна

Сервисы не должны терять уже сохранённые события.

### Payment Service недоступен

Заказы остаются в промежуточном состоянии и продолжают обработку после восстановления сервиса.

### Redis недоступен

Критические бизнес-операции не должны терять данные только из-за отсутствия cache.

### Delivery Service недоступен

Order Service не должен блокироваться бесконечными синхронными запросами.

### Consumer перезапустился

Kafka должна позволить продолжить обработку с корректного offset.

---

# 🔌 Resilience

Для взаимодействия сервисов должны использоваться:

* timeouts;
* retries;
* exponential backoff;
* circuit breakers;
* bulkheads;
* fallback mechanisms там, где они действительно допустимы.

Для реализации resilience-механизмов предполагается использование Resilience4j.

---

# 📊 Observability

Система должна иметь полноценную наблюдаемость.

### Metrics

Prometheus.

Примеры:

```text
orders_created_total
orders_completed_total
orders_failed_total

payments_total
payments_failed_total

kafka_consumer_lag
http_request_duration
http_requests_total
```

### Dashboards

Grafana.

Основные показатели:

* throughput;
* latency;
* error rate;
* Kafka consumer lag;
* database connections;
* JVM metrics;
* Redis metrics.

### Distributed Tracing

OpenTelemetry + Jaeger.

Каждый запрос должен иметь возможность проследить путь:

```text
API Gateway
    ↓
Order Service
    ↓
Kafka
    ↓
Inventory Service
    ↓
Kafka
    ↓
Payment Service
```

---

# 🧪 Testing

Проект должен иметь несколько уровней тестирования.

### Unit tests

Тестирование бизнес-логики отдельных компонентов.

### Integration tests

Проверка взаимодействия:

```text
Service
  ↓
PostgreSQL
  ↓
Kafka
  ↓
Redis
```

### Testcontainers

Для integration tests используются реальные контейнеры:

```text
PostgreSQL
Kafka
Redis
MongoDB
```

### Failure tests

Отдельно тестируются сценарии:

* Kafka unavailable;
* database unavailable;
* Redis unavailable;
* duplicate events;
* consumer restart;
* payment timeout;
* payment failure;
* delivery failure.

---

# 📈 Load Testing

Необходимо проверить систему под высокой нагрузкой.

Целевые сценарии:

```text
100 requests/sec
500 requests/sec
1 000 requests/sec
```

Необходимо измерять:

* average latency;
* p95 latency;
* p99 latency;
* throughput;
* error rate;
* Kafka lag;
* database load.

Отдельно проверяется поведение системы при падении одного из сервисов во время нагрузки.

---

# 🐳 Infrastructure

Локальный запуск системы должен осуществляться через Docker Compose.

Минимальная инфраструктура:

```text
PostgreSQL
Redis
Kafka
MongoDB
Prometheus
Grafana
Jaeger
```

Все сервисы приложения должны запускаться независимо.

---

# 🔒 Security

Необходимо реализовать:

* JWT authentication;
* role-based authorization;
* password hashing;
* refresh token rotation;
* endpoint-level authorization;
* внутреннюю защиту service-to-service communication;
* validation входных данных;
* rate limiting.

---

# 🛠 Technology Stack

### Backend

* Java 21+
* Spring Boot
* Spring Core
* Spring MVC
* Spring Security
* Spring Data JPA
* Spring Kafka
* Spring Data Redis

### Databases

* PostgreSQL
* MongoDB
* Redis

### Messaging

* Apache Kafka

### Resilience

* Resilience4j

### Observability

* Spring Boot Actuator
* Prometheus
* Grafana
* OpenTelemetry
* Jaeger

### Testing

* JUnit
* Mockito
* Testcontainers

### Infrastructure

* Docker
* Docker Compose

### Database migrations

* Flyway

---

# 📋 Основные этапы разработки

## Phase 1 — Project foundation

* [ ] Создать Git repository
* [ ] Определить структуру проекта
* [ ] Настроить Java / Spring Boot
* [ ] Настроить Docker Compose
* [ ] Поднять PostgreSQL
* [ ] Поднять Kafka
* [ ] Поднять Redis
* [ ] Поднять MongoDB
* [ ] Настроить Flyway
* [ ] Настроить базовое логирование

---

## Phase 2 — Authentication & Users

* [ ] Auth Service
* [ ] User Service
* [ ] Registration
* [ ] Login
* [ ] JWT
* [ ] Refresh tokens
* [ ] Roles
* [ ] Authorization

---

## Phase 3 — Orders

* [ ] Order Service
* [ ] Order CRUD
* [ ] Order lifecycle
* [ ] Order validation
* [ ] Order events
* [ ] PostgreSQL transactions

---

## Phase 4 — Inventory

* [ ] Inventory Service
* [ ] Product stock
* [ ] Reservation mechanism
* [ ] Concurrent access protection
* [ ] Redis caching
* [ ] Distributed locking
* [ ] Inventory events

---

## Phase 5 — Payments

* [ ] Payment Service
* [ ] Mock payment provider
* [ ] Payment lifecycle
* [ ] Idempotency
* [ ] Retry mechanism
* [ ] Payment events

---

## Phase 6 — Delivery

* [ ] Delivery Service
* [ ] Delivery lifecycle
* [ ] Delivery events
* [ ] Failure simulation

---

## Phase 7 — Saga

* [ ] Define Saga workflow
* [ ] Implement distributed transaction flow
* [ ] Implement compensating actions
* [ ] Handle partial failures
* [ ] Handle duplicate events
* [ ] Test recovery scenarios

---

## Phase 8 — Outbox & Reliable Messaging

* [ ] Implement Transactional Outbox
* [ ] Outbox publisher
* [ ] Kafka consumers
* [ ] Retry topics
* [ ] DLQ
* [ ] Event replay
* [ ] Idempotent consumers

---

## Phase 9 — Resilience

* [ ] Timeouts
* [ ] Retry policies
* [ ] Circuit breakers
* [ ] Bulkheads
* [ ] Failure scenarios
* [ ] Service recovery

---

## Phase 10 — Audit

* [ ] Audit Service
* [ ] Kafka event consumer
* [ ] MongoDB storage
* [ ] Order history API
* [ ] Event search

---

## Phase 11 — Observability

* [ ] Actuator
* [ ] Prometheus metrics
* [ ] Grafana dashboards
* [ ] OpenTelemetry
* [ ] Jaeger
* [ ] Correlation IDs
* [ ] Structured logging

---

## Phase 12 — Testing

* [ ] Unit tests
* [ ] Integration tests
* [ ] Testcontainers
* [ ] Kafka integration tests
* [ ] Failure tests
* [ ] Idempotency tests
* [ ] Concurrency tests

---

## Phase 13 — Load Testing

* [ ] Configure load testing environment
* [ ] Test normal load
* [ ] Test peak load
* [ ] Test Kafka lag
* [ ] Test database bottlenecks
* [ ] Test service failure under load
* [ ] Analyze p95/p99 latency

---

# 🎯 Definition of Done

Проект считается завершённым, если:

* все основные сервисы работают независимо;
* сервисы взаимодействуют через Kafka там, где это необходимо;
* критические операции используют PostgreSQL transactions;
* реализован Transactional Outbox;
* реализована Saga;
* Kafka consumers идемпотентны;
* присутствуют retry и DLQ;
* реализованы circuit breakers;
* Redis используется для cache/coordination;
* Audit Service сохраняет историю событий в MongoDB;
* система имеет metrics, logs и distributed tracing;
* весь проект запускается через Docker Compose;
* integration tests используют Testcontainers;
* система выдерживает заданную нагрузку;
* протестированы сценарии отказа отдельных сервисов;
* документация описывает архитектуру и ключевые технические решения.

---

# 🚧 Future Improvements

Следующие возможности сознательно не входят в первую версию:

* Warehouse Service;
* Kubernetes;
* service mesh;
* полноценный внешний payment provider;
* полноценная система доставки;
* WebSocket notifications;
* frontend;
* multi-region deployment;
* geo-distributed Kafka;
* advanced autoscaling.

Они могут быть добавлены после завершения основной версии проекта.
