package com.taskflow.taskflow.service;

import com.taskflow.taskflow.dto.TaskDetailResponse;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskStatsResponse;
import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.TaskEntity;
import com.taskflow.taskflow.exception.InvalidParameterException;
import com.taskflow.taskflow.exception.TaskNotFoundException;
import com.taskflow.taskflow.repository.TaskRepository;
import com.taskflow.taskflow.repository.TaskSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class TaskQueryService {

    static final int MAX_PAGE_SIZE = 500;

    // priority is stored as text: alphabetically HOCH < MITTEL < NIEDRIG, so ascending = HOCH first
    private static final Sort DEFAULT_ORDER = Sort.by(
            Sort.Order.asc("priority"),
            Sort.Order.asc("dueDate").nullsLast(),
            Sort.Order.asc("id"));

    private final TaskRepository taskRepository;

    public TaskQueryService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Page<TaskResponse> getTasks(Status status, Priority priority, String due, String search,
            int page, int size) {
        if (page < 0) {
            throw new InvalidParameterException("Parameter 'page' must be 0 or greater. The first page is 0.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidParameterException("Parameter 'size' must be between 1 and " + MAX_PAGE_SIZE + ".");
        }

        Specification<TaskEntity> filter = Specification.unrestricted();
        if (due != null) {
            filter = filter.and(dueFilter(due, LocalDate.now()));
        }
        if (status != null) {
            filter = filter.and(TaskSpecifications.hasStatus(status));
        }
        if (priority != null) {
            filter = filter.and(TaskSpecifications.hasPriority(priority));
        }
        if (search != null && !search.isBlank()) {
            filter = filter.and(TaskSpecifications.textContains(search));
        }

        return taskRepository.findAll(filter, PageRequest.of(page, size, DEFAULT_ORDER))
                .map(TaskResponse::from);
    }

    public TaskDetailResponse getTaskById(Integer id) {
        TaskEntity task = taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
        return TaskDetailResponse.from(task);
    }

    public TaskStatsResponse getTaskStats() {
        Map<Status, Long> byStatus = new LinkedHashMap<>();
        for (Status status : Status.values()) {
            byStatus.put(status, taskRepository.countByStatus(status));
        }
        long overdue = taskRepository.countByDueDateBeforeAndStatusNot(LocalDate.now(), Status.ABGESCHLOSSEN);
        return new TaskStatsResponse(byStatus, overdue);
    }

    private static Specification<TaskEntity> dueFilter(String due, LocalDate today) {
        return switch (due) {
            case "overdue" -> TaskSpecifications.overdue(today);
            case "today" -> TaskSpecifications.dueOn(today);
            case "thisWeek" -> TaskSpecifications.dueThisWeek(today);
            default -> throw new InvalidParameterException("Invalid value '" + due
                    + "' for parameter 'due'. Allowed values: overdue, today, thisWeek.");
        };
    }
}
