# Alineación de diagramas UML — E-Code Bystro (v1.1)

Documento de referencia para actualizar los diagramas en `docs/` (Visual Paradigm, imágenes JPG/PNG y PDF de requerimientos) según lo implementado en el backend.

**Base de comparación:** diagramas UML aprobados v1.0 (`E-CODE BYSTRO Class Diagram.jpg`, `E-CODE BYSTRO Desarrollo Diagram.jpg`, etc.).

**Fecha de registro:** junio 2026.

---

## 1. Resumen ejecutivo

| Área | ¿Cambió respecto al UML v1.0? | Acción en diagramas |
|------|-------------------------------|---------------------|
| Ciclo de vida del pedido | **Sí** — nuevo estado `WAITING_CASHIER` | Actualizar máquina de estados y clases `OrderState` |
| Pago en efectivo (HU-04) | **Sí** — flujo en dos fases (solicitud + confirmación cajero) | Nuevo/actualizar diagrama de secuencia |
| Strategy Pattern de pagos | **Sí** — responsabilidades redistribuidas | Mover dependencias de `CashPaymentStrategy` a `PagoService` |
| Entidad `Pago` | **Parcial** — orquestación en servicio, no en entidad | Nota en diagrama de clases |
| Atributo `turno` en `Usuario` | **Aclaración** — columna SINGLE_TABLE | Anotación en herencia Staff/Comensal |
| Cliente Wompi | **Sí** — manejo de errores y sandbox | Nota en componentes / secuencia digital |
| Base de datos | **Sí** — índices de performance (V5) | Opcional en diagrama físico |

---

## 2. Ciclo de vida del pedido (State Pattern)

### 2.1 Flujo en diagramas v1.0

```
PENDING_PAYMENT → CONFIRMED → PREPARING → READY → DELIVERED
```

Estados modelados en el class diagram: `PendingState`, `ConfirmedState`, `PreparingState`, `ReadyState` (más `Cancelled` en código).

### 2.2 Flujo implementado (extensión HU-04 / RF-002)

```
PENDING_PAYMENT → WAITING_CASHIER → CONFIRMED → PREPARING → READY → DELIVERED
                              ↘ CANCELLED (desde estados permitidos)
```

### 2.3 Elementos a agregar en el diagrama de clases

| Elemento | Tipo | Descripción |
|----------|------|-------------|
| `WAITING_CASHIER` | Valor en enum `OrderStatus` | Pago en efectivo registrado; espera confirmación física del cajero |
| `WaitingCashierState` | Clase | Implementa `OrderState` |
| Transición CASH desde `PendingPaymentState` | Relación | Si la estrategia es `CASH` → `WaitingCashierState` |
| `WaitingCashierState.procesar()` | Método | Confirmación del cajero → `ConfirmedState` |
| `WaitingCashierState.cancelar()` | Método | → `CancelledState` |

**Etiqueta sugerida en el diagrama:**

> *Extensión HU-04: el cajero visualiza la orden y confirma la recepción del dinero antes de liberar el pedido a cocina. No figuraba en UML v1.0; decisión de diseño documentada.*

**Referencias en código:**

- `domain/enums/OrderStatus.java` — Javadoc del flujo completo
- `domain/order/state/WaitingCashierState.java` — Javadoc de diseño
- `domain/order/state/PendingPaymentState.java` — bifurcación CASH vs digital

### 2.4 Diagrama de estados (Mermaid de referencia)

Copiar/adaptar en Visual Paradigm:

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT
    PENDING_PAYMENT --> WAITING_CASHIER : pago efectivo solicitado
    PENDING_PAYMENT --> CONFIRMED : pago digital aprobado (webhook)
    WAITING_CASHIER --> CONFIRMED : cajero confirma efectivo
    WAITING_CASHIER --> CANCELLED : cancelar
    PENDING_PAYMENT --> CANCELLED : cancelar
    CONFIRMED --> PREPARING : cocina inicia
    PREPARING --> READY : pedido listo
    READY --> DELIVERED : mesero entrega
    DELIVERED --> [*]
    CANCELLED --> [*]
