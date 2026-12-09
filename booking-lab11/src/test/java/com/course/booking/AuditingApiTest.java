package com.course.booking;

import com.course.booking.customer.CustomerEntity;
import com.course.booking.customer.CustomerRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** ЛР11 пп.1-5: audit-поля, користувач із SecurityContext, відсутній користувач, історія Envers, доступ ADMIN. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AuditingApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private long createCustomer(MockHttpServletRequestBuilder request, String name) throws Exception {
        String email = "audit." + System.nanoTime() + "@example.com";
        String body = mvc.perform(request.contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"" + name + "\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void createdBy_comesFromSecurityContext() throws Exception {
        long id = createCustomer(post("/api/v1/customers").with(httpBasic("user", "user")), "Auth User");

        CustomerEntity saved = customerRepository.findById(id).orElseThrow();
        assertThat(saved.getCreatedBy()).isEqualTo("user");
        assertThat(saved.getUpdatedBy()).isEqualTo("user");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void noUser_auditedEntityIsStillSavedWithNullAuthor() throws Exception {
        long id = createCustomer(post("/api/v1/customers"), "Anonymous");

        CustomerEntity saved = customerRepository.findById(id).orElseThrow();
        assertThat(saved.getCreatedBy()).isNull();
        assertThat(saved.getUpdatedBy()).isNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void update_changesUpdatedByButKeepsCreatedBy() throws Exception {
        long id = createCustomer(post("/api/v1/customers").with(httpBasic("user", "user")), "Before");

        mvc.perform(patch("/api/v1/customers/" + id).with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"After\"}"))
                .andExpect(status().isOk());

        CustomerEntity saved = customerRepository.findById(id).orElseThrow();
        assertThat(saved.getCreatedBy()).isEqualTo("user");
        assertThat(saved.getUpdatedBy()).isEqualTo("admin");
    }

    @Test
    void history_listsEveryRevisionWithAuthorAndTime() throws Exception {
        long id = createCustomer(post("/api/v1/customers").with(httpBasic("user", "user")), "Version One");
        mvc.perform(patch("/api/v1/customers/" + id).with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Version Two\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/history/customers/" + id).with(httpBasic("admin", "admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].revisionType").value("ADD"))
                .andExpect(jsonPath("$[0].revisionAuthor").value("user"))
                .andExpect(jsonPath("$[0].snapshot.fullName").value("Version One"))
                .andExpect(jsonPath("$[0].revisionTime").exists())
                .andExpect(jsonPath("$[1].revisionType").value("MOD"))
                .andExpect(jsonPath("$[1].revisionAuthor").value("admin"))
                .andExpect(jsonPath("$[1].snapshot.fullName").value("Version Two"));
    }

    @Test
    void history_isAdminOnly() throws Exception {
        long id = createCustomer(post("/api/v1/customers"), "Secret");

        mvc.perform(get("/api/v1/admin/history/customers/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/history/customers/" + id).with(httpBasic("user", "user")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/history/customers/987654").with(httpBasic("admin", "admin")))
                .andExpect(status().isNotFound());
    }

    @Test
    void notAudited_updatedAtIsAbsentFromAuditTable() {
        Integer columns = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where lower(table_name) = 'customers_aud' and lower(column_name) = 'updated_at'
                """, Integer.class);
        Integer kept = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where lower(table_name) = 'customers_aud' and lower(column_name) = 'created_by'
                """, Integer.class);

        assertThat(columns).isZero();
        assertThat(kept).isEqualTo(1);
    }
}
