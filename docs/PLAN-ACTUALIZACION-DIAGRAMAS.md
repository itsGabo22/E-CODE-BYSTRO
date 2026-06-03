# Plan de actualización de diagramas — E-Code Bystro

**Objetivo:** llevar `VisualParadigmDiagramasEditable.vpp` y sus exportaciones (`docs/*.svg`, `E-CODE-BYSTRO Context Diagram.png`) a **100% de fidelidad** con el backend implementado en Fase 9.

**Fuentes de verdad analizadas:**

| Archivo | Rol |
|---------|-----|
| `E-CODE BYSTRO Class Diagram.svg` | Diseño original v1.0 — clases de dominio |
| `E-CODE BYSTRO Componentes Diagram.svg` | Componentes e interfaces |
| `E-CODE BYSTRO Deployment Diagram.svg` | Despliegue físico |
| `E-CODE BYSTRO Desarrollo Diagram.svg` | Capas y controladores |
| `E-CODE-BYSTRO Context Diagram.png` | Actores externos del sistema |
| `ALINEACION-DIAGRAMAS-v1.1.md` | Brechas documentadas pre-Fase 9 |
| `CHECKLIST-FASE-9-RESULTADOS.md` | Validación E2E, Docker, fix Wompi payment links |
| `Documento_Requerimientos_Final.pdf` | RF-001 a RF-006, HU-01 a HU-09, RNF-001 a RNF-005 (fuente de negocio) |
| Código `src/main/java` (108 clases) | Implementación real Fase 9 |

**Versión objetivo de exportación:** `v1.1` (mantener v1.0 como histórico).

---

## 1. Resumen de brechas

| Diagrama | Estado vs código Fase 9 | Motivo principal |
|----------|-------------------------|------------------|
| **E-CODE BYSTRO Class Diagram.svg** | 🔴 Desactualizado | Falta `WaitingCashierState`, enum `WAITING_CASHIER`, DTOs Wompi payment link, `WompiClient`, `WebhookController`, `NotificationBroker`. Nombre obsoleto `DigitalPaymentStrategy`. Dependencias incorrectas en `CashPaymentStrategy`. |
| **E-CODE BYSTRO Componentes Diagram.svg** | 🔴 Desactualizado | No refleja `NotificationBroker`, webhook Wompi, ni el cambio de `POST /v1/transactions` → `POST /v1/payment_links`. |
| **E-CODE BYSTRO Deployment Diagram.svg** | 🟡 Parcialmente desactualizado | Muestra AWS RDS/ElastiCache; el despliegue real validado es **Docker Compose** (3 contenedores). Falta flujo entrante del webhook Wompi. Observación de imagen ~546 MB no documentada. |
| **E-CODE BYSTRO Desarrollo Diagram.svg** | 🔴 Desactualizado | Mismas brechas del class diagram + nombres de controladores/DTOs distintos al código (`OrderController` → `PedidoController`, DTOs de pago unificados). Falta capa `infrastructure/payment/wompi`. |
| **E-CODE-BYSTRO Context Diagram.png** | 🔴 Desactualizado | Pasarela nombrada **Nequi/Tarjetas** (PDF HU-03); código usa **Wompi**. Falta webhook inbound. WebSocket modelado como sistema externo separado; en código es **embebido** en el backend (`/ws`). |
| **Documento_Requerimientos_Final.pdf** | 🟡 Parcialmente alineado | RF-004 no menciona `WAITING_CASHIER`; HU-03 dice «Nequi/Tarjeta»; RF-003 usa `RegisteredMember` (código: `Comensal` + `esInvitado`). Los diagramas deben reflejar **implementación + extensión documentada**. |

### Cambio crítico Fase 9 (no cubierto en UML v1.0 ni en ALINEACION v1.1 inicial)

Durante la validación E2E, Wompi sandbox rechazaba `POST /v1/transactions` con *"No se especificó método de pago o fuente de pago"*. El código final usa **payment links**:

```
WompiDigitalStrategy → WompiClient.crearTransaccion()
                     → POST {baseUrl}/payment_links
                     → urlRedireccion: https://checkout.wompi.co/l/{id}
                     → transaccionExternaId: PEDIDO-{pedidoId}-{uuid}
WebhookController    → resuelve pago por reference PEDIDO-*
                     → PagoService.confirmarPagoDigital()
```

---

## 2. Instrucciones por diagrama

Abrir **`VisualParadigmDiagramasEditable.vpp`** en Visual Paradigm y aplicar en este orden (class → desarrollo → componentes → deployment → context).

---

### 2.1 `E-CODE BYSTRO Class Diagram`

#### A. Enum y State Pattern — ciclo de vida del pedido

- [ ] En la enumeración `OrderStatus`, **agregar** el literal `WAITING_CASHIER` entre `PENDING_PAYMENT` y `CONFIRMED`.
- [ ] **Crear clase** `WaitingCashierState` que implemente `OrderState` con métodos:
  - `procesar()` → transición a `ConfirmedState`
  - `cancelar()` → transición a `CancelledState`
- [ ] Verificar que **`CancelledState`** esté en el diagrama (existe en código; no aparecía en el SVG v1.0 extraído).
- [ ] **Dibujar transiciones** desde `PendingPaymentState`:
  - `procesar(pago CASH)` → `WaitingCashierState`
  - `procesar(pago digital aprobado vía webhook)` → `ConfirmedState` *(vía PagoService, no directo desde PendingState en el camino principal)*