```

---

## 3. Pagos — Strategy Pattern y orquestación

### 3.1 Modelo en diagramas v1.0

- `PaymentStrategy` con implementaciones `CashPaymentStrategy` y `DigitalPaymentStrategy` (en código: `WompiDigitalStrategy`).
- `CashPaymentStrategy` sugería lógica de cajero (`idCajeroRecibidor`).
- `Pago.procesarPago(estrategia)` en la entidad.
- `PagoService` inyecta la estrategia.

### 3.2 Modelo implementado (SRP — responsabilidad única)

| Componente | Responsabilidad |
|------------|-----------------|
| `CashPaymentStrategy` | Solo identifica método CASH y retorna `PaymentResult` con `estado = "PENDING_CASHIER"` |
| `WompiDigitalStrategy` | Crea transacción en Wompi vía `WompiClient` |
| `PagoService.iniciarPago()` | Orquesta: crea `Pago`, invoca estrategia, **si es efectivo** transiciona a `WAITING_CASHIER`, persiste y notifica al cajero |
| `PagoService.confirmarEfectivo()` | Cajero confirma dinero → pedido a `CONFIRMED`, puntos de fidelización, notificación |
| `PedidoService.confirmarPedido()` | Camino alternativo vía State Pattern (`PendingPaymentState` + estrategia CASH) |

**Importante para el diagrama:** `CashPaymentStrategy` **no** debe mostrar dependencias a `PedidoRepository`, `PedidoMapper` ni `NotificationBroker`. Esas flechas van desde **`PagoService`**.

### 3.3 Corrección aplicada (marzo de la tarea de calidad)

**Problema detectado:** se simplificó `CashPaymentStrategy` quitando persistencia y notificación, pero `PagoService` no compensaba el comportamiento → tests fallaban y el flujo en producción quedaba incompleto.

**Solución:** mantener estrategia liviana + post-procesamiento en `PagoService.iniciarPago()`:

```
strategy.procesarPago(...)
  → si metodo == CASH y result.estado == "PENDING_CASHIER":
       pedido.transicionarEstado(WaitingCashierState)
       pedidoRepository.save(pedido)
       notificationBroker.notificarCajero(...)
```

**Archivos:**

- `infrastructure/payment/CashPaymentStrategy.java`
- `application/service/PagoService.java` (bloque post-estrategia para CASH)

---

## 4. Diagramas de secuencia a crear o actualizar

### 4.1 Pago en efectivo — iniciar (`PagoService`)

```
Comensal → PagoController.iniciarPago
         → PagoService.iniciarPago
         → CashPaymentStrategy.procesarPago  [retorna PENDING_CASHIER]
         → PagoService: transicionarEstado(WAITING_CASHIER)
         → PedidoRepository.save
         → NotificationBroker.notificarCajero  (WebSocket /topic/cajero)
         → respuesta PagoResponseDTO
```

### 4.2 Pago en efectivo — confirmar pedido vía State (`PedidoService`)

```
Mesero/Comensal → PedidoController.confirmar
                → PedidoService.confirmarPedido
                → PendingPaymentState.procesar(pedido, CashPaymentStrategy)
                → WaitingCashierState
                → creación de Pago (exitoso=false)
                → NotificationBroker.notificarCambioEstado
```

*Nota:* existen **dos caminos** hacia `WAITING_CASHIER`. Documentar ambos o unificar en un solo diagrama con nota «alternativa».

### 4.3 Pago en efectivo — confirmación del cajero

```
Cajero → PagoController.confirmarEfectivo
       → PagoService.confirmarEfectivo
       → validar rol CAJERO
       → pago.exitoso = true
       → pedido.transicionarEstado(ConfirmedState)
       → FidelizacionService.acumularPuntos
       → NotificationBroker.notificarCambioEstado
```

### 4.4 Pago digital (Wompi)

```
Comensal → PagoService.iniciarPago
         → WompiDigitalStrategy.procesarPago
         → WompiClient.crearTransaccion
              ├─ sin private-key → MODO SANDBOX (respuesta MOCK)
              └─ error de red → PaymentException (no simular fallo)
         → guardar transaccionExternaId en Pago
         → urlRedireccion al checkout

Webhook Wompi → WebhookController → PagoService.confirmarPagoDigital
              → si APPROVED → ConfirmedState + fidelización + notificación
