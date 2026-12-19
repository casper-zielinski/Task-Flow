// One function per endpoint of the tasks API.
import type {
  Task,
  TaskDetail,
  TaskFilters,
  TaskInput,
  TaskStats,
  TaskUpdate,
} from "../types/task.js";
import { request } from "./client.js";

/** GET /tasks: sorted by priority and due date by the server. Empty filters are not sent. */
export function getTasks(filters: TaskFilters = {}): Promise<Task[]> {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(filters)) {
    if (value) {
      params.set(key, value);
    }
  }
  const query = params.toString();
  return request<Task[]>(query ? `/tasks?${query}` : "/tasks");
}

/** GET /tasks/{id}: including the status history. */
export function getTask(id: number): Promise<TaskDetail> {
  return request<TaskDetail>(`/tasks/${id}`);
}

/** POST /tasks */
export function createTask(input: TaskInput): Promise<Task> {
  return request<Task>("/tasks", { method: "POST", body: JSON.stringify(input) });
}

/** PUT /tasks/{id}: full replacement. */
export function updateTask(id: number, update: TaskUpdate): Promise<Task> {
  return request<Task>(`/tasks/${id}`, { method: "PUT", body: JSON.stringify(update) });
}

/** DELETE /tasks/{id} */
export function deleteTask(id: number): Promise<void> {
  return request<void>(`/tasks/${id}`, { method: "DELETE" });
}

/** GET /tasks/stats */
export function getTaskStats(): Promise<TaskStats> {
  return request<TaskStats>("/tasks/stats");
}
