package com.course.booking;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ЛР10: перевірка згенерованої специфікації /v3/api-docs. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class OpenApiDocsTest {

    private static final List<String> METHODS = List.of("get", "post", "put", "patch", "delete");

    @Autowired
    private MockMvc mvc;

    private String docs() throws Exception {
        return mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void info_containsNameDescriptionVersionAuthorAndLicense() throws Exception {
        String json = docs();

        assertThat(JsonPath.<String>read(json, "$.info.title")).isEqualTo("Booking Service API");
        assertThat(JsonPath.<String>read(json, "$.info.description")).isNotBlank();
        assertThat(JsonPath.<String>read(json, "$.info.version")).isEqualTo("1.0.0");
        assertThat(JsonPath.<String>read(json, "$.info.contact.name")).isNotBlank();
        assertThat(JsonPath.<String>read(json, "$.info.contact.email")).contains("@");
        assertThat(JsonPath.<String>read(json, "$.info.license.name")).isNotBlank();
    }

    @Test
    void servers_areRelative_noAbsoluteHostInSpec() throws Exception {
        String json = docs();

        assertThat(JsonPath.<List<String>>read(json, "$.servers[*].url")).containsExactly("/");
        assertThat(json).doesNotContain("localhost");
    }

    @Test
    void everyOperation_hasTagSummaryDescriptionAndResponses() throws Exception {
        String json = docs();
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(json, "$.paths");

        assertThat(paths).isNotEmpty();
        paths.forEach((path, item) -> item.forEach((method, op) -> {
            if (!METHODS.contains(method)) {
                return;
            }
            String where = method.toUpperCase() + " " + path;
            assertThat(op.get("tags")).as("tags " + where).isNotNull();
            assertThat((String) op.get("summary")).as("summary " + where).isNotBlank();
            assertThat((String) op.get("description")).as("description " + where).isNotBlank();
            assertThat((Map<?, ?>) op.get("responses")).as("responses " + where).isNotEmpty();
        }));
    }

    @Test
    void errors_areDocumentedWithApiErrorSchema() throws Exception {
        String json = docs();

        assertThat(JsonPath.<Object>read(json, "$.components.schemas.ApiError")).isNotNull();
        assertThat(JsonPath.<String>read(json, "$.paths['/api/v1/venues/{id}'].get.responses['404'].content['application/json'].schema['$ref']"))
                .endsWith("/ApiError");
        assertThat(JsonPath.<String>read(json, "$.paths['/api/v1/bookings'].post.responses['409'].description"))
                .contains("already booked");
    }

    @Test
    void schemas_containDtosButNoEntities() throws Exception {
        Map<String, Object> schemas = JsonPath.read(docs(), "$.components.schemas");

        assertThat(schemas.keySet()).contains("VenueDto", "VenueRequest", "BookingRequest", "BookingDetailsDto", "ApiError");
        assertThat(schemas.keySet()).noneMatch(name -> name.endsWith("Entity"));
        assertThat(JsonPath.<String>read(docs(), "$.components.schemas.VenueRequest.properties.name.description"))
                .isNotBlank();
    }

    @Test
    void swaggerUiCss_hidesServerBlock() throws Exception {
        mvc.perform(get("/swagger-ui/swagger-ui.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".swagger-ui .servers")));
    }
}