- [ ] **Agregar nota** (callout amarillo):

  > *Extensión HU-04 / RF-002: estado intermedio para pago en efectivo. El cajero confirma físicamente antes de liberar el pedido a cocina. No figuraba en UML v1.0.*

- [ ] Insertar **diagrama de estados embebido** o referencia al Mermaid de la sección 4 de `ALINEACION-DIAGRAMAS-v1.1.md`.

#### B. Strategy Pattern — pagos

- [ ] **Renombrar** `DigitalPaymentStrategy` → **`WompiDigitalStrategy`** (nombre real en código: `@Component("wompiDigitalStrategy")`).
- [ ] Mantener `PaymentStrategy` como interfaz de dominio (`domain/payment/strategy/PaymentStrategy`).
- [ ] En **`CashPaymentStrategy`**, **eliminar** cualquier flecha de dependencia hacia:
  - `PedidoRepository`
  - `PedidoMapper`
  - `NotificationBroker`
  - `PagoRepository`
- [ ] **`CashPaymentStrategy.procesarPago()`** debe mostrar solo retorno de `PaymentResult` con `estado = "PENDING_CASHIER"`.
- [ ] **Redirigir flechas** de orquestación hacia **`PagoService`**:
  - `PagoService` → `CashPaymentStrategy` / `WompiDigitalStrategy` *(inyección Map&lt;String, PaymentStrategy&gt;)*
  - `PagoService` → `PedidoRepository` *(transición WAITING_CASHIER)*
  - `PagoService` → `NotificationBroker.notificarCajero()`
  - `PagoService` → `FidelizacionService` *(en confirmarEfectivo y confirmarPagoDigital)*
- [ ] **`WompiDigitalStrategy`** depende de:
  - `WompiClient`
  - `PedidoRepository` *(para email del comensal)*

#### C. Infraestructura Wompi — clases nuevas

Agregar paquete lógico `infrastructure.payment.wompi`:

| Clase | Tipo | Atributos / métodos clave |
|-------|------|---------------------------|
| `WompiClient` | `@Component` | `crearTransaccion(WompiTransactionRequest)` → llama **`POST /payment_links`**; `consultarTransaccion(id)` |
| `WompiPaymentLinkRequest` | DTO | `name`, `amountInCents`, `currency`, `customerData`, `redirectUrl`, `singleUse` |
| `WompiPaymentLinkResponse` | DTO | `data.id` (link id) |
| `WompiTransactionRequest` | DTO | `reference`, `amountInCents`, `customerEmail`, `redirectUrl` |
| `WompiTransactionResponse` | DTO | `data.reference`, `data.paymentLink`, `data.status` |
| `WompiWebhookEvent` | DTO | `event`, `data.transaction`, `signature.checksum` |

- [ ] **Anotación en `WompiClient.crearTransaccion()`:**

  > *Fase 9: usa payment links, no transactions directas. Referencia `PEDIDO-{id}-{uuid}` alineada con webhook.*

- [ ] **Rama sandbox:** nota en `WompiClient` — si `wompi.private-key` vacía → respuesta MOCK (no usar en producción).

#### D. Capa presentación — webhook

- [ ] **Agregar** `WebhookController` en paquete `presentation.controller`:
  - `POST /webhooks/wompi`
  - `recibirNotificacion(WompiWebhookEvent)` → `PagoService.confirmarPagoDigital()`
  - Validación HMAC con `WOMPI_EVENTS_KEY`
  - `resolvePagoLookupId()`: prioriza `reference` que empiece con `PEDIDO-`

#### E. Notificaciones en tiempo real

- [ ] **Agregar** `NotificationBroker` (`application.service`):
  - Depende de `SimpMessageSendingOperations`
  - Métodos: `notificarCajero()`, `notificarCocina()`, `notificarMesero()`, `notificarCambioEstado()`
  - Tópicos STOMP: `/topic/cajero`, `/topic/cocina`, `/topic/mesero/{id}`, `/topic/mesa/{mesaId}`
- [ ] **Aclarar** relación con `NotificacionService`: REST de mesa (`NotificacionController`) vs push STOMP (`NotificationBroker`). No son la misma responsabilidad.
- [ ] **Eliminar o marcar obsoleto** `WebSocketClient` si aparece como clase de dominio; en código no existe — el broker usa Spring STOMP.
- [ ] **Renombrar** `CacheTemporalRepository` → **`CarritoCacheRepository`** (`infrastructure/redis`) o eliminar si no se modela cache en class diagram.

#### F. Entidad `Pago` y `Usuario`

- [ ] En `Pago`, atributo `transaccionExternaId` (String) — clave para lookup del webhook.
- [ ] En `Pago`, relación opcional `cajero` (solo confirmación efectivo).
- [ ] **Nota en `Usuario.turno`:**

  > *Columna en tabla base SINGLE_TABLE; semántica exclusiva de subclases `Staff`. Null en `Comensal`.*

#### G. Leyenda del diagrama

- [ ] Cambiar título o pie de página a: **「E-Code Bystro — Class Diagram v1.1」**
- [ ] Incluir leyenda: *Extensión WAITING_CASHIER (HU-04), orquestación en PagoService, Wompi payment links (Fase 9).*

---

### 2.2 `E-CODE BYSTRO Componentes Diagram`

#### A. Componente de notificaciones

