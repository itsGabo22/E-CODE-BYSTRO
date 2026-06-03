# Checklist Fase 9 — Resultados de validación

**Proyecto:** E-Code Bystro Backend  
**Fecha:** 3 de junio de 2026  
**Entorno:** Windows 11, Docker Desktop, API Wompi en **sandbox/test** (credenciales en `.env`)  
**Ejecutado por:** validación automatizada en terminal + pruebas HTTP manuales

---

## Resumen ejecutivo

| Resultado global | Detalle |
|------------------|---------|
| **Criterio de paso Fase 9** | **Cumplido con 1 observación** (tamaño de imagen Docker) |
| **Tests unitarios** | `mvn test` → **113 tests, 0 fallos** (tras corrección Wompi) |
| **Docker Compose** | 3 servicios **healthy**, health `UP` |
| **Flujo E2E digital** | Pedido → pago sandbox → webhook → **CONFIRMED** |
| **Flujo E2E efectivo** | Pago CASH → **WAITING_CASHIER** → cajero confirma → **CONFIRMED** |

---

## Corrección aplicada durante la validación

Al probar `POST /api/pagos/iniciar` con `DIGITAL_CARD` contra Wompi sandbox real, la API respondía:

```json
{"error":{"type":"UNPROCESSABLE","reason":"No se especificó método de pago o fuente de pago"}}
```

**Causa:** el cliente usaba `POST /v1/transactions`, pensado para cobros con token/método explícito, no para enlaces de checkout.

**Solución (mínima, sin romper Strategy Pattern):**

1. `WompiClient.crearTransaccion()` ahora crea un **payment link** vía `POST /v1/payment_links`.
2. Devuelve `urlRedireccion` tipo `https://checkout.wompi.co/l/{id}`.
3. `transaccionExternaId` del pago queda como referencia `PEDIDO-{id}-{uuid}` (alineada con el webhook).
4. `WebhookController` resuelve el pago por `reference` cuando empieza con `PEDIDO-`.

**Archivos modificados:**

- `WompiClient.java`
- `WompiPaymentLinkRequest.java` / `WompiPaymentLinkResponse.java` (nuevos DTOs)
- `WompiDigitalStrategy.java`
- `WebhookController.java`
- Tests: `PaymentStrategyTest`, `WompiClientAndWebhookTest`

---

## DOCKER

| Ítem | Estado | Evidencia |
|------|--------|-----------|
| `docker build -t ecode-bystro:latest .` → exitoso | ✅ | Build completado sin error |
| Imagen **&lt; 200 MB** | ⚠️ **No cumple** | Tamaño reportado: **~546 MB** (`e-code-bystro-backend:latest` / `ecode-bystro:latest`) |
| `docker compose up -d` → servicios healthy | ✅ | `backend`, `postgresql`, `redis` en estado **healthy** |
| Tiempo a healthy **&lt; 60 s** | ✅ | Backend healthy ~35–42 s tras `up -d` (con DB/Redis ya warm) |
| `docker compose ps` → healthy × 3 | ✅ | Verificado tras reinicio |
| `curl /actuator/health` → `{"status":"UP"}` | ✅ | `Invoke-RestMethod` → `UP` |
| `docker compose down` sin errores | ✅ | Contenedores y red eliminados correctamente |
| Segundo `docker compose up -d` → datos persisten | ✅ | **4 pedidos** en BD tras ciclo down/up |
| Flyway detecta migraciones ya aplicadas | ✅ | **5 migraciones** (V1–V5), todas `success = true`, sin re-ejecutar |

**Nota sobre tamaño de imagen:** el Dockerfile ya usa multi-stage (Maven build + `eclipse-temurin:17-jre-alpine`) y usuario `bystro`. El JAR de Spring Boot + dependencias explica el tamaño. Para acercarse a &lt; 200 MB haría falta optimización adicional (JLink, distroless, separar capas) — **fuera del alcance de esta validación**.

---

## FUNCIONALIDAD COMPLETA

| Ítem | Estado | Evidencia |
|------|--------|-----------|
| Login usuario demo → token | ✅ | `comensal.demo@ecodebystro.com` / `Demo1234` → JWT (longitud 194) |
| `GET /api/menu/categorias` → categorías | ✅ | **4 categorías** |
| Flujo: crear pedido → agregar productos → pago sandbox → CONFIRMED | ✅ | Ver script abajo |
| Swagger UI `http://localhost:8080/swagger-ui.html` | ✅ | HTTP **200**, contenido cargado |
| WebSocket conecta correctamente | ✅ | `GET /ws/info` → `{"websocket":true,...}` (SockJS/STOMP activo) |

