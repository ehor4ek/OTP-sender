# OTP Service

Бэкенд-сервис для защиты операций с помощью одноразовых кодов (OTP).

## Технологии

- **Java 17**
- **Maven** (сборка)
- **PostgreSQL 17** (база данных, доступ через JDBC)
- **`com.sun.net.httpserver`** (HTTP-сервер)
- **JWT (jjwt)** (аутентификация)
- **BCrypt (jbcrypt)** (хэширование паролей)
- **Jakarta Mail / Angus Mail** (отправка по Email)
- **jsmpp** (отправка SMS через SMPP-эмулятор)
- **Logback / SLF4J** (логирование)

---

## Быстрый старт

### 1. Создать базу данных PostgreSQL

```sql
CREATE DATABASE otpservice;
```

### 2. Настроить подключение

В файле `src/main/resources/application.properties`:

```properties
server.port=8080
db.url=jdbc:postgresql://localhost:5432/otpservice
db.username=postgres
db.password=postgres
jwt.secret=your-very-long-secret-key-at-least-256-bits-long
jwt.expiration.minutes=60
```

> Схема базы данных (`schema.sql`) применяется автоматически при запуске.

### 3. Настроить Email

В `src/main/resources/email.properties` укажите реальные или эмуляторные данные SMTP:

```properties
email.username=your_email@example.com
email.password=your_app_password
email.from=your_email@example.com
mail.smtp.host=smtp.gmail.com
mail.smtp.port=587
mail.smtp.auth=true
mail.smtp.starttls.enable=true
```

> Для тестирования можно использовать [Mailpit](https://github.com/axllent/mailpit) или [MailHog](https://github.com/mailhog/MailHog) как локальный SMTP-эмулятор.

### 4. Настроить SMS (SMPP-эмулятор)

Скачайте и запустите [SMPPsim](http://www.seleniumsoftware.com/user-guide.htm).  
В `src/main/resources/sms.properties`:

```properties
smpp.host=localhost
smpp.port=2775
smpp.system_id=smppclient1
smpp.password=password
smpp.system_type=OTP
smpp.source_addr=OTPService
```

### 5. Сборка и запуск

```bash
mvn clean package
java -jar target/otp-service-1.0-SNAPSHOT-jar-with-dependencies.jar
```

---

## API

### Аутентификация

Все эндпоинты кроме `/auth/*` требуют заголовок:
```
Authorization: Bearer <JWT_TOKEN>
```

---

### Регистрация пользователя

**POST /auth/register**

```json
{
  "login": "alice",
  "password": "secret123",
  "role": "USER"
}
```

> Роли: `USER` или `ADMIN`. Зарегистрировать второго администратора невозможно.

Ответ `201`:
```json
{ "id": 1, "login": "alice", "role": "USER" }
```

---

### Логин

**POST /auth/login**

```json
{ "login": "alice", "password": "secret123" }
```

Ответ `200`:
```json
{ "token": "<JWT>" }
```

---

### Генерация OTP-кода *(только USER)*

**POST /otp/generate**

```json
{
  "operationId": "transfer-42",
  "channel": "EMAIL",
  "destination": "alice@example.com"
}
```

Каналы: `EMAIL`, `SMS`, `FILE`  
Поле `destination` не требуется при `channel: FILE`.

Ответ `201`:
```json
{
  "operationId": "transfer-42",
  "status": "ACTIVE",
  "expiresAt": "2024-01-01T12:05:00"
}
```

---

### Валидация OTP-кода *(только USER)*

**POST /otp/validate**

```json
{
  "code": "483920",
  "operationId": "transfer-42"
}
```

Ответ `200`:
```json
{ "valid": true, "message": "Code validated successfully" }
```

---

### Получить конфигурацию OTP *(только ADMIN)*

**GET /admin/config**

Ответ `200`:
```json
{ "codeLength": 6, "ttlSeconds": 300 }
```

---

### Обновить конфигурацию OTP *(только ADMIN)*

**PUT /admin/config**

```json
{ "codeLength": 8, "ttlSeconds": 120 }
```

---

### Список пользователей *(только ADMIN)*

**GET /admin/users**

Ответ `200`:
```json
[
  { "id": 1, "login": "alice", "role": "USER" }
]
```

---

### Удалить пользователя *(только ADMIN)*

**DELETE /admin/users/{id}**

---

## Структура проекта

```
otp-service/
├── pom.xml
├── otp_codes.txt              ← генерируется при channel=FILE
├── logs/
│   └── otp-service.log
└── src/main/
    ├── java/com/otpservice/
    │   ├── Main.java
    │   ├── api/               ← HTTP-хендлеры (com.sun.net.httpserver)
    │   │   ├── BaseHandler.java
    │   │   ├── AuthHandler.java
    │   │   ├── AdminHandler.java
    │   │   └── OtpHandler.java
    │   ├── service/           ← бизнес-логика
    │   │   ├── AuthService.java
    │   │   ├── AdminService.java
    │   │   ├── OtpService.java
    │   │   ├── EmailNotificationService.java
    │   │   ├── SmsNotificationService.java
    │   │   └── FileNotificationService.java
    │   ├── dao/               ← доступ к БД через JDBC
    │   │   ├── UserDao.java
    │   │   ├── OtpCodeDao.java
    │   │   └── OtpConfigDao.java
    │   ├── model/
    │   │   ├── User.java
    │   │   ├── OtpCode.java
    │   │   └── OtpConfig.java
    │   ├── scheduler/
    │   │   └── OtpExpiryScheduler.java  ← помечает просроченные коды
    │   └── util/
    │       ├── DatabaseConnection.java
    │       ├── JwtUtil.java
    │       └── JsonUtil.java
    └── resources/
        ├── application.properties
        ├── email.properties
        ├── sms.properties
        ├── schema.sql
        └── logback.xml
```

---

## Примеры cURL

```bash
# Регистрация
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"alice","password":"pass123","role":"USER"}'

# Логин
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"alice","password":"pass123"}' | jq -r '.token')

# Генерация OTP (сохранить в файл)
curl -X POST http://localhost:8080/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"op-001","channel":"FILE"}'

# Валидация OTP
curl -X POST http://localhost:8080/otp/validate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"code":"483920","operationId":"op-001"}'

# Регистрация администратора
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"adminpass","role":"ADMIN"}'

# Обновление конфигурации (от имени admin)
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"adminpass"}' | jq -r '.token')

curl -X PUT http://localhost:8080/admin/config \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"codeLength":8,"ttlSeconds":180}'

# Список пользователей
curl http://localhost:8080/admin/users \
  -H "Authorization: Bearer $ADMIN_TOKEN"

# Удалить пользователя
curl -X DELETE http://localhost:8080/admin/users/1 \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

---

## Статусы OTP-кодов

| Статус    | Описание                            |
|-----------|-------------------------------------|
| `ACTIVE`  | Код активен, ожидает использования  |
| `EXPIRED` | Истёк срок действия                 |
| `USED`    | Код успешно использован             |

Просроченные коды автоматически помечаются статусом `EXPIRED` раз в 60 секунд фоновым планировщиком.