- [ ] **Agregar componente** `NotificationBroker` dentro del subsistema **Notificaciones**.
- [ ] Conectar `PagoService` → `NotificationBroker` con estereotipo `«use»`.
- [ ] **Agregar puerto/tópico** `STOMP Broker` con canales:
  - `/topic/cajero`
  - `/topic/cocina`
  - `/topic/mesero/{id}`
  - `/topic/mesa/{mesaId}`
- [ ] Mantener `NotificacionService` / `INotificationService` para solicitudes REST de mesa.

#### B. Subsistema de pagos — Wompi actualizado

- [ ] Renombrar o anotar **Procesador de pagos** → incluye `PagoService` como orquestador central.
- [ ] **Agregar componente** `WompiClient` en capa de infraestructura.
- [ ] **Actualizar interfaz** `IPaymentStrategy` / `PaymentStrategy` con implementaciones:
  - `CashPaymentStrategy`
  - `WompiDigitalStrategy` *(reemplaza DigitalPaymentStrategy)*
- [ ] **Cambiar la flecha hacia Wompi:**

  ```
  ANTES (v1.0):  WompiClient → POST /v1/transactions
  DESPUÉS (v1.1): WompiClient → POST /v1/payment_links
                   respuesta → checkout URL https://checkout.wompi.co/l/{id}
  ```

- [ ] **Agregar componente** `WebhookController` expuesto como **puerto HTTP público** `/webhooks/wompi` (sin JWT; validación por checksum).
- [ ] Flecha **`External Payment Gateway` → `WebhookController`** con etiqueta `transaction.updated (APPROVED|DECLINED)`.

#### C. Ajustes de interfaces (opcional pero recomendado)

| En diagrama v1.0 | En código real |
|------------------|----------------|
| `IOrderController` | `PedidoController` (`/api/pedidos`) |
| `IOrderManagementService` | `PedidoService` |
| `IMenuController` | `MenuController` |
| DTOs `PagoDigitalRequestDTO` / `PagoEfectivoRequestDTO` | `IniciarPagoRequestDTO` unificado (`pedidoId`, `metodo`) |

- [ ] Actualizar nombres o agregar nota «alias conceptual v1.0».

#### D. Leyenda

- [ ] Pie: **Component Diagram v1.1 — Wompi payment links + webhook + NotificationBroker**.

---

### 2.3 `E-CODE BYSTRO Deployment Diagram`

#### A. Topología Docker Compose (realidad Fase 9)

Reemplazar o complementar nodos AWS genéricos con la topología validada en `CHECKLIST-FASE-9-RESULTADOS.md`:

| Nodo | Imagen / artefacto | Puerto | Health |
|------|-------------------|--------|--------|
| `ecode-bystro-backend` | `e-code-bystro-backend:latest` (~**546 MB**) | 8080 | `/actuator/health` → UP |
| `ecode-bystro-postgresql` | `postgres:16-alpine` | 5432 | `pg_isready` |
| `ecode-bystro-redis` | `redis:7-alpine` | 6379 | `redis-cli ping` |

- [ ] **Red:** `ecode-bystro-net` (bridge Docker Compose).
- [ ] **Volumen persistente:** `postgres_data` (Flyway V1–V5 sobrevive `docker compose down/up`).
- [ ] **Usuario contenedor backend:** `bystro` (uid 100, no-root) — anotación de seguridad.

#### B. Observación de tamaño de imagen

- [ ] **Agregar nota** en el nodo del backend:

  > *Objetivo proyecto: imagen &lt; 200 MB. Resultado Fase 9: ~546 MB (JAR Spring Boot + JRE Alpine). Funcional; optimización futura (JLink/distroless) fuera de alcance.*

#### C. Actores externos y protocolos

| Origen | Destino | Protocolo | Endpoint |
|--------|---------|-----------|----------|
| Customer web app | Backend | HTTPS/REST | `/api/*` |
| Staff Hub Panel | Backend | HTTPS/REST + WSS | `/api/*`, `/ws` (SockJS/STOMP) |
| Wompi Sandbox | Backend | HTTPS POST (inbound) | `/webhooks/wompi` |
| Backend | Wompi API | HTTPS POST (outbound) | `{WOMPI_BASE_URL}/payment_links` |
| Backend | PostgreSQL | JDBC | `jdbc:postgresql://db:5432/...` |
| Backend | Redis | TCP | `redis:6379` (cache/sessions) |

- [ ] **Agregar flecha bidireccional** Backend ↔ Wompi (outbound payment link + inbound webhook).
- [ ] Corregir typo existente: `Docker Conatiner` → `Docker Container`.

#### D. Servidor WebSocket

- [ ] Confirmar que **WebSocket/STOMP** vive **dentro del mismo contenedor backend** (no es un nodo separado en Compose). Si el diagrama v1.0 lo muestra aparte, unificar o etiquetar «embebido en Spring Boot».

#### E. Leyenda

- [ ] **Deployment Diagram v1.1 — Docker Compose local (3 servicios healthy)**.

---

### 2.4 `E-CODE BYSTRO Desarrollo Diagram`

Aplicar **todas** las correcciones del Class Diagram, más:

#### A. Capas

