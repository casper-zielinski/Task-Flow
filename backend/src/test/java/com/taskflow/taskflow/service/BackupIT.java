package com.taskflow.taskflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.StatusChangeEntity;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.repository.StatusChangeRepository;
import com.taskflow.taskflow.repository.TaskRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integration test of the backup: reads the tasks from the real PostgreSQL database and writes the
 * backup file into a temporary folder. The test transaction is rolled back afterwards.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BackupIT {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T08:00:00Z");

    @TempDir
    private Path directory;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StatusChangeRepository statusChangeRepository;

    @Test
    void writeBackupFile_containsTasksFromDatabase() throws Exception {
        // start with an empty table, so the backup contains only the task of this test
        statusChangeRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
        TaskEntity task = TaskEntity.builder()
                .title("Backup testen")
                .priority(Priority.MITTEL)
                .status(Status.OFFEN)
                .createdAt(CREATED_AT)
                .changedAt(CREATED_AT)
                .build();
        task.getStatusHistory().add(StatusChangeEntity.builder()
                .task(task).status(Status.OFFEN).changedAt(CREATED_AT).build());
        taskRepository.save(task);
        BackupService service = new BackupService(taskRepository, MAPPER, directory, 7);

        Path file = service.writeBackupFile();

        assertThat(file).exists().hasParent(directory);
        JsonNode backup = MAPPER.readTree(Files.readString(file));
        assertThat(backup.get("taskCount").asInt()).isEqualTo(1);
        JsonNode savedTask = backup.get("tasks").get(0);
        assertThat(savedTask.get("title").asString()).isEqualTo("Backup testen");
        assertThat(savedTask.get("priority").asString()).isEqualTo("MITTEL");
        assertThat(savedTask.get("statusHistory").get(0).get("status").asString()).isEqualTo("OFFEN");
    }
}
