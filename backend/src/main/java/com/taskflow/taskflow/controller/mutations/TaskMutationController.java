package com.taskflow.taskflow.controller.mutations;

import com.taskflow.taskflow.dto.TaskInput;
import com.taskflow.taskflow.dto.TaskResponse;
import com.taskflow.taskflow.dto.TaskUpdate;
import com.taskflow.taskflow.service.TaskMutationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tasks")
public class TaskMutationController {

    private final TaskMutationService taskMutationService;

    public TaskMutationController(TaskMutationService taskMutationService) {
        this.taskMutationService = taskMutationService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> newTask(@RequestBody TaskInput taskInput) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskMutationService.createTask(taskInput));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(@PathVariable int id, @RequestBody TaskUpdate taskUpdate) {
        return ResponseEntity.ok(taskMutationService.updateTask(id, taskUpdate));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable int id) {
        taskMutationService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
