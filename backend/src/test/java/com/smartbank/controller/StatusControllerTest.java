package com.smartbank.controller;

import com.jayway.jsonpath.JsonPath;
import com.smartbank.entity.BankUser;
import com.smartbank.repository.BankUserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StatusControllerTest {
    @LocalServerPort
    private int port;

    @Autowired private JdbcTemplate jdbc;
    @Autowired private BankUserRepository users;
    @Autowired private EntityManager entityManager;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }

    @Test
    void statusReturnsExpectedJson() throws Exception {
        var response = client.send(request("/api/v1/status").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse(""))
                .startsWith("application/json");
        assertThat(JsonPath.<String>read(response.body(), "$.application")).isEqualTo("SmartBank");
        assertThat(JsonPath.<String>read(response.body(), "$.status")).isEqualTo("UP");
        assertThat(JsonPath.<String>read(response.body(), "$.mode")).isEqualTo("SIMULATION");
    }

    @Test
    void unknownEndpointRequiresAuthentication() throws Exception {
        var response = client.send(request("/api/v1/not-a-real-endpoint").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void statusRejectsPost() throws Exception {
        var response = client.send(request("/api/v1/status")
                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(405);
    }


    @Test
    void databaseStatusReturnsUp() throws Exception {
        var response = client.send(request("/api/v1/status/database").GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(JsonPath.<String>read(response.body(), "$.database")).isEqualTo("UP");
    }

    @Test
    void migrationsCreateExpectedTables() {
        var tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_name IN ('users','accounts','transactions','beneficiaries','audit_logs','flyway_schema_history')",
                String.class);
        assertThat(tables).contains("users", "accounts", "transactions", "beneficiaries",
                "audit_logs", "flyway_schema_history");
        Integer applied = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version IN ('1','2','3','4','5') AND success = TRUE",
                Integer.class);
        assertThat(applied).isEqualTo(5);
    }

    @Test
    @Transactional
    void jpaCanPersistAndReadUserWithRollback() {
        String email = "integration-" + UUID.randomUUID() + "@example.invalid";
        var user = new BankUser("Integration Test", email, "NOT_A_REAL_PASSWORD_HASH",
                "CUSTOMER", LocalDateTime.now(ZoneOffset.UTC));
        Long id = users.saveAndFlush(user).getId();
        entityManager.clear();
        var reloaded = users.findById(id).orElseThrow();
        assertThat(reloaded.getEmail()).isEqualTo(email);
        assertThat(reloaded.getRole()).isEqualTo("CUSTOMER");
        // Spring rolls back this test transaction; no test user is retained.
    }
}
