package com.taskflow.taskflow.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskStatsResponse;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.repository.StatusChangeRepository;
import com.taskflow.taskflow.repository.TaskRepository;

import jakarta.persistence.EntityManager;

/**
 * Filtering, sorting, pagination and statistics against the real PostgreSQL database.
 * Every test runs in a transaction that is rolled back afterwards, so existing data is not changed.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TaskQueryService.class)
class TaskQueryServiceDatabaseTest {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private TaskQueryService service;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private StatusChangeRepository statusChangeRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void emptyDatabase() {
        statusChangeRepository.deleteAllInBatch();
        taskRepository.deleteAllInBatch();
    }

    private TaskEntity save(String title, Priority priority, Status status, LocalDate dueDate) {
        return save(title, null, priority, status, dueDate);
    }

    private TaskEntity save(String title, String description, Priority priority, Status status, LocalDate dueDate) {
        Instant now = Instant.now();
        return taskRepository.save(TaskEntity.builder()
                .title(title)
                .description(description)
                .priority(priority)
                .status(status)
                .dueDate(dueDate)
                .createdAt(now)
                .changedAt(now)
                .build());
    }

    private List<String> titles(Status status, Priority priority, String due, String search) {
        return service.getTasks(status, priority, due, search, 0, 50).getContent().stream()
                .map(TaskResponse::title)
                .toList();
    }

    // ---------- sorting ----------

    @Test
    void noFilters_sortsByPriorityThenDueDateWithoutDueDateLast() {
        save("niedrig-today", Priority.NIEDRIG, Status.OFFEN, TODAY);
        save("hoch-in-3-days", Priority.HOCH, Status.OFFEN, TODAY.plusDays(3));
        save("mittel-no-date", Priority.MITTEL, Status.OFFEN, null);
        save("hoch-no-date", Priority.HOCH, Status.OFFEN, null);
        save("hoch-today", Priority.HOCH, Status.OFFEN, TODAY);

        assertThat(titles(null, null, null, null)).containsExactly(
                "hoch-today", "hoch-in-3-days", "hoch-no-date", "mittel-no-date", "niedrig-today");
    }

    // ---------- filters ----------

    @Test
    void statusFilter_returnsOnlyThatStatus() {
        save("open", Priority.HOCH, Status.OFFEN, null);
        save("in-progress", Priority.HOCH, Status.IN_BEARBEITUNG, null);
        save("done", Priority.HOCH, Status.ABGESCHLOSSEN, null);

        assertThat(titles(Status.IN_BEARBEITUNG, null, null, null)).containsExactly("in-progress");
    }

    @Test
    void priorityFilter_returnsOnlyThatPriority() {
        save("hoch", Priority.HOCH, Status.OFFEN, null);
        save("mittel", Priority.MITTEL, Status.OFFEN, null);
        save("niedrig", Priority.NIEDRIG, Status.OFFEN, null);

        assertThat(titles(null, Priority.MITTEL, null, null)).containsExactly("mittel");
    }

    @Test
    void dueOverdue_returnsPastDueDatesExceptCompletedTasks() {
        save("yesterday-open", Priority.HOCH, Status.OFFEN, TODAY.minusDays(1));
        save("last-year-in-progress", Priority.MITTEL, Status.IN_BEARBEITUNG, TODAY.minusYears(1));
        save("yesterday-done", Priority.HOCH, Status.ABGESCHLOSSEN, TODAY.minusDays(1));
        save("today", Priority.HOCH, Status.OFFEN, TODAY);
        save("no-date", Priority.HOCH, Status.OFFEN, null);

        assertThat(titles(null, null, "overdue", null)).containsExactly("yesterday-open", "last-year-in-progress");
    }

    @Test
    void dueToday_returnsOnlyTasksDueToday() {
        save("today-open", Priority.HOCH, Status.OFFEN, TODAY);
        save("today-done", Priority.MITTEL, Status.ABGESCHLOSSEN, TODAY);
        save("tomorrow", Priority.HOCH, Status.OFFEN, TODAY.plusDays(1));
        save("yesterday", Priority.HOCH, Status.OFFEN, TODAY.minusDays(1));
        save("no-date", Priority.HOCH, Status.OFFEN, null);

        assertThat(titles(null, null, "today", null)).containsExactly("today-open", "today-done");
    }

    @Test
    void dueThisWeek_returnsMondayToSundayOfTheCurrentWeek() {
        LocalDate monday = TODAY.with(DayOfWeek.MONDAY);
        LocalDate sunday = TODAY.with(DayOfWeek.SUNDAY);
        save("monday", Priority.HOCH, Status.OFFEN, monday);
        save("sunday", Priority.HOCH, Status.OFFEN, sunday);
        save("sunday-before", Priority.HOCH, Status.OFFEN, monday.minusDays(1));
        save("monday-after", Priority.HOCH, Status.OFFEN, sunday.plusDays(1));
        save("no-date", Priority.HOCH, Status.OFFEN, null);

        assertThat(titles(null, null, "thisWeek", null)).containsExactly("monday", "sunday");
    }

    @Test
    void search_matchesTitleOrDescriptionIgnoringCase() {
        save("Fix LOGIN bug", null, Priority.HOCH, Status.OFFEN, TODAY);
        save("Update page", "The login page looks broken", Priority.MITTEL, Status.OFFEN, null);
        save("Write tests", "Cover all endpoints", Priority.HOCH, Status.OFFEN, null);

        assertThat(titles(null, null, null, "Login")).containsExactly("Fix LOGIN bug", "Update page");
    }

    @Test
    void combinedFilters_mustAllMatch() {
        save("match", "login form", Priority.HOCH, Status.OFFEN, TODAY);
        save("wrong-status", "login form", Priority.HOCH, Status.ABGESCHLOSSEN, TODAY);
        save("wrong-priority", "login form", Priority.NIEDRIG, Status.OFFEN, TODAY);
        save("wrong-due", "login form", Priority.HOCH, Status.OFFEN, TODAY.plusDays(1));
        save("wrong-text", "logout form", Priority.HOCH, Status.OFFEN, TODAY);

        assertThat(titles(Status.OFFEN, Priority.HOCH, "today", "login")).containsExactly("match");
    }

    // ---------- pagination ----------

    @Test
    void pagination_returnsRequestedPageAndTotalCount() {
        for (int day = 1; day <= 5; day++) {
            save("day-" + day, Priority.HOCH, Status.OFFEN, TODAY.plusDays(day));
        }

        Page<TaskResponse> page = service.getTasks(null, null, null, null, 1, 2);

        assertThat(page.getContent()).extracting(TaskResponse::title).containsExactly("day-3", "day-4");
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
    }

    @Test
    void pagination_totalCountRespectsFilters() {
        save("open-1", Priority.HOCH, Status.OFFEN, null);
        save("open-2", Priority.HOCH, Status.OFFEN, null);
        save("done", Priority.HOCH, Status.ABGESCHLOSSEN, null);

        Page<TaskResponse> page = service.getTasks(Status.OFFEN, null, null, null, 0, 1);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void pagination_pageAfterTheLastOne_isEmpty() {
        save("only", Priority.HOCH, Status.OFFEN, null);

        Page<TaskResponse> page = service.getTasks(null, null, null, null, 3, 50);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void pagination_maxPageSizeIsAccepted() {
        save("only", Priority.HOCH, Status.OFFEN, null);

        assertThat(service.getTasks(null, null, null, null, 0, 500).getContent()).hasSize(1);
    }

    // ---------- statistics ----------

    @Test
    void stats_countsPerStatusAndOverdue() {
        save("open-overdue", Priority.HOCH, Status.OFFEN, TODAY.minusDays(2));
        save("open-today", Priority.HOCH, Status.OFFEN, TODAY);
        save("in-progress-overdue", Priority.HOCH, Status.IN_BEARBEITUNG, TODAY.minusDays(1));
        save("done-past", Priority.HOCH, Status.ABGESCHLOSSEN, TODAY.minusDays(5));
        save("open-no-date", Priority.HOCH, Status.OFFEN, null);

        TaskStatsResponse stats = service.getTaskStats();

        assertThat(stats.byStatus()).containsEntry(Status.OFFEN, 3L)
                .containsEntry(Status.IN_BEARBEITUNG, 1L)
                .containsEntry(Status.ABGESCHLOSSEN, 1L);
        assertThat(stats.overdue()).isEqualTo(2);
    }

    @Test
    void stats_emptyDatabase_hasAllStatusesWithZero() {
        TaskStatsResponse stats = service.getTaskStats();

        assertThat(stats.byStatus()).containsOnlyKeys(Status.values()).allSatisfy((status, count) ->
                assertThat(count).isZero());
        assertThat(stats.overdue()).isZero();
    }

    // ---------- indexes (quality goal 2) ----------

    @Test
    void indexesExistForFilterAndJoinColumns() {
        assertThat(indexDefinitions("tasks")).anyMatch(def -> def.contains("(status)"))
                .anyMatch(def -> def.contains("(priority)"))
                .anyMatch(def -> def.contains("(due_date)"));
        assertThat(indexDefinitions("status_changes")).anyMatch(def -> def.contains("(task_id)"));
    }

    @SuppressWarnings("unchecked")
    private List<String> indexDefinitions(String table) {
        return entityManager.createNativeQuery("select indexdef from pg_indexes where tablename = :table")
                .setParameter("table", table)
                .getResultList();
    }
}