```

---

## 5. WompiClient — comportamiento para diagramas

| Escenario | Comportamiento implementado | Qué dibujar |
|-----------|----------------------------|-------------|
| `wompi.private-key` vacía | Log `MODO SANDBOX`, respuesta simulada MOCK | Rama «desarrollo / pruebas» |
| `transactionId` empieza con `MOCK-` | Consulta simulada APPROVED | Igual |
| Error HTTP de Wompi | `PaymentException` con mensaje de API | Excepción |
| Fallo de conexión (timeout, red) | `PaymentException` — *no* simular pago | Excepción (producción) |

**Archivo:** `infrastructure/payment/wompi/WompiClient.java`

---

## 6. Modelo de usuarios — atributo `turno`

### En UML v1.0

`turno` aparece conceptualmente en `Staff` (Cocinero, Mesero, Cajero, Administrador).

### En implementación (JPA SINGLE_TABLE)

- Columna `turno` está en la tabla/clase base `Usuario`.
- Solo la poblan subclases de `Staff`.
- En `Comensal` siempre es `null`.

**Anotación sugerida en el diagrama de herencia:**

> *`turno`: nullable en `Usuario`; semántica exclusiva de `Staff` por herencia SINGLE_TABLE.*

**Archivo:** `domain/model/usuario/Usuario.java`

---

## 7. Entidad `Pedido` — trazabilidad de transiciones

Cambio de calidad (no altera el flujo de negocio del diagrama):

| Antes | Después |
|-------|---------|
| `public void validarTransicion(OrderState)` | `private void registrarTransicion(OrderState)` |

La validación de reglas de negocio queda en las clases `OrderState`; `Pedido` solo registra en log la transición antes de persistir el nuevo enum.

**Archivo:** `domain/model/pedido/Pedido.java`

---

## 8. Base de datos — migración V5

Archivo: `src/main/resources/db/migration/V5__add_missing_indexes.sql`

| Índice | Tabla | Columnas | Motivo |
|--------|-------|----------|--------|
| `idx_notificaciones_atendida` | `notificaciones_mesa` | `(atendida, fecha_solicitud)` | Panel mesero: solicitudes no atendidas ordenadas por fecha |
| `idx_pedidos_comensal_estado` | `pedidos` | `(comensal_id, estado)` | Historial por comensal en estado `DELIVERED` |

No hay entidades nuevas; solo optimización. Opcional en diagrama físico o como nota de «índices de soporte».

---

## 9. Notificaciones y WebSocket

| Evento | Mecanismo | Destino |
|--------|-----------|---------|
| Pedido esperando caja | `NotificationBroker.notificarCajero()` | STOMP `/topic/cajero` |
| Cambio de estado general | `NotificationBroker.notificarCambioEstado()` | Cocina / mesero (según implementación) |

Si el diagrama de componentes solo muestra `NotificacionService`, agregar **`NotificationBroker`** y el tópico del cajero.

---

## 10. Checklist para actualizar Visual Paradigm

Usar `VisualParadigmDiagramasEditable.vpp` en `docs/`:

- [ ] **Class Diagram:** agregar `WaitingCashierState`, enum `WAITING_CASHIER`, anotación HU-04
- [ ] **Class Diagram:** quitar dependencias de infraestructura en `CashPaymentStrategy`; enlazar a `PagoService`
- [ ] **Class Diagram:** nota en `Usuario.turno` (SINGLE_TABLE)
- [ ] **State Diagram:** insertar `WAITING_CASHIER` entre `PENDING_PAYMENT` y `CONFIRMED` para rama efectivo
- [ ] **Sequence — iniciar pago efectivo:** Comensal → PagoService → Strategy → transición → notificación cajero
- [ ] **Sequence — confirmar efectivo:** Cajero → PagoService → CONFIRMED
- [ ] **Sequence — pago digital:** Wompi + webhook; ramas sandbox y excepción
- [ ] **Component Diagram:** `NotificationBroker`, `WompiClient`, `PagoService` como orquestador
- [ ] **Deployment / Physical (opcional):** índices V5
- [ ] **README del repo:** actualizar línea de estados si aún dice solo 4 estados base

---

## 11. Trazabilidad con requerimientos

| ID | Requerimiento | Cambio en implementación / diagrama |
|----|---------------|-------------------------------------|
| **HU-04** | Pago en efectivo con confirmación en caja | Estado `WAITING_CASHIER`, notificación al cajero, confirmación por `PagoService.confirmarEfectivo` |
| **RF-002** | Cajero valida recepción de dinero | Flujo cajero en secuencia 4.3 |
| **UML v1.0** | Cuatro estados base del pedido | Se mantienen; `WAITING_CASHIER` es extensión documentada |

Fuente: `Documento_Requerimientos_Final.pdf` en `docs/`.

---

## 12. Archivos tocados en las tareas de alineación

| Archivo | Tipo de cambio |
|---------|----------------|
| `domain/enums/OrderStatus.java` | Javadoc + comentario inline `WAITING_CASHIER` |
| `domain/order/state/WaitingCashierState.java` | Javadoc de diseño |
| `infrastructure/payment/CashPaymentStrategy.java` | SRP: solo retorna resultado |
| `application/service/PagoService.java` | Orquestación post-pago efectivo |
| `domain/model/pedido/Pedido.java` | `registrarTransicion` privado |
| `infrastructure/payment/wompi/WompiClient.java` | Errores de conexión + log sandbox |
| `domain/model/usuario/Usuario.java` | Javadoc `turno` |
| `db/migration/V5__add_missing_indexes.sql` | Índices nuevos |
| Tests unitarios de pago | Ajustados a nueva separación de responsabilidades |

---

## 13. Versión sugerida para los diagramas

Al exportar las imágenes actualizadas, usar sufijo coherente, por ejemplo:

- `E-CODE BYSTRO Class Diagram v1.1.jpg`
- Mantener `v1.0` en archivos históricos sin borrar

Incluir en la leyenda del diagrama:

> **v1.1** — Extensión `WAITING_CASHIER` (HU-04), orquestación de pago efectivo en `PagoService`, manejo de errores Wompi.

---

*Documento generado para alinear la documentación UML con el código del backend E-Code Bystro. Actualizar este archivo si el código evoluciona.*
