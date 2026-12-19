package com.taskflow.taskflow.exception;

public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(int id) {
        super("Task with ID " + id + " was not found. Check the ID or load all tasks with GET /tasks.");
    }
}