| Capa | Elementos a agregar / corregir |
|------|-------------------------------|
| **Presentation** | `WebhookController`, `PedidoController` (no OrderController), DTOs `IniciarPagoRequestDTO`, `WompiWebhookEvent` |
| **Application** | `NotificationBroker`, orquestación completa de `PagoService` |
| **Domain** | `WaitingCashierState`, enum `WAITING_CASHIER`, `PaymentStrategy`, `PaymentResult` |
| **Infrastructure** | Paquete `payment.wompi`: `WompiClient`, `CashPaymentStrategy`, `WompiDigitalStrategy`, DTOs payment link |
| **Data Access** | Sin cambios estructurales; opcional: nota índices V5 |

#### B. Controladores reales (presentation.controller)

Verificar presencia de:

- `AuthController`
- `MenuController`
- `PedidoController`
- `PagoController`
- `NotificacionController`
- `ReporteController`
- `FidelizacionController`
- **`WebhookController`** ← nuevo

#### C. DTOs de pago

- [ ] **Eliminar** o tachar `PagoDigitalRequestDTO` y `PagoEfectivoRequestDTO`.
- [ ] **Agregar** `IniciarPagoRequestDTO` con `pedidoId: Long`, `metodo: MetodoPago` (`CASH` | `DIGITAL_CARD`).
- [ ] `PagoResponseDTO` incluye `urlRedireccion` (checkout Wompi) y `transaccionExternaId`.

#### D. Flujo anotado en el diagrama de capas

```
PagoController.iniciarPago
  → PagoService.iniciarPago
  → [CASH] CashPaymentStrategy → PagoService post-proceso → WAITING_CASHIER → NotificationBroker
  → [DIGITAL] WompiDigitalStrategy → WompiClient → POST /payment_links → urlRedireccion

WebhookController (async)
  → PagoService.confirmarPagoDigital
  → CONFIRMED → FidelizacionService → NotificationBroker
```

#### E. Leyenda

- [ ] **Development Diagram v1.1**.

---

### 2.5 `E-CODE-BYSTRO Context Diagram`

#### Análisis visual del PNG v1.0 (estado actual)

El diagrama muestra **E-CODE BYSTRO** como círculo central con **5 actores humanos** y **2 sistemas externos**:

| Elemento en PNG v1.0 | Texto actual en el diagrama | ¿Alineado con código Fase 9? |
|----------------------|----------------------------|------------------------------|
| **Comensal** | «Escanea QR, explora menú, añade al carrito, paga y solicita asistencia» | ✅ Correcto — `MenuController`, `PedidoController`, `PagoController`, `NotificacionController` |
| **Cajero** | «Valida y aprueba pagos en efectivo» | ✅ Correcto — `PagoController.confirmarEfectivo` + `@PreAuthorize('CAJERO')` |
| **Cocinero** | «Visualiza comandas confirmadas y actualiza estados de preparación» | ✅ Correcto — recibe STOMP `/topic/cocina` vía `NotificationBroker` |
| **Mesero** | «Marca pedidos como entregados y atiende alertas de mesas» | ✅ Correcto — `/topic/mesero/{id}`, `NotificacionController` (HU-08) |
| **Administrador** | «Consulta analíticas, ventas y actividad del personal» | ✅ Correcto — `ReporteController` (`@PreAuthorize('ADMIN')`) |
| **Pasarela externa** | **«Pasarela de Pagos Nequi / Tarjetas»** | 🔴 **Renombrar** → **Wompi (sandbox/producción)** |
| Flecha outbound pasarela | «Envía payload de transacción (Patrón Strategy)» | 🟡 Actualizar → «Crea payment link (`POST /v1/payment_links`) — Strategy: `WompiDigitalStrategy`» |
| Flecha inbound pasarela | «Retorna validación y estado del cobro» | 🔴 **Insuficiente** — falta el **webhook asíncrono** `POST /webhooks/wompi` con evento `transaction.updated` |
| **Infraestructura Tiempo Real** | Sistema externo amarillo separado | 🟡 **Simplificar** — en el backend es `WebSocketConfig` + `NotificationBroker` embebidos; los clientes se conectan a `/ws` (SockJS/STOMP) |
| Flecha outbound tiempo real | «Publica eventos de cambio de estado y alertas» | ✅ Correcto conceptualmente |
| Flecha inbound tiempo real | «Empuja notificaciones asíncronas a los clientes conectados» | ✅ Correcto — pero va **desde el backend hacia Comensal/Cocinero/Mesero/Cajero**, no desde un sistema externo |

#### Cambios obligatorios en Visual Paradigm

**A. Pasarela de pagos**

- [ ] **Renombrar** el rectángulo amarillo:
  - De: `Pasarela de Pagos Nequi / Tarjetas`
  - A: **`Wompi — Pasarela de Pagos Digital`**
- [ ] **Agregar nota al pie:** *Implementación Fase 9: payment links + webhook. HU-03 del PDF menciona Nequi/Tarjeta genérico; el backend integra Wompi.*
- [ ] **Reemplazar las dos flechas actuales** por tres interacciones:

  | Dirección | Etiqueta sugerida |
  |-----------|-------------------|
  | E-CODE BYSTRO → Wompi | `POST /v1/payment_links` (crear enlace checkout) |
  | Comensal → Wompi *(punteada, vía navegador)* | `checkout.wompi.co/l/{id}` — usuario completa pago |
  | Wompi → E-CODE BYSTRO | `POST /webhooks/wompi` — `transaction.updated` (APPROVED/DECLINED) + firma HMAC |

- [ ] Diferenciar visualmente: flecha webhook con estereotipo `«async»` o línea punteada (no es respuesta síncrona al POST de pago).

