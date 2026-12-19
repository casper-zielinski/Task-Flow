package com.taskflow.taskflow.repository;

import java.time.DayOfWeek;
import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.taskflow.taskflow.dto.Priority;
import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.TaskEntity;

/**
 * Filters for GET /tasks. Each one becomes a WHERE condition; combine them with {@code and(...)}.
 */
public final class TaskSpecifications {

    private TaskSpecifications() {
    }

    public static Specification<TaskEntity> hasStatus(Status status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<TaskEntity> hasPriority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    /** Due date before today; completed tasks are never overdue. */
    public static Specification<TaskEntity> overdue(LocalDate today) {
        return (root, query, cb) -> cb.and(
                cb.lessThan(root.get("dueDate"), today),
                cb.notEqual(root.get("status"), Status.ABGESCHLOSSEN));
    }

    public static Specification<TaskEntity> dueOn(LocalDate date) {
        return (root, query, cb) -> cb.equal(root.get("dueDate"), date);
    }

    /** Due date from Monday to Sunday of the week of {@code today}. */
    public static Specification<TaskEntity> dueThisWeek(LocalDate today) {
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        LocalDate sunday = today.with(DayOfWeek.SUNDAY);
        return (root, query, cb) -> cb.between(root.get("dueDate"), monday, sunday);
    }

    /** Case-insensitive search in title or description. */
    public static Specification<TaskEntity> textContains(String search) {
        String pattern = "%" + search.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(root.get("description")), pattern));
    }
}
