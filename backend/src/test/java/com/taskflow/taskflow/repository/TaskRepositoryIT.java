package com.taskflow.taskflow.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.StatusChangeEntity;
import com.taskflow.taskflow.entity.TaskEntity;

import jakarta.persistence.EntityManager;

/**
 * Integration test with the real PostgreSQL database: save a task, load it again and check every field.
 * The test runs in a transaction that is rolled back afterwards, so no data is left in the database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskRepositoryIT {

    private static final Instant CREATED_AT = Instant.parse("2026-12-01T08:00:00Z");
    private static final Instant CHANGED_AT = Instant.parse("2026-12-02T10:30:00Z");

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void saveAndReload_keepsAllFields() {
        TaskEntity task = TaskEntity.builder()
                .title("Bericht schreiben")
                .description("Kapitel 1 bis 3")
                .priority(Priority.HOCH)
                .status(Status.IN_BEARBEITUNG)
                .dueDate(LocalDate.parse("2026-12-24"))
                .createdAt(CREATED_AT)
                .changedAt(CHANGED_AT)
                .build();
        task.getStatusHistory().add(StatusChangeEntity.builder()
                .task(task).status(Status.OFFEN).changedAt(CREATED_AT).build());
        task.getStatusHistory().add(StatusChangeEntity.builder()
                .task(task).status(Status.IN_BEARBEITUNG).changedAt(CHANGED_AT).build());

        Integer id = taskRepository.save(task).getId();
        // write to the database and forget the cached object, so findById really reads from the database
        entityManager.flush();
        entityManager.clear();

        TaskEntity loaded = taskRepository.findById(id).orElseThrow();
        assertThat(loaded.getId()).isEqualTo(id);
        assertThat(loaded.getTitle()).isEqualTo("Bericht schreiben");
        assertThat(loaded.getDescription()).isEqualTo("Kapitel 1 bis 3");
        assertThat(loaded.getPriority()).isEqualTo(Priority.HOCH);
        assertThat(loaded.getStatus()).isEqualTo(Status.IN_BEARBEITUNG);
        assertThat(loaded.getDueDate()).isEqualTo(LocalDate.parse("2026-12-24"));
        assertThat(loaded.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(loaded.getChangedAt()).isEqualTo(CHANGED_AT);

        assertThat(loaded.getStatusHistory()).hasSize(2);
        assertThat(loaded.getStatusHistory().get(0).getStatus()).isEqualTo(Status.OFFEN);
        assertThat(loaded.getStatusHistory().get(0).getChangedAt()).isEqualTo(CREATED_AT);
        assertThat(loaded.getStatusHistory().get(1).getStatus()).isEqualTo(Status.IN_BEARBEITUNG);
        assertThat(loaded.getStatusHistory().get(1).getChangedAt()).isEqualTo(CHANGED_AT);
    }
}
