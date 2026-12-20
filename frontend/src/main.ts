// Entry point: the app logic is added here step by step.
import { API_BASE_URL, ApiError } from "./api/client.js";
import { getTasks, getTaskStats } from "./api/tasks.js";

function setText(id: string, text: string): void {
  const element = document.getElementById(id);
  if (element) {
    element.textContent = text;
  }
}

/** "1 Aufgabe ist" or "2 Aufgaben sind" */
function countText(count: number): string {
  return count === 1 ? "1 Aufgabe ist" : `${count} Aufgaben sind`;
}

// Backup download: GET /backup returns the file with a timestamp in its name.
document.getElementById("backup-link")?.setAttribute("href", `${API_BASE_URL}/backup`);

try {
  const stats = await getTaskStats();
  setText("stat-open", String(stats.byStatus.OFFEN));
  setText("stat-in-progress", String(stats.byStatus.IN_BEARBEITUNG));
  setText("stat-done", String(stats.byStatus.ABGESCHLOSSEN));
  setText("stat-overdue", String(stats.overdue));

  // Notification on start: overdue tasks and tasks due today.
  // completed tasks need no attention, so they are not counted
  const dueToday = (await getTasks({ due: "today" }))
    .filter((task) => task.status !== "ABGESCHLOSSEN").length;
  if (stats.overdue > 0 || dueToday > 0) {
    setText("banner-text", `${countText(stats.overdue)} überfällig, ${countText(dueToday)} heute fällig.`);
    document.getElementById("banner")?.removeAttribute("hidden");
  }
} catch (error) {
  console.error(error instanceof ApiError ? error.message : error);
}
