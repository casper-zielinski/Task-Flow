package com.taskflow.taskflow.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.taskflow.taskflow.repository.TaskRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integration test of the REST API: starts the whole application on a random port and sends real HTTP requests.
 * Uses the real PostgreSQL database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskApiIT {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private TaskRepository taskRepository;

    private Integer createdId;

    @AfterEach
    void deleteCreatedTask() {
        // the server saves in its own transaction, so the test has to remove its task again
        if (createdId != null) {
            taskRepository.deleteById(createdId);
        }
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + "/api/v1" + path);
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void createTask_thenLoadIt() throws Exception {
        HttpResponse<String> created = post("/tasks",
                "{\"title\": \"Integrationstest\", \"priority\": \"HOCH\", \"dueDate\": \"2026-12-24\"}");

        assertThat(created.statusCode()).isEqualTo(201);
        JsonNode task = MAPPER.readTree(created.body());
        createdId = task.get("id").asInt();
        assertThat(task.get("title").asString()).isEqualTo("Integrationstest");
        assertThat(task.get("priority").asString()).isEqualTo("HOCH");
        assertThat(task.get("status").asString()).isEqualTo("OFFEN");
        assertThat(task.get("dueDate").asString()).isEqualTo("2026-12-24");

        HttpResponse<String> loaded = get("/tasks/" + createdId);

        assertThat(loaded.statusCode()).isEqualTo(200);
        JsonNode detail = MAPPER.readTree(loaded.body());
        assertThat(detail.get("title").asString()).isEqualTo("Integrationstest");
        assertThat(detail.get("statusHistory").size()).isEqualTo(1);
        assertThat(detail.get("statusHistory").get(0).get("status").asString()).isEqualTo("OFFEN");
    }

    // Mutant: .exposedHeaders("X-Total-Count") removed from CorsConfig.
    @Test
    void listTasks_exposesTotalCountHeaderForTheFrontend() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/tasks"))
                .header("Origin", "http://localhost:3000")
                .GET().build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("X-Total-Count")).isPresent();
        assertThat(response.headers().firstValue("Access-Control-Expose-Headers")).hasValue("X-Total-Count");
    }
}
