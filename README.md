# order-flow

Sifariş qəbul edən və bildiriş işlərini arxa planda (asinxron) aparan sadə Spring Boot layihəsidir. Əsas məqsəd odur ki, sifariş yaradılanda nə dublikat düşsün, nə də RabbitMQ o an işləmirsə məlumat itsin.

Texnologiyalar: **Java 27**, **Spring Boot 4.1.3**, **PostgreSQL**, **RabbitMQ**, **Docker**.

---

## Necə işləyir?

Axın qısa olaraq belədir:

1. İstifadəçi `POST /api/orders` sorğusu göndərir (başlıqda mütləq `Idempotency-Key` olmalıdır).
2. `order-api` əvvəlcə yoxlayır ki, bu `Idempotency-Key` ilə əvvəl sifariş yaradılıbmı. Yoxdursa, tək bir DB tranzaksiyası içində 3 yerə yazır: `orders`, `idempotency_records` və `outbox_messages`. Və istifadəçiyə dərhal `201 Created` qaytarır.
3. `order-outbox-worker` arxa planda `outbox_messages` cədvəlini yoxlayır, göndərilməmiş event-ləri götürüb RabbitMQ-ya (`orders.created.queue`) atır, sonra da `processed_at` tarixini yazır.
4. `order-notification-worker` RabbitMQ-dan mesajı götürür, əvvəlcə `inbox_messages`-ə baxır ki, bu mesajı əvvəl emal edibmi. Etməyibsə bildirişi işləyir (hazırda loga yazır) və `inbox_messages`-a qeyd edir.
5. Əgər işləyərkən xəta çıxsa, 3 dəfə yenidən yoxlayır (1s, 2s fasilə ilə). Yenə alınmasa, mesajı **`orders.created.dlq`** (Dead Letter Queue) növbəsinə atır ki, sonra araşdırmaq mümkün olsun.

---

## Layihənin hissələri

- **`order-contracts`** — Servislər arasında gəzən ortaq DTO/event sinifləri və RabbitMQ növbə adları.
- **`order-infrastructure`** — DB entity-ləri (`orders`, `idempotency_records`, `outbox_messages`, `inbox_messages`) və repository-lər.
- **`order-api`** — REST API (`POST /api/orders`, `GET /api/orders/{id}`, `GET /health`).
- **`order-outbox-worker`** — Outbox cədvəlindən oxuyub RabbitMQ-ya göndərən worker.
- **`order-notification-worker`** — RabbitMQ-dan oxuyub bildiriş işini görən worker.

---

## Bazadakı cədvəllər nə üçündür?

- **`orders`** — Sifarişlərin özü burada saxlanılır.
- **`idempotency_records`** — Eyni `Idempotency-Key` ilə təkrar sorğu gələndə ikinci sifariş yaratmamaq üçün əvvəlki cavabı burada saxlayırıq.
- **`outbox_messages`** — Sifarişlə eyni anda yazılan event-lərdir. RabbitMQ həmin an sönülü olsa belə event itmir, worker sonra göndərir.
- **`inbox_messages`** — RabbitMQ eyni mesajı təkrar göndərərsə, notification worker iki dəfə işləməsin deyə emal olunmuş mesajların ID-si burada tutulur.

---

## Necə işə salmaq olar?

Layihə qovluğunda Docker-lə qaldırmaq kifayətdir:

```powershell
docker compose up --build -d
```

Servislər qalxandan sonra:
- **API:** `http://localhost:8080/health`
- **RabbitMQ Paneli:** `http://localhost:15673` (`orderflow_user` / `orderflow_password`)
- **PostgreSQL:** `localhost:5433` (baza: `orderflow_db`, user: `orderflow_user`, şifrə: `orderflow_password`)

---

## Test etmək

Sifariş yaratmaq üçün (Postman-a da import edə bilərsiniz):

```bash
curl --location 'http://localhost:8080/api/orders' \
--header 'Content-Type: application/json' \
--header 'Idempotency-Key: order-test-001' \
--data '{
  "customerId": "11111111-1111-1111-1111-111111111111",
  "totalAmount": 149.90
}'
```

Eyni sorğunu eyni `Idempotency-Key` ilə bir də göndərsəniz, bazaya yeni sifariş düşməyəcək — ilk cavabın eynisini qaytaracaq.

### DLQ-nu yoxlamaq üçün
`OrderCreatedListener` içində `simulateFailure`-ı `true` edib (və ya `NOTIFICATION_SIMULATE_FAILURE: "true"` verib) worker-i yenidən qaldırın. Sifariş göndərəndə 3 dəfə retry edib alınmayacaq və mesaj RabbitMQ panelində **`orders.created.dlq`** növbəsində görünəcək.
