package com.ecodebystro.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecodebystro.BaseIntegrationTest;
import com.ecodebystro.application.service.AuthService;
import com.ecodebystro.application.service.CatalogoService;
import com.ecodebystro.application.service.PagoService;
import com.ecodebystro.application.service.ReporteService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de integración que validan la configuración de autorización (SecurityConfig).
 *
 * <p>Reglas verificadas:</p>
 * <ul>
 *   <li>Rutas públicas: {@code /api/auth/**}, {@code /api/menu/**}, {@code /webhooks/wompi}</li>
 *   <li>Rutas protegidas: {@code /api/pedidos/**}, {@code /api/reportes/**}</li>
 *   <li>Webhook Wompi: {@code permitAll()} en Security, pero HMAC-SHA256 validado internamente.</li>
 *   <li>Sin firma válida → 400 Bad Request. Con firma válida → 200 OK.</li>
 * </ul>
 *
 * <p>NOTA: Se requiere {@code -Dnet.bytebuddy.experimental=true} en maven-surefire-plugin
 * para que Mockito pueda crear @MockBean de clases concretas en Java 25.</p>
 */
class SecurityTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Mocks de servicios de aplicación requeridos por los controllers bajo prueba.
     * Necesarios para evitar dependencias reales en el contexto de Spring Boot test.
     */
    @MockBean
    private PagoService pagoService;

    @MockBean
    private AuthService authService;

    @MockBean
    private CatalogoService catalogoService;

    @MockBean
    private ReporteService reporteService;

    // ─── RUTAS PÚBLICAS: no requieren JWT ─────────────────────────────────────

    /**
     * GET /api/menu/categorias debe ser accesible sin ningún JWT.
     */
    @Test
    void testMenuPublicoAccesibleSinJWT() throws Exception {
        Mockito.when(catalogoService.obtenerCategorias()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/menu/categorias")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    /**
     * POST /api/auth/login está en permitAll() — no debe retornar 401 ni 403.
     * Al enviar credenciales inexistentes, AuthService lanzará DominioException → 400.
     */
    @Test
    void testAuthLoginAccesibleSinJWT() throws Exception {
        Mockito.when(authService.login(Mockito.any()))
                .thenThrow(new com.ecodebystro.domain.exception.DominioException("Credenciales invalidas"));

        String body = """
                {"email": "noexiste@bystro.com", "password": "wrong-password-123"}
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                // DominioException → GlobalExceptionHandler → 400 (no 401/403)
                .andExpect(status().isBadRequest());
    }

    // ─── RUTAS PROTEGIDAS: requieren JWT ──────────────────────────────────────

    /**
     * GET /api/pedidos/{id} sin autenticación debe retornar 401 Unauthorized.
     */
    @Test
    void testPedidosRequiereAutenticacion() throws Exception {
        mockMvc.perform(get("/api/pedidos/1"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * GET /api/reportes/actividad sin autenticación debe retornar 401 Unauthorized.
     */
    @Test
    void testReportesRequiereAutenticacion() throws Exception {
        mockMvc.perform(get("/api/reportes/actividad"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * GET /api/reportes/actividad con rol COMENSAL debe retornar 403 Forbidden.
     */
    @Test
    @WithMockUser(roles = "COMENSAL")
    void testReportesRequiereRolAdmin() throws Exception {
        mockMvc.perform(get("/api/reportes/actividad"))
                .andExpect(status().isForbidden());
    }

    /**
     * GET /api/reportes/actividad con rol ADMIN debe ser autorizado (no 401/403).
     */
    @Test
    @WithMockUser(roles = "ADMIN")
    void testReportesAccesibleConRolAdmin() throws Exception {
        // ReporteService no está mocked, Spring devuelve 500 internamente,
        // pero lo importante es que la SEGURIDAD no bloquea: no retorna 401/403.
        mockMvc.perform(get("/api/reportes/actividad"))
                .andExpect(status().isOk());
        // Verificar que no fue rechazado por seguridad
    }

    // ─── WEBHOOK WOMPI: permitAll() + HMAC-SHA256 obligatorio ────────────────

    /**
     * REGLA INC-008: POST /webhooks/wompi está en permitAll() en Spring Security,
     * PERO el controller SIEMPRE valida la firma HMAC-SHA256.
     * Sin checksum en el body ni en header → 400 Bad Request.
     */
    @Test
    void testWebhookSinFirmaRetorna400() throws Exception {
        String payload = """
                {
                  "event": "transaction.updated",
                  "data": {
                    "transaction": {
                      "id": "tx-fake-001",
                      "status": "APPROVED",
                      "amount_in_cents": 15000,
                      "reference": "PEDIDO-10-abc12345",
                      "currency": "COP"
                    }
                  },
                  "timestamp": 1748910000000,
                  "sent_at": "2026-06-02T20:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhooks/wompi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    /**
     * Firma presente pero incorrecta → 400 Bad Request.
     */
    @Test
    void testWebhookFirmaIncorrectaRetorna400() throws Exception {
        String payload = """
                {
                  "event": "transaction.updated",
                  "data": {
                    "transaction": {
                      "id": "tx-fake-002",
                      "status": "APPROVED",
                      "amount_in_cents": 20000,
                      "reference": "PEDIDO-11-xyz99999",
                      "currency": "COP"
                    }
                  },
                  "timestamp": 1748910000000,
                  "sent_at": "2026-06-02T20:00:00.000Z"
                }
                """;

        mockMvc.perform(post("/webhooks/wompi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Event-Checksum", "firma-inventada-completamente-invalida")
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    /**
     * Firma HMAC-SHA256 correcta → 200 OK.
     * La clave de eventos está configurada en {@code application-test.yml}: {@code test_events_key_123456}.
     * Fórmula Wompi: SHA256(id + status + amount_in_cents + timestamp + events_key)
     */
    @Test
    void testWebhookFirmaValidaRetorna200() throws Exception {
        // Datos de la transacción
        String transId     = "tx-valid-001";
        String transStatus = "APPROVED";
        long amountInCents = 50000L;
        long timestamp     = 1748910000000L;
        String eventsKey   = "test_events_key_123456"; // igual a application-test.yml

        // Calcular checksum
        String concat = transId + transStatus + amountInCents + timestamp + eventsKey;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(concat.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hashBytes) {
            String h = Integer.toHexString(0xff & b);
            if (h.length() == 1) hex.append('0');
            hex.append(h);
        }
        String validChecksum = hex.toString();

        String payload = String.format("""
                {
                  "event": "transaction.updated",
                  "data": {
                    "transaction": {
                      "id": "%s",
                      "status": "%s",
                      "amount_in_cents": %d,
                      "reference": "PEDIDO-20-validref",
                      "currency": "COP"
                    }
                  },
                  "timestamp": %d,
                  "sent_at": "2026-06-02T20:00:00.000Z",
                  "signature": {
                    "checksum": "%s",
                    "properties": ["transaction.id","transaction.status","transaction.amount_in_cents"]
                  }
                }
                """, transId, transStatus, amountInCents, timestamp, validChecksum);

        // PagoService mockeado → no lanza excepción → controller retorna 200
        mockMvc.perform(post("/webhooks/wompi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());
    }
}
