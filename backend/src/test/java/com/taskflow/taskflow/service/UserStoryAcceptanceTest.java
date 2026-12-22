package com.taskflow.taskflow.service;

import static com.taskflow.taskflow.service.UtilTest.ID;
import static com.taskflow.taskflow.service.UtilTest.OLD_CHANGED_AT;
import static com.taskflow.taskflow.service.UtilTest.existingTask;
import static com.taskflow.taskflow.service.UtilTest.givenExistingTask;
import static com.taskflow.taskflow.service.UtilTest.givenSaveReturnsArgument;
import static com.taskflow.taskflow.service.UtilTest.savedEntity;
import static com.taskflow.taskflow.service.UtilTest.validInput;
import static com.taskflow.taskflow.service.UtilTest.validUpdate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.StatusChangeResponse;
import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.dto.TaskInput;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskStatsResponse;
import com.taskflow.taskflow.dto.TaskUpdate;
import com.taskflow.taskflow.entity.StatusChangeEntity;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.exception.InvalidTaskException;
import com.taskflow.taskflow.repository.TaskRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserStoryAcceptanceTest {

    @Mock
    private TaskRepository repository;

    private TaskMutationService mutationService() {
        return new TaskMutationService(repository);
    }

    private TaskQueryService queryService() {
        return new TaskQueryService(repository);
    }

    private void givenFindAllReturnsEmptyPage() {
        when(repository.findAll(ArgumentMatchers.<Specification<TaskEntity>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());
    }

    private Pageable capturedPageable() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(ArgumentMatchers.<Specification<TaskEntity>>any(), captor.capture());
        return captor.getValue();
    }

    // US-01 Aufgabe anlegen – AK: Eine Aufgabe kann mit jeder Priorität (NIEDRIG, MITTEL, HOCH) angelegt werden.
    @ParameterizedTest
    @EnumSource(Priority.class)
    void createTask_acceptsEveryPriority(Priority priority) {
        givenSaveReturnsArgument(repository);
        TaskInput input = validInput();
        input.setPriority(priority);

        TaskResponse result = mutationService().createTask(input);

        assertThat(savedEntity(repository).getPriority()).isEqualTo(priority);
        assertThat(result.priority()).isEqualTo(priority);
    }

    // US-02 Status ändern – AK: Jeder Statuswechsel speichert automatisch einen Zeitstempel in der Historie.
    @ParameterizedTest
    @CsvSource({ "OFFEN, IN_BEARBEITUNG", "IN_BEARBEITUNG, ABGESCHLOSSEN", "ABGESCHLOSSEN, OFFEN" })
    void updateTask_statusChange_recordsTimestampInHistory(Status from, Status to) {
        givenSaveReturnsArgument(repository);
        givenExistingTask(repository, existingTask(from));
        TaskUpdate input = validUpdate();
        input.setStatus(to);

        mutationService().updateTask(ID, input);

        TaskEntity saved = savedEntity(repository);
        assertThat(saved.getStatusHistory()).extracting(StatusChangeEntity::getStatus).containsExactly(from, to);
        StatusChangeEntity latest = saved.getStatusHistory().getLast();
        assertThat(latest.getChangedAt()).isAfter(OLD_CHANGED_AT).isEqualTo(saved.getChangedAt());
    }

    // US-03 Aufgabe bearbeiten – AK: Ein zu langer Titel wird abgelehnt, die Meldung nennt Grenze und aktuelle
    // Länge, es wird nichts gespeichert.
    @Test
    void updateTask_titleTooLong_isRejectedWithHintAndNothingIsSaved() {
        givenExistingTask(repository, existingTask(Status.OFFEN));
        TaskUpdate input = validUpdate();
        input.setTitle("x".repeat(TaskMutationService.TITLE_MAX_LENGTH + 1));

        InvalidTaskException e = assertThrows(InvalidTaskException.class,
                () -> mutationService().updateTask(ID, input));

        assertThat(e.getErrors()).singleElement().satisfies(error -> {
            assertThat(error.field()).isEqualTo("title");
            assertThat(error.message()).contains("at most 100", "currently 101");
        });
        verify(repository, never()).save(any(TaskEntity.class));
    }

    // US-04 Liste ansehen – AK: Die Liste ist standardmäßig nach Priorität und danach nach Fälligkeit sortiert und
    // wird seitenweise geladen.
    @Test
    void getTasks_sortsByPriorityThenDueDateAndLoadsRequestedPage() {
        givenFindAllReturnsEmptyPage();

        queryService().getTasks(null, null, null, null, 2, 20);

        Pageable pageable = capturedPageable();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort().stream().map(Sort.Order::getProperty))
                .containsExactly("priority", "dueDate", "id");
        assertThat(pageable.getSort()).allMatch(Sort.Order::isAscending);
        assertThat(pageable.getSort().getOrderFor("dueDate").getNullHandling())
                .isEqualTo(Sort.NullHandling.NULLS_LAST);
    }

    // US-05 Nach Fälligkeit filtern – AK: Die Filter overdue, today und thisWeek werden akzeptiert und an die
    // Datenbank übergeben; ein leerer Suchbegriff schränkt die Liste nicht ein.
    @ParameterizedTest
    @CsvSource({ "overdue,", "today, ''", "thisWeek, '   '" })
    void getTasks_dueFilter_isAcceptedAndPassedToDatabase(String due, String search) {
        givenFindAllReturnsEmptyPage();

        Page<TaskResponse> result = queryService().getTasks(null, null, due, search, 0, 50);

        assertThat(result).isEmpty();
        verify(repository).findAll(ArgumentMatchers.<Specification<TaskEntity>>any(), any(Pageable.class));
    }

    // US-06 Detailansicht – AK: Die Detailansicht zeigt die vollständige Statushistorie in zeitlicher Reihenfolge.
    @Test
    void getTaskById_showsFullStatusHistoryOldestFirst() {
        TaskEntity task = existingTask(Status.OFFEN);
        Instant started = OLD_CHANGED_AT.plusSeconds(3600);
        Instant finished = OLD_CHANGED_AT.plusSeconds(7200);
        task.getStatusHistory().add(StatusChangeEntity.builder().task(task).status(Status.IN_BEARBEITUNG)
                .changedAt(started).build());
        task.getStatusHistory().add(StatusChangeEntity.builder().task(task).status(Status.ABGESCHLOSSEN)
                .changedAt(finished).build());
        when(repository.findById(ID)).thenReturn(Optional.of(task));

        TaskDetailResponse result = queryService().getTaskById(ID);

        assertThat(result.statusHistory()).containsExactly(
                new StatusChangeResponse(Status.OFFEN, OLD_CHANGED_AT),
                new StatusChangeResponse(Status.IN_BEARBEITUNG, started),
                new StatusChangeResponse(Status.ABGESCHLOSSEN, finished));
    }

    // US-07 Statistik – AK: Die Statistik enthält die Anzahl pro Status und die Anzahl überfälliger, nicht
    // abgeschlossener Aufgaben.
    @Test
    void getTaskStats_countsPerStatusAndOverdueOpenTasks() {
        when(repository.countByStatus(Status.OFFEN)).thenReturn(3L);
        when(repository.countByStatus(Status.IN_BEARBEITUNG)).thenReturn(2L);
        when(repository.countByStatus(Status.ABGESCHLOSSEN)).thenReturn(5L);
        when(repository.countByDueDateBeforeAndStatusNot(any(LocalDate.class), eq(Status.ABGESCHLOSSEN)))
                .thenReturn(1L);
        LocalDate before = LocalDate.now();

        TaskStatsResponse stats = queryService().getTaskStats();

        assertThat(stats.byStatus()).containsExactly(
                Map.entry(Status.OFFEN, 3L),
                Map.entry(Status.IN_BEARBEITUNG, 2L),
                Map.entry(Status.ABGESCHLOSSEN, 5L));
        assertThat(stats.overdue()).isEqualTo(1L);
        ArgumentCaptor<LocalDate> today = ArgumentCaptor.forClass(LocalDate.class);
        verify(repository).countByDueDateBeforeAndStatusNot(today.capture(), eq(Status.ABGESCHLOSSEN));
        assertThat(today.getValue()).isBetween(before, LocalDate.now());
    }

    // US-08 Backup – AK: Der Dateiname eines Backups enthält den Zeitstempel in UTC.
    @ParameterizedTest
    @CsvSource({
        "2026-12-19T03:00:00Z,      taskflow-backup-2026-12-19T03-00-00Z.json",
        "2026-12-22T00:30:00+01:00, taskflow-backup-2026-12-21T23-30-00Z.json",
        "2026-12-31T23:59:59Z,      taskflow-backup-2026-12-31T23-59-59Z.json",
    })
    void backupFileName_containsUtcTimestamp(String createdAt, String expected) {
        Instant instant = OffsetDateTime.parse(createdAt).toInstant();

        assertThat(BackupService.fileName(instant)).isEqualTo(expected);
    }
}
