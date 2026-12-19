package com.taskflow.taskflow.service;

import com.taskflow.taskflow.dto.BackupResponse;
import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class BackupService {

    static final String FILE_PREFIX = "taskflow-backup-";
    static final String FILE_SUFFIX = ".json";

    private static final Logger LOG = LoggerFactory.getLogger(BackupService.class);
    // UTC and no colons, so the name is valid on Windows and sorts by time
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss'Z'")
            .withZone(ZoneOffset.UTC);

    private final TaskRepository taskRepository;
    private final ObjectMapper objectMapper;
    private final Path directory;
    private final int keep;

    public BackupService(TaskRepository taskRepository, ObjectMapper objectMapper,
            @Value("${taskflow.backup.directory}") Path directory,
            @Value("${taskflow.backup.keep}") int keep) {
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
        this.directory = directory;
        this.keep = keep;
    }

    public static String fileName(Instant createdAt) {
        return FILE_PREFIX + TIMESTAMP.format(createdAt) + FILE_SUFFIX;
    }

    @Transactional(readOnly = true)
    public BackupResponse createBackup() {
        List<TaskDetailResponse> tasks = taskRepository.findAllByOrderByIdAsc().stream()
                .map(TaskDetailResponse::from)
                .toList();
        return new BackupResponse(Instant.now(), tasks.size(), tasks);
    }

    public Path writeBackupFile() {
        BackupResponse backup = createBackup();
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(fileName(backup.createdAt()));
            // write to a temp file first, so a crash never leaves a half-written backup
            Path temp = Files.createTempFile(directory, FILE_PREFIX, ".tmp");
            objectMapper.writeValue(temp.toFile(), backup);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            deleteOldBackups();
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write backup to " + directory.toAbsolutePath(), e);
        }
    }

    @Scheduled(cron = "${taskflow.backup.cron}")
    public void scheduledBackup() {
        try {
            Path file = writeBackupFile();
            LOG.info("Backup written to {}", file.toAbsolutePath());
        } catch (RuntimeException e) {
            LOG.error("Scheduled backup failed", e);
        }
    }

    private void deleteOldBackups() throws IOException {
        List<Path> backups;
        try (Stream<Path> files = Files.list(directory)) {
            backups = files
                    .filter(file -> file.getFileName().toString().startsWith(FILE_PREFIX))
                    .filter(file -> file.getFileName().toString().endsWith(FILE_SUFFIX))
                    .sorted(Comparator.reverseOrder())
                    .toList();
        }
        for (Path old : backups.stream().skip(keep).toList()) {
            Files.delete(old);
        }
    }
}
