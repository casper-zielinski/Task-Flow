package com.taskflow.taskflow.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.taskflow.taskflow.controller.mutations.TaskMutationController;
import com.taskflow.taskflow.dto.FieldErrorResponse;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskInput;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskUpdate;
import com.taskflow.taskflow.exception.InvalidTaskException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import com.taskflow.taskflow.service.TaskMutationService;

/**
 * HTTP layer of POST, PUT and DELETE /tasks: status codes and the Error schema
 * ({@code {"status", "message"}}) from openapi.yaml. The service is mocked, no database is involved.
 */
@WebMvcTest(TaskMutationController.class)
class TaskMutationControllerTest {

    private static final String VALID_INPUT = """
            {"title":"Write test cases","priority":"HOCH","status":"OFFEN","dueDate":"2026-11-15"}""";
    private static final String VALID_UPDATE = """
            {"title":"Write test cases","priority":"HOCH","status":"IN_BEARBEITUNG"}""";
    private static final TaskResponse RESPONSE = new TaskResponse(1, "Write test cases", null, Priority.HOCH,
            Status.OFFEN, LocalDate.parse("2026-11-15"), Instant.parse("2026-10-28T09:30:00Z"),
            Instant.parse("2026-10-28T09:30:00Z"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskMutationService service;

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static void expectErrorSchema(ResultActions result, int status) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").doesNotExist())
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    // ---------- POST /tasks ----------

    @Test
    void post_validInput_returns201WithTask() throws Exception {
        when(service.createTask(any(TaskInput.class))).thenReturn(RESPONSE);

        send(post("/tasks"), VALID_INPUT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Write test cases"))
                .andExpect(jsonPath("$.status").value("OFFEN"));
    }

    @Test
    void post_invalidInput_returns400WithFieldErrors() throws Exception {
        when(service.createTask(any(TaskInput.class))).thenThrow(new InvalidTaskException(List.of(
                new FieldErrorResponse("title", "must not be empty."),
                new FieldErrorResponse("dueDate", "must be a valid date."))));

        ResultActions result = send(post("/tasks"), "{\"priority\":\"HOCH\"}");

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value(InvalidTaskException.FIELDS_INVALID_MESSAGE))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].field").value("title"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be empty."))
                .andExpect(jsonPath("$.errors[1].field").value("dueDate"));
    }

    @Test
    void post_unknownEnumValue_returns400ErrorSchemaWithoutCallingService() throws Exception {
        expectErrorSchema(send(post("/tasks"), "{\"title\":\"x\",\"priority\":\"SUPER\"}"), 400);

        verify(service, never()).createTask(any());
    }

    @Test
    void post_malformedJson_returns400ErrorSchema() throws Exception {
        expectErrorSchema(send(post("/tasks"), "{\"title\":"), 400);
    }

    @Test
    void post_missingBody_returns400ErrorSchema() throws Exception {
        expectErrorSchema(mockMvc.perform(post("/tasks").contentType(MediaType.APPLICATION_JSON)), 400);
    }

    @Test
    void post_unexpectedError_returns500ErrorSchema() throws Exception {
        when(service.createTask(any(TaskInput.class))).thenThrow(new IllegalStateException("db down"));

        ResultActions result = send(post("/tasks"), VALID_INPUT);

        expectErrorSchema(result, 500);
        result.andExpect(jsonPath("$.message").value("Unexpected error. Please try again later."));
    }

    // ---------- PUT /tasks/{id} ----------

    @Test
    void put_validUpdate_returns200WithTask() throws Exception {
        when(service.updateTask(eq(1), any(TaskUpdate.class))).thenReturn(RESPONSE);

        send(put("/tasks/1"), VALID_UPDATE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void put_unknownId_returns404ErrorSchema() throws Exception {
        when(service.updateTask(eq(999), any(TaskUpdate.class)))
                .thenThrow(new TaskNotFoundException(999));

        ResultActions result = send(put("/tasks/999"), VALID_UPDATE);

        expectErrorSchema(result, 404);
        result.andExpect(jsonPath("$.message").value(new TaskNotFoundException(999).getMessage()))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void put_invalidInput_returns400ErrorSchema() throws Exception {
        when(service.updateTask(anyInt(), any(TaskUpdate.class)))
                .thenThrow(new InvalidTaskException(List.of(new FieldErrorResponse("status", "is required."))));

        expectErrorSchema(send(put("/tasks/1"), "{\"title\":\"x\",\"priority\":\"HOCH\"}"), 400);
    }

    @Test
    void put_unknownEnumValue_returns400ErrorSchema() throws Exception {
        expectErrorSchema(send(put("/tasks/1"),
                "{\"title\":\"x\",\"priority\":\"HOCH\",\"status\":\"FERTIG\"}"), 400);

        verify(service, never()).updateTask(anyInt(), any());
    }

    @Test
    void put_nonNumericId_returns400ErrorSchema() throws Exception {
        expectErrorSchema(send(put("/tasks/abc"), VALID_UPDATE), 400);

        verify(service, never()).updateTask(anyInt(), any());
    }

    // ---------- DELETE /tasks/{id} ----------

    @Test
    void delete_existingId_returns204WithoutBody() throws Exception {
        mockMvc.perform(delete("/tasks/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).deleteTask(1);
    }

    @Test
    void delete_unknownId_returns404ErrorSchema() throws Exception {
        doThrow(new TaskNotFoundException(999)).when(service).deleteTask(999);

        expectErrorSchema(mockMvc.perform(delete("/tasks/999")), 404);
    }

    @Test
    void delete_nonNumericId_returns400ErrorSchema() throws Exception {
        expectErrorSchema(mockMvc.perform(delete("/tasks/abc")), 400);

        verify(service, never()).deleteTask(anyInt());
    }
}
