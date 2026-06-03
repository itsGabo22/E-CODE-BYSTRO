# E-Code Bystro Backend

Backend SaaS para restaurantes que digitaliza el flujo completo de atencion: exploracion de menu por QR, carrito temporal, pago, cocina, despacho y reportes administrativos.

## Arquitectura

El proyecto usa Java 17, Spring Boot 3.4.x, Maven, PostgreSQL 16, Redis 7, Flyway, Spring Security 6 con JWT stateless, WebSocket/STOMP, JPA/Hibernate 6, MapStruct, Lombok, Bean Validation y OpenAPI 3.

La base de paquetes es `com.ecodebystro` y el codigo mantiene cuatro capas explicitas:

- `domain/`: entidades, enums, interfaces de repositorio y patrones de dominio.
- `application/`: servicios, mappers y casos de uso.
- `presentation/`: controladores REST y DTOs request/response.
- `infrastructure/`: repositorios JPA, Redis, WebSocket, seguridad, health checks y clientes externos.

Patrones principales:

- State Pattern para el ciclo de vida de `Pedido`: `PENDING_PAYMENT -> CONFIRMED -> PREPARING -> READY -> DELIVERED`.
- Strategy Pattern para pagos: `PaymentStrategy`, `WompiDigitalStrategy` y `CashPaymentStrategy`.

## Requisitos

- Docker 24+
- Docker Compose 2+
- Java 17 y Maven 3.9+ solo si se ejecuta fuera de Docker

## Inicio Rapido

```bash
cp .env.example .env
```

Edita `.env` y cambia secretos (`JWT_SECRET`, `POSTGRES_PASSWORD`, `REDIS_PASSWORD`, llaves Wompi). Luego inicia la plataforma:

```bash
docker compose up -d
```

Servicios expuestos:

- Backend: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`

La imagen del backend usa build multi-stage con `maven:3.9-eclipse-temurin-17` y runtime `eclipse-temurin:17-jre-alpine`, usuario no-root y flags JVM para contenedor.

## Credenciales Demo

Las migraciones Flyway crean usuarios semilla. Todos usan la contrasena `Demo1234`.

| Rol | Email |
| --- | --- |
| COMENSAL | `comensal.demo@ecodebystro.com` |
| COCINERO | `cocinero.demo@ecodebystro.com` |
| MESERO | `mesero.demo@ecodebystro.com` |
| CAJERO | `cajero.demo@ecodebystro.com` |
| ADMIN | `admin.demo@ecodebystro.com` |

## Endpoints Principales

Healthcheck:

```bash
curl http://localhost:8080/actuator/health
```

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"admin.demo@ecodebystro.com\",\"password\":\"Demo1234\"}"
```

Menu publico:

```bash
curl http://localhost:8080/api/menu/categorias
curl http://localhost:8080/api/menu/productos
curl http://localhost:8080/api/menu/productos/1
```

El ultimo endpoint lista productos disponibles por categoria.

Crear pedido autenticado:

```bash
TOKEN="pega_aqui_el_jwt"
curl -X POST http://localhost:8080/api/pedidos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"mesaId\":\"MESA-01\",\"comensalId\":1}"
```

Notificacion de mesa:

```bash
curl -X POST http://localhost:8080/api/notificaciones/mesa \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"mesaId\":\"MESA-01\",\"tipo\":\"LLAMAR_MESERO\",\"comensalId\":1}"
```

Reportes administrativos:

```bash
curl "http://localhost:8080/api/reportes/ventas?desde=2026-01-01&hasta=2026-12-31" \
  -H "Authorization: Bearer $TOKEN"
```

Webhook Wompi:

```bash
curl -X POST http://localhost:8080/webhooks/wompi \
  -H "Content-Type: application/json" \
  -d "{}"
```

## Tests

```bash
mvn test
```

En Windows tambien puedes usar:

```powershell
.\mvnw.cmd test
```

## Estructura

```text
src/main/java/com/ecodebystro/
  application/
  domain/
  infrastructure/
  presentation/
  util/
src/main/resources/
  application.yml
  db/migration/
```

## Variables de Entorno

| Variable | Descripcion |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Perfil Spring activo, por defecto `dev`. |
| `POSTGRES_DB` | Base de datos creada por el contenedor PostgreSQL. |
| `POSTGRES_USER` | Usuario PostgreSQL del contenedor. |
| `POSTGRES_PASSWORD` | Password PostgreSQL del contenedor. |
| `DB_URL` | JDBC URL usada por Spring Boot. En Compose apunta a `postgresql`. |
| `DB_USER` | Usuario de conexion JDBC. |
| `DB_PASSWORD` | Password de conexion JDBC. |
| `REDIS_HOST` | Host Redis. En Compose apunta a `redis`. |
| `REDIS_PORT` | Puerto Redis. |
| `REDIS_PASSWORD` | Password Redis requerida por el contenedor. |
| `JWT_SECRET` | Secreto HMAC para firmar JWT. Debe tener entropia suficiente. |
| `JWT_EXPIRATION` | Expiracion de JWT en milisegundos. |
| `CORS_ALLOWED_ORIGINS` | Origenes permitidos para Customer App y Staff Hub, separados por coma. |
| `WOMPI_PUBLIC_KEY` | Llave publica Wompi. |
| `WOMPI_PRIVATE_KEY` | Llave privada Wompi. |
| `WOMPI_EVENTS_KEY` | Llave de eventos para validar webhooks Wompi. |
| `WOMPI_BASE_URL` | URL base de Wompi sandbox o produccion. |
| `WOMPI_WEBHOOK_SECRET` | Secreto adicional de webhook si aplica. |

## Validacion Final

1. Levantar servicios:

```bash
docker compose up -d
```

2. Verificar estado de contenedores; `postgresql`, `redis` y `backend` deben figurar como `healthy`:

```bash
docker compose ps
```

3. Verificar healthcheck del backend:

```bash
curl http://localhost:8080/actuator/health
```

4. Probar login con usuario demo:

```bash
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"email\":\"admin.demo@ecodebystro.com\",\"password\":\"Demo1234\"}"
```

5. Probar endpoint publico de menu:

```bash
curl http://localhost:8080/api/menu/productos
```

6. Verificar Swagger UI en el navegador:

```text
http://localhost:8080/swagger-ui.html
```

## Notas Para AWS

- Usar Amazon RDS PostgreSQL en lugar del contenedor local.
- Usar Amazon ElastiCache Redis con TLS/auth habilitado.
- Publicar la imagen backend en ECR y desplegar en ECS Fargate o EKS.
- Inyectar secretos con AWS Secrets Manager o SSM Parameter Store; no usar `.env` en produccion.
- Terminar TLS y CORS en ALB/API Gateway segun topologia del frontend.
- Exponer `/actuator/health` para health checks del load balancer y restringir detalles sensibles.
- Configurar backups, rotacion de credenciales, metricas CloudWatch y alarmas por latencia/error rate.
