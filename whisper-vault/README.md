# ⚡ WhisperVault — Enterprise Ephemeral Messaging

> Encrypted secrets that self-destruct on read.

---

## Tech Stack

| Layer    | Technology                          |
|----------|-------------------------------------|
| Backend  | Java 17, Spring Boot 3.2            |
| Auth     | JWT (JJWT 0.12) + BCrypt(12)        |
| Crypto   | AES-256-GCM (per-message random IV) |
| Database | MongoDB Atlas with TTL indexes      |
| Email    | Spring Mail (SMTP, async)           |
| Frontend | React 18 + Vite + DM Sans           |

---

## Quick Start

### 1. Environment
```bash
cp .env.example .env
# Edit .env — set JWT_SECRET and ENCRYPTION_KEY
```

### 2. Generate an encryption key (one-time)
```java
// Run this snippet once and put the output in .env as ENCRYPTION_KEY
System.out.println(com.vault.service.EncryptionService.generateBase64Key());
```

### 3. Docker Compose (MongoDB + backend)
```bash
docker-compose up -d
```

### 4. Frontend
```bash
cd frontend
npm install
npm run dev
# http://localhost:5173
```

### 5. API Docs
```
http://localhost:8080/swagger-ui.html
```

---

## Architecture

```
User → React (Vite)
         │
         ├── JWT Bearer → Spring Boot REST API
         │                     │
         │                EncryptionService (AES-256-GCM)
         │                     │
         │                BurnService (atomic read+delete)
         │                     │
         │                MongoDB Atlas
         │                  ├── secrets (TTL index: expiresAt)
         │                  ├── users
         │                  └── activity_logs (TTL: 30d)
         │
         └── EmailService (async SMTP notifications)
```

### Burn-on-Read Flow
1. `POST /api/secrets/{id}/burn` — recipient calls this
2. Backend validates: exists? not burned? correct recipient? not expired?
3. Decrypt AES-256-GCM ciphertext using stored IV
4. Set `burned=true`, `burnedAt=now()`, **wipe** `encryptedContent` and `iv`
5. Save to MongoDB
6. Return plaintext in response body — **this is the only time it exists in plaintext**
7. Async: notify sender via email, log activity

### TTL Auto-Purge
MongoDB's background TTL daemon scans `secrets.expiresAt` every 60s and deletes
any document where `expiresAt < now`. No application code required.

---

## Security Notes
- Passwords hashed with BCrypt (cost factor 12)
- JWT signed with HMAC-SHA256, expires in 24h
- Each secret gets a unique random 12-byte GCM IV — no IV reuse
- Tab-Blur Protection triggers on `window.blur` and `document.visibilitychange`
- All sensitive config externalized via environment variables
- CORS restricted to configured frontend origin(s)