**B. Infraestructura de tiempo real**

- [ ] **Opción recomendada (más fiel al código):** eliminar el rectángulo externo «Infraestructura de Tiempo Real» y dibujar **dentro del círculo E-CODE BYSTRO** un subsistema:
  - `NotificationBroker` + `WebSocket STOMP (/ws, /topic/*)`
- [ ] **Opción alternativa (mantener externo):** renombrar a «Broker STOMP embebido (Spring WebSocket)» y aclarar que **no es un servicio separado en Docker Compose**.
- [ ] Dibujar flechas **desde el backend** hacia Comensal, Cocinero, Mesero y Cajero con etiquetas de tópico:
  - `/topic/mesa/{mesaId}`, `/topic/cocina`, `/topic/mesero/{id}`, `/topic/cajero`

**C. Actores humanos — refinar descripciones (opcional v1.1)**

| Actor | Añadir a la descripción del rectángulo |
|-------|----------------------------------------|
| Comensal | «…pago digital vía checkout Wompi o efectivo (espera cajero)» |
| Cajero | «…panel recibe alertas STOMP `/topic/cajero` en estado WAITING_CASHIER (HU-04)» |

**D. Qué NO agregar al context diagram**

- PostgreSQL, Redis, Docker — van en Deployment Diagram.
- Detalle JWT/BCrypt — nota opcional bajo Comensal/Staff (RNF-002).
- Clases Java (`PagoService`, DTOs) — van en Class/Development Diagram.

#### Leyenda

- [ ] **Context Diagram v1.1 — Wompi + webhook async + STOMP embebido**
- [ ] Exportar como `E-CODE-BYSTRO Context Diagram.png` (reemplazar v1.0 en `docs/`)

---

## 3. Diagrama de secuencia — Pago digital Wompi (Mermaid)

Copiar a Visual Paradigm (Sequence Diagram) o anexar directamente a la documentación de sustentación.

```mermaid
sequenceDiagram
    autonumber
    actor Comensal
    participant PC as PagoController
    participant PS as PagoService
    participant WDS as WompiDigitalStrategy
    participant WC as WompiClient
    participant Wompi as Wompi API<br/>(sandbox/production)
    participant DB as PostgreSQL
    participant Checkout as checkout.wompi.co
    participant WH as WebhookController
    participant NB as NotificationBroker
    participant FS as FidelizacionService

    Comensal->>PC: POST /api/pagos/iniciar<br/>{pedidoId, metodo: DIGITAL_CARD}
    PC->>PS: iniciarPago(pedidoId, DIGITAL_CARD)
    PS->>DB: findById(pedido) — estado PENDING_PAYMENT
    PS->>DB: save(Pago exitoso=false)
    PS->>WDS: procesarPago(pedidoId, monto, params)
    WDS->>WDS: referencia = PEDIDO-{id}-{uuid}
    WDS->>WC: crearTransaccion(WompiTransactionRequest)
    alt private-key configurada
        WC->>Wompi: POST /v1/payment_links<br/>(WompiPaymentLinkRequest)
        Wompi-->>WC: WompiPaymentLinkResponse {data.id}
        WC->>WC: map → paymentLink = checkout.wompi.co/l/{id}
    else MODO SANDBOX (sin private-key)
        WC->>WC: simularRespuesta(MOCK)
    end
    WC-->>WDS: WompiTransactionResponse
    WDS-->>PS: PaymentResult(transaccionId=PEDIDO-*, urlRedireccion)
    PS->>DB: update Pago.transaccionExternaId
    PS-->>PC: PagoResponseDTO + urlRedireccion
    PC-->>Comensal: 201 Created + checkout URL

    Comensal->>Checkout: Usuario completa pago en Wompi
    Checkout->>Wompi: Procesa transacción

    Wompi->>WH: POST /webhooks/wompi<br/>event: transaction.updated<br/>status: APPROVED<br/>reference: PEDIDO-{id}-{uuid}
    WH->>WH: validarFirma(X-Event-Checksum / SHA-256)
    WH->>WH: resolvePagoLookupId() → reference PEDIDO-*
    WH->>PS: confirmarPagoDigital(lookupId, true)
    PS->>DB: findByTransaccionExternaId(PEDIDO-*)
    PS->>DB: pago.exitoso = true
    PS->>PS: pedido.transicionarEstado(ConfirmedState)
    PS->>DB: save(pedido)
    PS->>FS: acumularPuntos(comensalId, total)
    PS->>NB: notificarCambioEstado(pedido)
    NB->>NB: STOMP /topic/cocina, /topic/mesa/{mesaId}
    WH-->>Wompi: 200 OK

    Comensal->>PC: GET /api/pedidos/{id}
    PC-->>Comensal: estado = CONFIRMED
```

### Variante rechazo (rama alternativa)

Agregar bloque `opt status DECLINED | VOIDED | ERROR` después del paso 24:

```mermaid
sequenceDiagram
    Wompi->>WH: transaction.updated (DECLINED)
    WH->>PS: confirmarPagoDigital(lookupId, false)
    PS->>DB: pago.exitoso = false
    Note over PS: Pedido permanece PENDING_PAYMENT
```

---

## 4. Diagrama de secuencia — Pago efectivo (referencia rápida)

Para completar la sustentación HU-04; incluir en VP si aún no existe.

