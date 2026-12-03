package com.course.booking.config;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Віддає swagger-ui.css із webjar і дописує в кінець власні правила, які ховають блок "Servers",
 * тобто адресу сервера на головній сторінці Swagger UI (ЛР10, п.8).
 * Шлях до css із версією шукається шаблоном, тому код не залежить від версії springdoc.
 * Клас прихований від документації (@Hidden).
 */
@Hidden
@RestController
public class SwaggerCustomCssController {

    private static final String HIDE_SERVERS = """

            /* hide server URL block */
            .swagger-ui .scheme-container,
            .swagger-ui .servers,
            .swagger-ui .servers-title { display: none !important; }
            """;

    private volatile String css;

    @GetMapping(value = "/swagger-ui/swagger-ui.css", produces = "text/css")
    public ResponseEntity<String> swaggerCss() throws IOException {
        if (css == null) {
            css = loadOriginalCss() + HIDE_SERVERS;
        }
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS)).body(css);
    }

    private String loadOriginalCss() throws IOException {
        Resource[] found = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:META-INF/resources/webjars/swagger-ui/*/swagger-ui.css");
        if (found.length == 0) {
            return "";
        }
        try (var in = found[0].getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
