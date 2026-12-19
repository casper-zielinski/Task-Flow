package com.taskflow.taskflow.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import com.taskflow.taskflow.dto.FieldErrorResponse;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.dto.TaskInput;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskUpdate;
import com.taskflow.taskflow.entity.StatusChangeEntity;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.exception.InvalidTaskException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import com.taskflow.taskflow.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskMutationService {

    static final int TITLE_MAX_LENGTH = 100;

    private final TaskRepository taskRepository;

    public TaskMutationService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public TaskResponse createTask(TaskInput taskInput) {
        if (taskInput == null) {
            throw new InvalidTaskException("Request body is missing. Send the task as JSON.");
        }
        List<FieldErrorResponse> errors =
                validate(taskInput.getTitle(), taskInput.getPriority(), taskInput.getDueDate());
        throwIfInvalid(errors);

        Status status = taskInput.getStatus() != null ? taskInput.getStatus() : Status.OFFEN;
        Instant now = Instant.now();

        TaskEntity newTask = TaskEntity.builder()
                .title(taskInput.getTitle())
                .description(taskInput.getDescription())
                .priority(taskInput.getPriority())
                .dueDate(parseDueDate(taskInput.getDueDate()))
                .createdAt(now)
                .build();

        recordStatus(newTask, status, now);

        return TaskResponse.from(taskRepository.save(newTask));
    }

    @Transactional
    public TaskResponse updateTask(int id, TaskUpdate taskUpdate) {
        // Validate the whole body first, so an invalid body is always 400 (even for an unknown ID).
        if (taskUpdate == null) {
            throw new InvalidTaskException("Request body is missing. Send the task as JSON.");
        }
        List<FieldErrorResponse> errors =
                validate(taskUpdate.getTitle(), taskUpdate.getPriority(), taskUpdate.getDueDate());
        if (taskUpdate.getStatus() == null) {
            errors.add(new FieldErrorResponse("status", "is required. Allowed values: " + allowed(Status.values())
                    + ". Send the current status to keep it."));
        }
        throwIfInvalid(errors);

        TaskEntity task = taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));

        task.setTitle(taskUpdate.getTitle());
        task.setDescription(taskUpdate.getDescription());
        task.setPriority(taskUpdate.getPriority());
        task.setDueDate(parseDueDate(taskUpdate.getDueDate()));

        if (task.getStatus() != taskUpdate.getStatus()) {
            recordStatus(task, taskUpdate.getStatus(), Instant.now());
        }

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public void deleteTask(int id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }

    private static List<FieldErrorResponse> validate(String title, Priority priority, String dueDate) {
        List<FieldErrorResponse> errors = new ArrayList<>();
        if (title == null || title.isBlank()) {
            errors.add(new FieldErrorResponse("title", "must not be empty. Enter a short title for the task."));
        } else if (title.length() > TITLE_MAX_LENGTH) {
            errors.add(new FieldErrorResponse("title", "must be at most " + TITLE_MAX_LENGTH
                    + " characters long (currently " + title.length() + "). Move details to the description."));
        }
        if (priority == null) {
            errors.add(new FieldErrorResponse("priority", "is required. Allowed values: "
                    + allowed(Priority.values()) + "."));
        }
        if (dueDate != null && !isIsoDate(dueDate)) {
            errors.add(new FieldErrorResponse("dueDate",
                    "must be a valid date in the format yyyy-MM-dd, e.g. 2026-11-15. Leave it out for no due date."));
        }
        return errors;
    }

    private static void throwIfInvalid(List<FieldErrorResponse> errors) {
        if (!errors.isEmpty()) {
            throw new InvalidTaskException(errors);
        }
    }

    private static boolean isIsoDate(String date) {
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static LocalDate parseDueDate(String dueDate) {
        return dueDate != null ? LocalDate.parse(dueDate) : null;
    }

    private static String allowed(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).collect(Collectors.joining(", "));
    }

    private void recordStatus(TaskEntity task, Status status, Instant changedAt) {
        task.setStatus(status);
        task.setChangedAt(changedAt);
        task.getStatusHistory().add(StatusChangeEntity.builder()
                .task(task)
                .status(status)
                .changedAt(changedAt)
                .build());
    }
}