```mermaid
sequenceDiagram
    autonumber
    actor Comensal
    actor Cajero
    participant PC as PagoController
    participant PS as PagoService
    participant CPS as CashPaymentStrategy
    participant DB as PostgreSQL
    participant NB as NotificationBroker

    Comensal->>PC: POST /api/pagos/iniciar {metodo: CASH}
    PC->>PS: iniciarPago()
    PS->>CPS: procesarPago()
    CPS-->>PS: PaymentResult(estado=PENDING_CASHIER)
    PS->>PS: transicionarEstado(WaitingCashierState)
    PS->>DB: save(pedido WAITING_CASHIER)
    PS->>NB: notificarCajero() → /topic/cajero
    PS-->>Comensal: 201 PagoResponseDTO

    Cajero->>PC: PATCH /api/pagos/{pagoId}/confirmar-efectivo
    Note over PC: @PreAuthorize CAJERO
    PC->>PS: confirmarEfectivo(pagoId, cajeroId)
    PS->>PS: transicionarEstado(ConfirmedState)
    PS->>NB: notificarCambioEstado()
    PS-->>Cajero: 200 PagoResponseDTO
```

---

## 5. Checklist final antes de sustentación

### En Visual Paradigm (`VisualParadigmDiagramasEditable.vpp`)

- [ ] Class Diagram v1.1 exportado → `E-CODE BYSTRO Class Diagram.svg`
- [ ] Componentes Diagram v1.1 exportado
- [ ] Deployment Diagram v1.1 exportado (Docker Compose + nota 546 MB)
- [ ] Desarrollo Diagram v1.1 exportado
- [ ] Context Diagram v1.1 exportado → `E-CODE-BYSTRO Context Diagram.png`
- [ ] *(Opcional)* Sequence Diagrams: pago digital + pago efectivo

### Coherencia con código

- [ ] `grep -r "DigitalPaymentStrategy"` solo aparece en docs históricos, no en diagramas v1.1
- [ ] `WaitingCashierState` visible en class + state diagram
- [ ] Wompi muestra **`/payment_links`**, no `/transactions` como creación
- [ ] `WebhookController` en componentes y context
- [ ] `NotificationBroker` con tópico `/topic/cajero`

### Documentación complementaria

- [ ] Actualizar `ALINEACION-DIAGRAMAS-v1.1.md` sección 4.4 con texto «payment links»
- [ ] Referenciar `demo_flujo.py` como evidencia E2E efectivo en sustentación
- [ ] Referenciar flujo digital del `CHECKLIST-FASE-9-RESULTADOS.md` (pasos 1–6)
- [ ] En sustentación oral: explicar Nequi→Wompi y `WAITING_CASHIER` como extensiones documentadas (sección 8.4)
- [ ] Adjuntar `Documento_Requerimientos_Final.pdf` + diagramas v1.1 con tabla de trazabilidad (sección 9)

---

## 6. Orden de trabajo recomendado (≈ 2–3 h)

1. **Class Diagram** — base para todos los demás (30 min)
2. **Desarrollo Diagram** — sincronizar capas (20 min)
3. **Componentes** — Wompi + NotificationBroker (25 min)
4. **Deployment** — Docker Compose real (15 min)
5. **Context** — Wompi + webhook + STOMP embebido (15 min) ← *prioridad tras análisis PNG*
6. **Sequence diagrams** — importar Mermaid o dibujar (30 min)
7. **Exportar SVG/PNG v1.1** y verificar en `docs/` (10 min)
8. **Revisar trazabilidad PDF** — tabla sección 8.1–8.2 vs diagramas exportados (10 min)

---

## 7. Mapa de estructura del proyecto (referencia para diagramas)

Inventario del código real bajo `src/main/java/com/ecodebystro/` — usar como checklist al dibujar capas en Visual Paradigm.

### 7.1 Capas y paquetes

```text
presentation/          → Controllers REST, DTOs request/response, WebSocket DTOs
  controller/          → 9 controladores (incl. WebhookController)
  dto/request|response|websocket/
  exception/           → GlobalExceptionHandler

application/           → Servicios de aplicación y mappers
  service/             → Auth, Catalogo, Fidelizacion, Notificacion, NotificationBroker,
                         Pago, Pedido, Reporte
  mapper/              → PagoMapper, PedidoMapper, ProductoMapper, etc.

domain/                → Modelo de dominio puro
  model/               → usuario/, pedido/, pago/, producto/, notificacion/
  enums/               → OrderStatus (incl. WAITING_CASHIER), Rol, MetodoPago
  order/state/         → 8 estados: Pending, WaitingCashier, Confirmed, Preparing,
                         Ready, Delivered, Cancelled + OrderStateFactory
  payment/strategy/    → PaymentStrategy, PaymentResult
  repository/          → Interfaces JPA (Pedido, Pago, Usuario, etc.)
  exception/

infrastructure/        → Adaptadores externos
  payment/             → CashPaymentStrategy, WompiDigitalStrategy
  payment/wompi/       → WompiClient + 5 DTOs (incl. PaymentLink*)
  payment/wompi/dto/
  redis/               → CarritoCacheRepository  ← NO existe CacheTemporalRepository
  security/            → SecurityConfig, JwtTokenProvider, JwtAuthenticationFilter
  config/              → WebSocketConfig, SwaggerConfig
  health/              → PostgreSqlHealthIndicator, RedisHealthIndicator

util/                  → LoyaltyCalculator
```

