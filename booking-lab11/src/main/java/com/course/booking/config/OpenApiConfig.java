package com.course.booking.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Загальні метадані OpenAPI (ЛР10, п.7) та адреса сервера (п.8).
 *
 * <p>Сервер задано відносним шляхом "/": у специфікації (/v3/api-docs) немає абсолютної адреси
 * на кшталт http://localhost:8080, а Swagger UI надсилає запити на той самий хост, з якого відкрито сторінку.
 * Блок вибору серверів у самому UI додатково приховує {@link SwaggerCustomCssController}.
 */
@Configuration
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic",
        description = "Demo users: admin/admin (ADMIN) and user/user (USER)")
@OpenAPIDefinition(
        info = @Info(
                title = "Booking Service API",
                description = "REST API for booking rooms in venues: venues, rooms, amenities, customers, "
                        + "bookings and reviews. Every error is returned as an ApiError JSON object.",
                version = "1.0.0",
                contact = @Contact(
                        name = "Your Name",
                        email = "your.email@example.com",
                        url = "https://github.com/your-github-login"),
                license = @License(
                        name = "Apache License 2.0",
                        url = "https://www.apache.org/licenses/LICENSE-2.0")),
        servers = @Server(url = "/"))
public class OpenApiConfig {
}
