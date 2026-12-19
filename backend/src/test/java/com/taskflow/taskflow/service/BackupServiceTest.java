package com.taskflow.taskflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.taskflow.taskflow.dto.BackupResponse;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.StatusChangeEntity;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.repository.TaskRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class BackupServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T08:00:00Z");
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    @TempDir
    private Path directory;

    private TaskRepository repository;
    private BackupService service;

    @BeforeEach
    void setUp() {
        repository = mock(TaskRepository.class);
        service = new BackupService(repository, MAPPER, directory, 7);
    }

    private static TaskEntity taskWithHistory() {
        TaskEntity task = TaskEntity.builder().id(1).title("Write report").priority(Priority.HOCH)
                .status(Status.IN_BEARBEITUNG).dueDate(LocalDate.parse("2026-12-24"))
                .createdAt(CREATED_AT).changedAt(CREATED_AT).build();
        task.getStatusHistory().add(StatusChangeEntity.builder().task(task).status(Status.OFFEN)
                .changedAt(CREATED_AT).build());
        task.getStatusHistory().add(StatusChangeEntity.builder().task(task).status(Status.IN_BEARBEITUNG)
                .changedAt(CREATED_AT.plusSeconds(60)).build());
        return task;
    }

    private List<String> backupFiles() throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void createBackup_containsAllTasksWithHistory() {
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of(taskWithHistory()));

        BackupResponse backup = service.createBackup();

        assertThat(backup.taskCount()).isEqualTo(1);
        assertThat(backup.tasks().getFirst().title()).isEqualTo("Write report");
        assertThat(backup.tasks().getFirst().statusHistory()).hasSize(2);
        assertThat(backup.createdAt()).isNotNull();
    }

    @Test
    void writeBackupFile_writesJsonWithTimestampInName() throws IOException {
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of(taskWithHistory()));

        Path file = service.writeBackupFile();

        assertThat(file.getFileName().toString())
                .matches("taskflow-backup-\\d{4}-\\d{2}-\\d{2}T\\d{2}-\\d{2}-\\d{2}Z\\.json");
        JsonNode json = MAPPER.readTree(Files.readString(file));
        assertThat(json.get("taskCount").asInt()).isEqualTo(1);
        assertThat(json.get("tasks").get(0).get("title").asString()).isEqualTo("Write report");
        assertThat(json.get("tasks").get(0).get("dueDate").asString()).isEqualTo("2026-12-24");
        assertThat(json.get("tasks").get(0).get("statusHistory")).hasSize(2);
        assertThat(backupFiles()).containsExactly(file.getFileName().toString());
    }

    @Test
    void writeBackupFile_withoutTasks_writesEmptyList() throws IOException {
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        Path file = service.writeBackupFile();

        JsonNode json = MAPPER.readTree(Files.readString(file));
        assertThat(json.get("taskCount").asInt()).isZero();
        assertThat(json.get("tasks")).isEmpty();
    }

    @Test
    void writeBackupFile_createsMissingDirectory() {
        Path missing = directory.resolve("nested/backups");
        service = new BackupService(repository, MAPPER, missing, 7);
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        Path file = service.writeBackupFile();

        assertThat(file).exists().hasParent(missing);
    }

    @Test
    void writeBackupFile_keepsOnlyTheNewestSeven() throws IOException {
        for (int day = 1; day <= 9; day++) {
            Instant old = Instant.parse("2020-01-0" + day + "T03:00:00Z");
            Files.writeString(directory.resolve(BackupService.fileName(old)), "{}");
        }
        Files.writeString(directory.resolve("notes.txt"), "not a backup");
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        Path newest = service.writeBackupFile();

        List<String> files = backupFiles();
        assertThat(files).hasSize(8).contains("notes.txt", newest.getFileName().toString());
        assertThat(files).doesNotContain(
                BackupService.fileName(Instant.parse("2020-01-01T03:00:00Z")),
                BackupService.fileName(Instant.parse("2020-01-02T03:00:00Z")),
                BackupService.fileName(Instant.parse("2020-01-03T03:00:00Z")));
        assertThat(files).contains(BackupService.fileName(Instant.parse("2020-01-04T03:00:00Z")));
    }

    @Test
    void writeBackupFile_directoryIsAFile_throwsWithPath() throws IOException {
        Path blocked = Files.writeString(directory.resolve("blocked"), "x");
        service = new BackupService(repository, MAPPER, blocked, 7);
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        assertThatThrownBy(() -> service.writeBackupFile())
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("blocked");
    }

    @Test
    void scheduledBackup_writesFile() throws IOException {
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        service.scheduledBackup();

        assertThat(backupFiles()).hasSize(1);
    }

    @Test
    void scheduledBackup_failure_doesNotThrow() throws IOException {
        Path blocked = Files.writeString(directory.resolve("blocked"), "x");
        service = new BackupService(repository, MAPPER, blocked, 7);
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of());

        assertThatCode(() -> service.scheduledBackup()).doesNotThrowAnyException();
    }

    @Test
    void fileName_usesUtcTimestamp() {
        assertThat(BackupService.fileName(Instant.parse("2026-12-19T15:04:05Z")))
                .isEqualTo("taskflow-backup-2026-12-19T15-04-05Z.json");
    }
}