### 7.2 Controladores y rutas (para Component/Development Diagram)

| Controlador | Base path | Rol / acceso | RF / HU |
|-------------|-----------|--------------|---------|
| `AuthController` | `/api/auth` | Público (login/registro) | RNF-002 |
| `MenuController` | `/api/menu` | Público | RF-001, HU-01 |
| `PedidoController` | `/api/pedidos` | JWT comensal/staff | RF-001, RF-004 |
| `PagoController` | `/api/pagos` | JWT; confirmar-efectivo → CAJERO | RF-002, HU-03, HU-04 |
| `NotificacionController` | `/api/notificaciones` | JWT; mesero para atender | RF-005, HU-08 |
| `FidelizacionController` | `/api/fidelizacion` | JWT comensal / admin | RF-003, HU-05 |
| `ReporteController` | `/api/reportes` | `@PreAuthorize('ADMIN')` | RF-006, HU-09, RNF-005 |
| `WebhookController` | `/webhooks/wompi` | **Público** (firma HMAC) | RF-002 extensión Wompi |
| `WebSocketTestController` | `/app/test` | Dev/test STOMP | — |

**Endpoints públicos** (`SecurityConfig`): `/api/auth/**`, `/api/menu/**`, `/webhooks/wompi`, `/ws/**`, Swagger, `/actuator/health`.

### 7.3 Elementos en diagramas v1.0 que NO existen en código

| En diagrama UML v1.0 | En código real | Acción en VP |
|----------------------|----------------|--------------|
| `DigitalPaymentStrategy` | `WompiDigitalStrategy` | Renombrar |
| `OrderController` / `IOrderController` | `PedidoController` | Renombrar |
| `CacheTemporalRepository` | `CarritoCacheRepository` (`infrastructure/redis`) | Renombrar o eliminar |
| `WebSocketClient` | No existe — usa `SimpMessageSendingOperations` vía `NotificationBroker` | Eliminar |
| `RegisteredMember` (PDF RF-003) | `Comensal` con `esInvitado` + `puntosLoyalty` | Nota de mapeo |
| `PagoDigitalRequestDTO` / `PagoEfectivoRequestDTO` | `IniciarPagoRequestDTO` unificado | Unificar en diagrama |
| Pasarela «Nequi/Tarjetas» | Wompi (`WOMPI_BASE_URL` en `.env`) | Actualizar context + componentes |

### 7.4 Infraestructura Docker (Deployment Diagram)

| Servicio Compose | Contenedor | Imagen | Puerto |
|------------------|------------|--------|--------|
| `backend` | `ecode-bystro-backend` | build local ~546 MB | 8080 |
| `db` | `ecode-bystro-postgresql` | `postgres:16-alpine` | 5432 |
| `redis` | `ecode-bystro-redis` | `redis:7-alpine` | 6379 |

Red: `ecode-bystro-net`. Flyway: V1–V5. Usuario JVM: `bystro` (uid 100).

---

## 8. Análisis `Documento_Requerimientos_Final.pdf`

Cruce entre requerimientos formales, diagramas v1.0 y código Fase 9.

### 8.1 Requerimientos funcionales

| ID | Qué pide el PDF | Qué muestran los diagramas v1.0 | Qué hace el código | Acción en diagramas |
|----|-----------------|--------------------------------|--------------------|---------------------|
| **RF-001** | Menú por categoría, carrito temporal, total dinámico | `CatalogoService`, `Producto`, menú | `MenuController`, `CatalogoService`, `PedidoService.agregarProducto`, Redis `CarritoCacheRepository` | Añadir `CarritoCacheRepository` si se modela cache; corregir nombre si dice `CacheTemporal` |
| **RF-002** | Strategy para pago digital/físico → CONFIRMADO | `PaymentStrategy`, Nequi/Tarjetas | `CashPaymentStrategy` + `WompiDigitalStrategy`; efectivo → `WAITING_CASHIER` → CONFIRMADO | State diagram + context: Wompi + webhook |
| **RF-003** | Puntos al confirmar pago (`RegisteredMember`) | `FidelizacionService`, `Comensal` | `FidelizacionService.acumularPuntos` tras CONFIRMED; invitados (`esInvitado=true`) excluidos | Nota: `RegisteredMember` → `Comensal` con `esInvitado=false` |
| **RF-004** | State: PENDIENTE → CONFIRMADO → PREPARACION → LISTO | 4 estados base | **7 estados** + `WAITING_CASHIER` + `CANCELLED` | **Obligatorio:** insertar `WAITING_CASHIER` con nota «extensión HU-04, no en PDF original» |
| **RF-005** | Notificaciones mesa + cooldown 2 min | `NotificacionService`, `NotificacionMesa` | `NotificacionService` + `NotificationBroker` (STOMP) + `CooldownException` | Separar REST vs push; agregar `NotificationBroker` |
| **RF-006** | Reportes solo ADMIN | `ReporteService`, Administrador | `ReporteController` `@PreAuthorize('ADMIN')` | OK en context; verificar en component diagram |

### 8.2 Historias de usuario críticas para la sustentación

