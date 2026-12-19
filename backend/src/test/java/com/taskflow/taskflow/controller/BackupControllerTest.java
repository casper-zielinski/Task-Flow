package com.taskflow.taskflow.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.taskflow.taskflow.controller.backup.BackupController;
import com.taskflow.taskflow.dto.BackupResponse;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.StatusChangeResponse;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.service.BackupService;

@WebMvcTest(BackupController.class)
class BackupControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-19T15:04:05Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BackupService service;

    @Test
    void downloadBackup_returnsJsonAsAttachment() throws Exception {
        TaskDetailResponse task = new TaskDetailResponse(1, "Write report", null, Priority.HOCH, Status.OFFEN,
                null, NOW, NOW, List.of(new StatusChangeResponse(Status.OFFEN, NOW)));
        when(service.createBackup()).thenReturn(new BackupResponse(NOW, 1, List.of(task)));

        mockMvc.perform(get("/backup"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Content-Disposition",
                        containsString("attachment; filename=\"taskflow-backup-2026-12-19T15-04-05Z.json\"")))
                .andExpect(jsonPath("$.createdAt").value("2026-12-19T15:04:05Z"))
                .andExpect(jsonPath("$.taskCount").value(1))
                .andExpect(jsonPath("$.tasks[0].title").value("Write report"))
                .andExpect(jsonPath("$.tasks[0].statusHistory[0].status").value("OFFEN"));
    }

    @Test
    void downloadBackup_unexpectedError_returns500WithErrorSchema() throws Exception {
        when(service.createBackup()).thenThrow(new IllegalStateException("database down"));

        mockMvc.perform(get("/backup"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
