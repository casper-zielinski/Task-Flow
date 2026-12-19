package com.taskflow.taskflow.repository;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.taskflow.taskflow.dto.Status;
import com.taskflow.taskflow.entity.TaskEntity;

public interface TaskRepository extends JpaRepository<TaskEntity, Integer>, JpaSpecificationExecutor<TaskEntity> {

    long countByStatus(Status status);

    long countByDueDateBeforeAndStatusNot(LocalDate date, Status status);
}
