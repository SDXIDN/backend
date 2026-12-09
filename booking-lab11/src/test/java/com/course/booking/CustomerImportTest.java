package com.course.booking;

import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ЛР11 пп.6-12: chunk-імпорт CSV, skip, identity імпорту, 202/статус, 409, path traversal. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@ActiveProfiles("h2")
class CustomerImportTest {

    @TempDir
    static Path importDir;

    private static final String RUN = UUID.randomUUID().toString().substring(0, 8);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.import.directory", () -> importDir.toString());
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CustomerRepository customerRepository;

    private String email(String name) {
        return name + "." + RUN + "@example.com";
    }

    @BeforeAll
    static void writeCsv() throws IOException {
        Files.writeString(importDir.resolve("customers.csv"), String.join("\n",
                "fullName,email,phone",
                "New One," + "one." + RUN + "@example.com,+380501111111",       // line 2: new
                "New Two," + "two." + RUN + "@example.com,",                      // line 3: new, no phone
                "Bad Mail,not-an-email,+380501111112",                            // line 4: invalid, skipped
                "just-one-column",                                                // line 5: wrong column count, skipped
                "Dup One," + "one." + RUN + "@example.com,+380501111113",         // line 6: duplicate in file, skipped
                "Changed Name," + "exist." + RUN + "@example.com,+380509999999",  // line 7: existing, updated
                "Same Name," + "same." + RUN + "@example.com,+380508888888",      // line 8: existing, unchanged
                ""));
    }

    private void existingCustomer(String local, String name, String phone) {
        CustomerEntity customer = new CustomerEntity();
        customer.setFullName(name);
        customer.setEmail(local + "." + RUN + "@example.com");
        customer.setPhone(phone);
        customerRepository.save(customer);
    }

    private long start(String file, boolean force) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/admin/imports/customers")
                        .param("fileName", file).param("force", String.valueOf(force))
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Location"))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.executionId")).longValue();
    }

    private String awaitFinished(long id) {
        return await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(200)).until(() -> {
            String json = mvc.perform(get("/api/v1/admin/imports/" + id).with(httpBasic("admin", "admin")))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String state = JsonPath.read(json, "$.status");
            return state.equals("COMPLETED") || state.equals("FAILED") ? json : null;
        }, json -> json != null);
    }

    @Test
    void import_createsUpdatesFiltersAndSkips_asBatchImportIdentity(CapturedOutput output) throws Exception {
        existingCustomer("exist", "Old Name", "+380500000000");
        existingCustomer("same", "Same Name", "+380508888888");

        long id = start("customers.csv", false);
        String json = awaitFinished(id);

        assertThat((String) JsonPath.read(json, "$.status")).isEqualTo("COMPLETED");
        assertThat(((Number) JsonPath.read(json, "$.write")).longValue()).isEqualTo(3);   // 2 нових + 1 оновлений
        assertThat(((Number) JsonPath.read(json, "$.filter")).longValue()).isEqualTo(1);  // без змін
        assertThat(((Number) JsonPath.read(json, "$.skip")).longValue()).isEqualTo(3);    // рядки 4, 5, 6
        assertThat(((Number) JsonPath.read(json, "$.read")).longValue()).isEqualTo(6);

        CustomerEntity created = customerRepository.findByEmailIgnoreCase(email("one")).orElseThrow();
        assertThat(created.getCreatedBy()).isEqualTo("batch-import");
        CustomerEntity updated = customerRepository.findByEmailIgnoreCase(email("exist")).orElseThrow();
        assertThat(updated.getFullName()).isEqualTo("Changed Name");
        assertThat(updated.getUpdatedBy()).isEqualTo("batch-import");
        CustomerEntity unchanged = customerRepository.findByEmailIgnoreCase(email("same")).orElseThrow();
        assertThat(unchanged.getUpdatedBy()).isNotEqualTo("batch-import");

        assertThat(output.getAll()).contains("line=4").contains("line=5").contains("line=6");

        mvc.perform(get("/api/v1/admin/history/customers/" + created.getId()).with(httpBasic("admin", "admin")))
                .andExpect(jsonPath("$[0].revisionAuthor").value("batch-import"));
    }

    @Test
    void repeatedImportOfSameFile_isRejectedWith409_unlessForced() throws Exception {
        Files.writeString(importDir.resolve("once.csv"),
                "fullName,email,phone\nOnce Only," + email("once") + ",\n");
        awaitFinished(start("once.csv", false));

        mvc.perform(post("/api/v1/admin/imports/customers").param("fileName", "once.csv")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isConflict());

        long forced = start("once.csv", true);
        assertThat((String) JsonPath.read(awaitFinished(forced), "$.status")).isEqualTo("COMPLETED");
    }

    @Test
    void pathTraversalAndBadNames_areRejected() throws Exception {
        for (String name : new String[]{"../secret.csv", "..\\secret.csv", "/etc/passwd", "sub/dir.csv", "customers.txt", "%2e%2e/x.csv"}) {
            mvc.perform(post("/api/v1/admin/imports/customers").param("fileName", name)
                            .with(httpBasic("admin", "admin")))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/admin/imports/customers").param("fileName", "missing.csv")
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isNotFound());
    }

    @Test
    void importEndpoints_requireAdmin() throws Exception {
        mvc.perform(post("/api/v1/admin/imports/customers").param("fileName", "customers.csv"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/imports/customers").param("fileName", "customers.csv")
                        .with(httpBasic("user", "user")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/imports/999999").with(httpBasic("admin", "admin")))
                .andExpect(status().isNotFound());
    }
}
