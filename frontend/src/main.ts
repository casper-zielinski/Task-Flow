// Entry point: the app logic is added here step by step.
import { ApiError } from "./api/client.js";
import { getTasks, getTaskStats } from "./api/tasks.js";

// Temporary connection check, removed when the list uses real data.
try {
  console.log("tasks", await getTasks());
  console.log("stats", await getTaskStats());
} catch (error) {
  console.error(error instanceof ApiError ? error.message : error);
}
