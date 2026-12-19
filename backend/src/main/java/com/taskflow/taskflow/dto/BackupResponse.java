package com.taskflow.taskflow.dto;

import java.time.Instant;
import java.util.List;

public record BackupResponse(Instant createdAt, int taskCount, List<TaskDetailResponse> tasks) {
}
