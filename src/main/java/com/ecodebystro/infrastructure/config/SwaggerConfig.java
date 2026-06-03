package com.ecodebystro.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de OpenAPI 3 / Swagger UI para la documentacion de la API.
 */
@Configuration
public class SwaggerConfig {

    /**
     * Configura el documento OpenAPI con informacion del proyecto,
     * esquema de seguridad JWT y servidores.
     *
     * @return configuracion OpenAPI completa
     */
    @Bean
    public OpenAPI eCodeBystroOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-Code Bystro API")
                        .description("API REST del backend SaaS para restaurantes E-Code Bystro. "
                                + "Digitaliza el flujo completo: menu por QR, carrito, pago, cocina y despacho.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("E-Code Bystro Team")
                                .email("soporte@ecodebystro.com"))
                        .license(new License()
                                .name("Propietaria")
                                .url("https://ecodebystro.com")))
                .components(new Components()
                        .addSecuritySchemes("BearerAuth", new SecurityScheme()
                                .name("BearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token JWT obtenido desde /api/auth/login o /api/auth/register")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Servidor de desarrollo local"),
                        new Server()
                                .url("https://api.ecodebystro.com")
                                .description("Servidor de produccion")))
                .tags(List.of(
                        new Tag().name("Autenticacion")
                                .description("Login y registro de usuarios"),
                        new Tag().name("Menu")
                                .description("Menu publico del restaurante"),
                        new Tag().name("Pedidos")
                                .description("Gestion del ciclo de vida de pedidos"),
                        new Tag().name("Pagos")
                                .description("Procesamiento y confirmacion de pagos"),
                        new Tag().name("Notificaciones")
                                .description("Solicitudes de asistencia de mesa"),
                        new Tag().name("Fidelizacion")
                                .description("Programa de puntos de lealtad"),
                        new Tag().name("Reportes")
                                .description("Reportes y estadisticas operacionales")));
    }
}
