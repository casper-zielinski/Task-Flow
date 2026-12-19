package com.taskflow.taskflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.exception.InvalidParameterException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import com.taskflow.taskflow.repository.TaskRepository;

/**
 * Parameter checks of TaskQueryService without a database. Filtering, sorting and paging
 * against the database are covered by TaskQueryServiceDatabaseTest.
 */
@ExtendWith(MockitoExtension.class)
class TaskQueryServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskQueryService taskQueryService;

    @Test
    void getTaskById_returnsTask() {
        TaskEntity task = TaskEntity.builder().id(1).title("Write test cases").priority(Priority.MITTEL)
                .status(Status.OFFEN).dueDate(LocalDate.now()).createdAt(Instant.now()).build();
        when(taskRepository.findById(1)).thenReturn(Optional.of(task));

        TaskDetailResponse result = taskQueryService.getTaskById(1);

        assertThat(result.id()).isEqualTo(1);
        assertThat(result.title()).isEqualTo("Write test cases");
        assertThat(result.statusHistory()).isEmpty();
    }

    @Test
    void getTaskById_unknownId_throwsNotFound() {
        when(taskRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskQueryService.getTaskById(999));
    }

    @Test
    void getTasks_unknownDueFilter_throwsBeforeQueryingTheDatabase() {
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> taskQueryService.getTasks(null, null, "yesterday", null, 0, 50));

        assertThat(e.getMessage()).contains("'due'", "overdue, today, thisWeek");
        verifyNoInteractions(taskRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = { -1, -100 })
    void getTasks_negativePage_throwsWithHint(int page) {
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> taskQueryService.getTasks(null, null, null, null, page, 50));

        assertThat(e.getMessage()).contains("'page'", "0 or greater");
        verifyNoInteractions(taskRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -5, 501, 10_000 })
    void getTasks_sizeOutOfRange_throwsWithHint(int size) {
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> taskQueryService.getTasks(null, null, null, null, 0, size));

        assertThat(e.getMessage()).contains("'size'", "between 1 and 500");
        verifyNoInteractions(taskRepository);
    }
}
