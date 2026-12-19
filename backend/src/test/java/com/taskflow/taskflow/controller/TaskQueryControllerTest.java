package com.taskflow.taskflow.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.taskflow.taskflow.controller.queries.TaskQueryController;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskStatsResponse;
import com.taskflow.taskflow.exception.InvalidParameterException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import com.taskflow.taskflow.service.TaskQueryService;

@WebMvcTest(TaskQueryController.class)
class TaskQueryControllerTest {

    private static final Instant CREATED_AT = Instant.parse("2026-10-28T09:30:00Z");
    private static final TaskResponse TASK = new TaskResponse(1, "Write test cases", null, Priority.HOCH,
            Status.OFFEN, LocalDate.parse("2026-11-15"), CREATED_AT, CREATED_AT);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskQueryService service;

    private static void expectErrorSchema(ResultActions result, int status) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").doesNotExist())
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    // ---------- GET /tasks ----------

    private static Page<TaskResponse> page(int page, int size, long total) {
        return new PageImpl<>(List.of(TASK), PageRequest.of(page, size), total);
    }

    @Test
    void getTasks_withoutPaging_usesFirstPageOf50AndReturnsListWithTotalCount() throws Exception {
        when(service.getTasks(null, null, null, null, 0, 50)).thenReturn(page(0, 50, 1));

        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Write test cases"))
                .andExpect(jsonPath("$[0].description").doesNotExist());
    }

    @Test
    void getTasks_passesFiltersAndPagingToService() throws Exception {
        when(service.getTasks(Status.OFFEN, Priority.HOCH, "today", "test", 2, 10)).thenReturn(page(2, 10, 21));

        mockMvc.perform(get("/tasks?status=OFFEN&priority=HOCH&due=today&search=test&page=2&size=10"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "21"))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getTasks_nonNumericSize_returns400() throws Exception {
        ResultActions result = mockMvc.perform(get("/tasks?size=viele"));

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value("Parameter 'size' must be an integer."));
        verify(service, never()).getTasks(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void getTasks_sizeRejectedByService_returns400() throws Exception {
        when(service.getTasks(null, null, null, null, 0, 1000))
                .thenThrow(new InvalidParameterException("Parameter 'size' must be between 1 and 500."));

        ResultActions result = mockMvc.perform(get("/tasks?size=1000"));

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value("Parameter 'size' must be between 1 and 500."));
    }

    @Test
    void getTasks_unknownStatus_returns400WithAllowedValues() throws Exception {
        ResultActions result = mockMvc.perform(get("/tasks?status=FERTIG"));

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value(
                "Parameter 'status' must be one of: OFFEN, IN_BEARBEITUNG, ABGESCHLOSSEN."));
        verify(service, never()).getTasks(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void getTasks_unknownPriority_returns400WithAllowedValues() throws Exception {
        ResultActions result = mockMvc.perform(get("/tasks?priority=SUPER"));

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value(containsString("NIEDRIG, MITTEL, HOCH")));
    }

    @Test
    void getTasks_unknownDueFilter_returns400() throws Exception {
        when(service.getTasks(isNull(), isNull(), eq("yesterday"), isNull(), eq(0), eq(50)))
                .thenThrow(new InvalidParameterException("Invalid value 'yesterday' for parameter 'due'."));

        expectErrorSchema(mockMvc.perform(get("/tasks?due=yesterday")), 400);
    }

    // ---------- GET /tasks/{id} ----------

    @Test
    void getTaskById_returns200WithHistory() throws Exception {
        when(service.getTaskById(1)).thenReturn(new TaskDetailResponse(1, "Write test cases", null,
                Priority.HOCH, Status.OFFEN, null, CREATED_AT, CREATED_AT, List.of()));

        mockMvc.perform(get("/tasks/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.statusHistory").isArray());
    }

    @Test
    void getTaskById_unknownId_returns404ErrorSchema() throws Exception {
        when(service.getTaskById(999)).thenThrow(new TaskNotFoundException(999));

        ResultActions result = mockMvc.perform(get("/tasks/999"));

        expectErrorSchema(result, 404);
        result.andExpect(jsonPath("$.message").value(containsString("GET /tasks")));
    }

    @Test
    void getTaskById_nonNumericId_returns400ErrorSchema() throws Exception {
        ResultActions result = mockMvc.perform(get("/tasks/abc"));

        expectErrorSchema(result, 400);
        result.andExpect(jsonPath("$.message").value("Parameter 'id' must be an integer."));
    }

    @Test
    void getTaskById_unexpectedError_returns500ErrorSchema() throws Exception {
        when(service.getTaskById(1)).thenThrow(new IllegalStateException("db down"));

        expectErrorSchema(mockMvc.perform(get("/tasks/1")), 500);
    }

    // ---------- GET /tasks/stats ----------

    @Test
    void getStats_returns200WithCounts() throws Exception {
        when(service.getTaskStats()).thenReturn(new TaskStatsResponse(
                Map.of(Status.OFFEN, 2L, Status.IN_BEARBEITUNG, 0L, Status.ABGESCHLOSSEN, 1L), 1));

        mockMvc.perform(get("/tasks/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byStatus.OFFEN").value(2))
                .andExpect(jsonPath("$.overdue").value(1));
    }
}