| HU | Narrativa PDF | Evidencia en código / Fase 9 | Diagrama a actualizar |
|----|---------------|------------------------------|------------------------|
| **HU-03** | Pago Nequi/Tarjeta o efectivo | Wompi payment link + CASH; `demo_flujo.py` E2E | Context (Wompi), Sequence digital + efectivo |
| **HU-04** | Cajero ve «Esperando Caja» | `OrderStatus.WAITING_CASHIER`, `/topic/cajero`, `confirmar-efectivo` | Class state, Context (Cajero), Sequence efectivo |
| **HU-06** | Cocina solo ve CONFIRMADOS | `NotificationBroker.notificarCocina` en transición CONFIRMED | Component + sequence post-pago |
| **HU-07** | Mesero alerta pedido LISTO | `/topic/mesero/{id}` | Context flechas STOMP |
| **HU-08** | Llamar mesero + cooldown | `NotificacionController`, cooldown en servicio | Opcional en component (RF-005) |
| **HU-09** | Admin reportes | `ReporteController`, 403 si no ADMIN | Context Administrador — OK |

### 8.3 Requerimientos no funcionales

| RNF | PDF | Implementación | Reflejar en diagramas |
|-----|-----|----------------|----------------------|
| **RNF-001** | Catálogo &lt; 1.5 s | Menú público sin JWT; Redis cache carrito | Deployment: Redis; nota performance |
| **RNF-002** | BCrypt + HTTPS | `BCryptPasswordEncoder`, JWT, Wompi HMAC webhook | Security note en deployment; webhook validation |
| **RNF-003** | ACID puntos fidelidad | `@Transactional` en `PagoService`, `FidelizacionService` | Sequence: puntos tras commit pago |
| **RNF-004** | Estados &lt; 2 s | STOMP `NotificationBroker` | Context: STOMP embebido, no externo genérico |
| **RNF-005** | RBAC 403 | `@PreAuthorize` en reportes, cajero, mesero | Context: roles en actores Staff |

### 8.4 Discrepancias PDF ↔ implementación (documentar en sustentación, no ocultar)

Estas diferencias son **decisiones de diseño válidas**; los diagramas v1.1 deben mostrar la realidad del código con nota de trazabilidad al PDF:

1. **Pasarela:** PDF/HU-03 dice «Nequi/Tarjeta» → código integra **Wompi** (Strategy Pattern permite el cambio).
2. **Estado intermedio:** PDF RF-004 no lista `WAITING_CASHIER` → añadido para **HU-04** (confirmación cajero).
3. **Confirmación digital:** PDF implica validación automática → implementación usa **webhook asíncrono** Wompi, no respuesta síncrona al POST de pago.
4. **Entidad fidelidad:** PDF `RegisteredMember` → código `Comensal` JPA SINGLE_TABLE con `esInvitado`.
5. **Nombres UML genéricos:** `Order`/`Payment` en PDF → `Pedido`/`Pago` en código (español, coherente con dominio).

**Frase sugerida para la sustentación:**

> *Los diagramas v1.1 reflejan la implementación verificada en Fase 9 (113 tests, E2E Docker). Las extensiones respecto al PDF (WAITING_CASHIER, Wompi payment links, webhook) están documentadas en `ALINEACION-DIAGRAMAS-v1.1.md` y `CHECKLIST-FASE-9-RESULTADOS.md`.*

---

## 9. Trazabilidad requerimientos ↔ cambios visuales

| ID | Cambio en diagrama | Fuente |
|----|-------------------|--------|
| **RF-001** | `MenuController`, carrito/total dinámico, `CarritoCacheRepository` | PDF + código |
| **RF-002** | Strategy Pattern, Wompi payment links, webhook | PDF HU-03 + CHECKLIST Fase 9 |
| **RF-003** | `FidelizacionService` post-CONFIRMED; nota `Comensal` vs `RegisteredMember` | PDF HU-05 |
| **RF-004** | State diagram completo incl. `WAITING_CASHIER`, `CANCELLED` | PDF + extensión HU-04 |
| **RF-005** | `NotificacionService` + `NotificationBroker`; cooldown | PDF HU-08 |
| **RF-006** | Actor Administrador → `ReporteController` ADMIN-only | PDF HU-09 |
| **HU-04** | `WAITING_CASHIER`, secuencia efectivo, actor Cajero, `/topic/cajero` | PDF + código |
| **HU-03** | Context: Wompi (reemplaza Nequi/Tarjetas) | PDF + código |
| **RNF-002** | JWT, BCrypt, webhook HMAC | PDF + SecurityConfig |
| **RNF-004** | STOMP embebido en backend (no sistema externo genérico) | PDF + WebSocketConfig |
| **RNF-005** | `@PreAuthorize` en diagramas de secuencia cajero/admin | PDF |
| **Fase 9 E2E digital** | Payment links, webhook, referencia `PEDIDO-*` | CHECKLIST |
| **Fase 9 E2E efectivo** | `demo_flujo.py` — CASH → WAITING_CASHIER → CONFIRMED | CHECKLIST |
| **Fase 9 Docker** | 3 contenedores, red bridge, Flyway V5, imagen ~546 MB | CHECKLIST |
| **Seguridad** | Usuario `bystro` no-root, `/webhooks/wompi` público con firma | CHECKLIST |

---

*Documento generado para sustentación E-Code Bystro — junio 2026.*
*Actualizado con análisis de `E-CODE-BYSTRO Context Diagram.png`, `Documento_Requerimientos_Final.pdf` y estructura `src/main/java`.*
*Tras aplicar cambios en Visual Paradigm, exportar con sufijo v1.1 y conservar archivos v1.0 como referencia histórica.*