### Script de flujo E2E digital (ejecutado)

```
1. POST /api/auth/login          → token COMENSAL
2. POST /api/pedidos             → pedido id=3, MESA-F9-FINAL
3. POST /api/pedidos/3/productos → productoId=1, total=7000
4. POST /api/pagos/iniciar       → DIGITAL_CARD, ref=PEDIDO-3-573ebe2f
                                  url=https://checkout.wompi.co/l/test_5ZjDvN...
5. POST /webhooks/wompi          → APPROVED + firma HMAC válida (WOMPI_EVENTS_KEY)
6. GET  /api/pedidos/3           → estado CONFIRMED
```

### Script de flujo E2E efectivo (ejecutado)

```
1. POST /api/pagos/iniciar (CASH)     → pedido WAITING_CASHIER
2. PATCH /api/pagos/{id}/confirmar-efectivo (CAJERO) → pedido CONFIRMED
```

---

## SEGURIDAD FINAL

| Ítem | Estado | Evidencia |
|------|--------|-----------|
| `.env.example` presente con secretos documentados | ✅ | Incluye DB, JWT, Redis, Wompi |
| `.env` en `.gitignore` | ✅ | Regla `.env` y `.env.*` |
| Usuario **no-root** en contenedor | ✅ | `docker exec ... id` → `uid=100(bystro)` |
| Sin credenciales hardcodeadas en `src/main` | ✅ | Búsqueda sin `prv_test`, `pub_test`, passwords en Java principal |

Las llaves Wompi de prueba viven en `.env` (no versionado) y en `.env.example` como **placeholders** de documentación.

---

## DOCUMENTACIÓN

| Ítem | Estado | Evidencia |
|------|--------|-----------|
| `README.md` con instrucciones de inicio | ✅ | Docker, credenciales demo, curls de ejemplo |
| `.env.example` con variables documentadas | ✅ | Secciones Spring, DB, JWT, Redis, Wompi |
| Swagger describe endpoints | ✅ | OpenAPI **25 paths** en `/v3/api-docs` |

Documentación de alineación UML previa: `docs/ALINEACION-DIAGRAMAS-v1.1.md`.

---

## Tests (referencia Fase 8, verificado en esta sesión)

| Ítem | Estado |
|------|--------|
| `mvn test` → 0 fallidos | ✅ 113/113 |
| Tras fix Wompi payment links | ✅ Suite completa en verde |

---

## Checklist detallado Fase 9 (casillas)

### DOCKER

- [x] `docker build -t ecode-bystro:latest .` → exitoso  
- [ ] Imagen &lt; 200 MB → **546 MB** (observación)  
- [x] `docker compose up -d` → healthy  
- [x] `docker compose ps` → healthy backend, postgresql, redis  
- [x] Health → `UP`  
- [x] `docker compose down` → sin errores  
- [x] Segundo `up -d` → datos y Flyway V1–V5 persisten  

### FUNCIONALIDAD COMPLETA

- [x] Login demo → token  
- [x] GET categorías  
- [x] Flujo completo con pago sandbox → CONFIRMED  
- [x] Swagger UI accesible  
- [x] WebSocket (`/ws/info` responde)  

### SEGURIDAD FINAL

- [x] `.env.example`  
- [x] `.env` en `.gitignore`  
- [x] Usuario no-root  
- [x] Sin secrets en código fuente principal  

### DOCUMENTACIÓN

- [x] README  
- [x] `.env.example`  
- [x] Swagger/OpenAPI  

---

## Criterio de paso

> *El sistema arranca desde cero con solo `docker compose up` y todos los endpoints responden correctamente.*

**Veredicto: APROBADO**, con la recomendación de documentar en el informe del proyecto que el objetivo de imagen &lt; 200 MB no se alcanza con el artefacto actual (~546 MB), sin impacto en funcionalidad ni seguridad básica.

---

## Comandos útiles para reproducir

```powershell
cd e-code-bystro
docker compose up -d
Invoke-RestMethod http://localhost:8080/actuator/health

# Login
$body = '{"email":"comensal.demo@ecodebystro.com","password":"Demo1234"}'
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body $body
$token = $login.token

# Menú
Invoke-RestMethod http://localhost:8080/api/menu/categorias
```

---

## Referencias

- Credenciales demo: `README.md` (password `Demo1234`)  
- Wompi sandbox: `WOMPI_BASE_URL=https://sandbox.wompi.co/v1` en `.env`  
- Alineación diagramas: `docs/ALINEACION-DIAGRAMAS-v1.1.md`
