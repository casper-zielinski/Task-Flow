// Entry point: the app logic is added here step by step.
import { API_BASE_URL, ApiError } from "./api/client.js";
import { createTask, deleteTask, getTask, getTasks, getTaskStats, updateTask } from "./api/tasks.js";
import type { Priority, Status, Task, TaskFilters } from "./types/task.js";

const STATUS_LABELS: Record<Status, string> = {
  OFFEN: "Offen",
  IN_BEARBEITUNG: "In Bearbeitung",
  ABGESCHLOSSEN: "Abgeschlossen",
};

const PRIORITY_LABELS: Record<Priority, string> = {
  HOCH: "Hoch",
  MITTEL: "Mittel",
  NIEDRIG: "Niedrig",
};

const PRIORITY_CLASSES: Record<Priority, string> = {
  HOCH: "badge--high",
  MITTEL: "badge--medium",
  NIEDRIG: "badge--low",
};

// small helpers

function byId<T extends HTMLElement>(id: string): T {
  return document.getElementById(id) as T;
}

function setText(id: string, text: string): void {
  byId(id).textContent = text;
}

/** Creates an element; text is set with textContent, so user input is never parsed as HTML. */
function el(tag: string, className = "", text = ""): HTMLElement {
  const element = document.createElement(tag);
  element.className = className;
  element.textContent = text;
  return element;
}

function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : "Unexpected error. Please reload the page.";
}

/** "1 Aufgabe ist" or "2 Aufgaben sind" */
function countText(count: number): string {
  return count === 1 ? "1 Aufgabe ist" : `${count} Aufgaben sind`;
}

/** Today as YYYY-MM-DD in local time, comparable with dueDate. */
function todayIso(): string {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

/** "2026-12-20" -> "20.12.2026" */
function formatDate(date: string): string {
  const [year, month, day] = date.split("-");
  return `${day}.${month}.${year}`;
}

/** ISO timestamp -> "28.10.2026, 09:30" */
function formatTimestamp(timestamp: string): string {
  return new Date(timestamp).toLocaleString("de-DE", {
    day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit",
  });
}

function isOverdue(task: Task): boolean {
  return !!task.dueDate && task.dueDate < todayIso() && task.status !== "ABGESCHLOSSEN";
}

function priorityBadge(priority: Priority): HTMLElement {
  return el("span", `badge ${PRIORITY_CLASSES[priority]}`, PRIORITY_LABELS[priority]);
}

function statusBadge(status: Status): HTMLElement {
  return el("span", "badge badge--status", STATUS_LABELS[status]);
}

//  stats and notification banner

async function loadOverview(): Promise<void> {
  const stats = await getTaskStats();
  setText("stat-open", String(stats.byStatus.OFFEN));
  setText("stat-in-progress", String(stats.byStatus.IN_BEARBEITUNG));
  setText("stat-done", String(stats.byStatus.ABGESCHLOSSEN));
  setText("stat-overdue", String(stats.overdue));

  // Notification: overdue tasks and tasks due today. Completed tasks need no attention.
  const dueToday = (await getTasks({ due: "today" }))
    .filter((task) => task.status !== "ABGESCHLOSSEN").length;
  const banner = byId("banner");
  if (stats.overdue > 0 || dueToday > 0) {
    setText("banner-text", `${countText(stats.overdue)} überfällig, ${countText(dueToday)} heute fällig.`);
    banner.hidden = false;
  } else {
    banner.hidden = true;
  }
}

// task list and filters 

function currentFilters(): TaskFilters {
  const value = (id: string) => byId<HTMLInputElement | HTMLSelectElement>(id).value.trim();
  return {
    search: value("filter-search"),
    status: value("filter-status") as Status,
    priority: value("filter-priority") as Priority,
    due: value("filter-due") as TaskFilters["due"],
  };
}

function renderCard(task: Task): HTMLElement {
  const card = el("article", isOverdue(task) ? "card card--overdue" : "card");

  const header = el("div", "card__header");
  header.append(el("h2", "card__title", task.title), priorityBadge(task.priority));
  card.append(header);

  if (task.description) {
    card.append(el("p", "card__description", task.description));
  }

  const meta = el("div", "card__meta");
  meta.append(statusBadge(task.status));
  if (task.dueDate) {
    meta.append(el("span", "", `Fällig: ${formatDate(task.dueDate)}${isOverdue(task) ? " (überfällig)" : ""}`));
  }
  card.append(meta);

  const actions = el("div", "card__actions");
  const detailsButton = el("button", "button button--small", "Details");
  detailsButton.addEventListener("click", () => void showDetails(task.id));
  const editButton = el("button", "button button--small", "Bearbeiten");
  editButton.addEventListener("click", () => openForm(task));
  const deleteButton = el("button", "button button--small button--danger", "Löschen");
  deleteButton.addEventListener("click", () => confirmDelete(task));
  actions.append(detailsButton, editButton, deleteButton);
  card.append(actions);

  return card;
}

function showListMessage(text: string): void {
  const message = byId("task-list-message");
  message.textContent = text;
  message.hidden = text === "";
}

async function loadTasks(): Promise<void> {
  const list = byId("task-list");
  try {
    const tasks = await getTasks(currentFilters());
    list.replaceChildren(...tasks.map(renderCard));
    showListMessage(tasks.length === 0 ? "Keine Aufgaben gefunden." : "");
  } catch (error) {
    list.replaceChildren();
    showListMessage(errorMessage(error));
  }
}

//  detail dialog 

async function showDetails(id: number): Promise<void> {
  try {
    const task = await getTask(id);
    setText("task-detail-title", task.title);
    setText("detail-description", task.description || "–");
    byId("detail-priority").replaceChildren(priorityBadge(task.priority));
    byId("detail-status").replaceChildren(statusBadge(task.status));
    setText("detail-due", task.dueDate ? formatDate(task.dueDate) : "–");
    setText("detail-created", formatTimestamp(task.createdAt));
    setText("detail-changed", task.changedAt ? formatTimestamp(task.changedAt) : "–");

    byId("detail-history").replaceChildren(...task.statusHistory.map((change) => {
      const item = el("li", "history__item");
      item.append(statusBadge(change.status), el("span", "", formatTimestamp(change.changedAt)));
      return item;
    }));

    byId<HTMLDialogElement>("task-detail-dialog").showModal();
  } catch (error) {
    alert(errorMessage(error));
  }
}

//  delete with confirmation 

let taskToDelete: Task | null = null;

function confirmDelete(task: Task): void {
  taskToDelete = task;
  setText("confirm-delete-text",
    `Die Aufgabe „${task.title}“ wird endgültig gelöscht. Das kann nicht rückgängig gemacht werden.`);
  const dialog = byId<HTMLDialogElement>("confirm-delete-dialog");
  dialog.returnValue = "";
  dialog.showModal();
}

// returnValue is the value of the button that closed the dialog: "delete" or "cancel"
byId<HTMLDialogElement>("confirm-delete-dialog").addEventListener("close", async (event) => {
  const dialog = event.target as HTMLDialogElement;
  if (dialog.returnValue !== "delete" || !taskToDelete) {
    return;
  }
  try {
    await deleteTask(taskToDelete.id);
  } catch (error) {
    alert(errorMessage(error));
  }
  taskToDelete = null;
  await Promise.all([loadTasks(), loadOverview().catch(() => undefined)]);
});

// form: new task and edit 

const FORM_FIELDS = ["title", "description", "priority", "status", "dueDate"];

/** ID of the task being edited, null for a new task. */
let editedTaskId: number | null = null;

function formValue(id: string): string {
  return byId<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>(id).value;
}

function setFormValue(id: string, value: string): void {
  byId<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>(id).value = value;
}

function clearFormErrors(): void {
  for (const field of FORM_FIELDS) {
    setText(`error-${field}`, "");
  }
  setText("task-form-error", "");
}

/** Opens the form empty for a new task, or filled with the values of an existing task. */
function openForm(task: Task | null): void {
  editedTaskId = task ? task.id : null;
  setText("task-form-title", task ? "Aufgabe bearbeiten" : "Neue Aufgabe");
  setFormValue("task-title", task?.title ?? "");
  setFormValue("task-description", task?.description ?? "");
  setFormValue("task-priority", task?.priority ?? "MITTEL");
  setFormValue("task-status", task?.status ?? "OFFEN");
  setFormValue("task-due-date", task?.dueDate ?? "");
  clearFormErrors();
  byId<HTMLDialogElement>("task-form-dialog").showModal();
}

/** Shows the errors of the backend under the matching fields. */
function showFormErrors(error: unknown): void {
  if (error instanceof ApiError && error.fieldErrors.length > 0) {
    for (const fieldError of error.fieldErrors) {
      setText(`error-${fieldError.field}`, `${fieldError.field} ${fieldError.message}`);
    }
  } else {
    setText("task-form-error", errorMessage(error));
  }
}

async function saveForm(): Promise<void> {
  // empty optional fields are left out: for PUT this clears them
  const task = {
    title: formValue("task-title"),
    description: formValue("task-description") || undefined,
    priority: formValue("task-priority") as Priority,
    status: formValue("task-status") as Status,
    dueDate: formValue("task-due-date") || undefined,
  };
  clearFormErrors();
  try {
    if (editedTaskId === null) {
      await createTask(task);
    } else {
      await updateTask(editedTaskId, task);
    }
  } catch (error) {
    showFormErrors(error);
    return; // keep the dialog open so the input can be corrected
  }
  byId<HTMLDialogElement>("task-form-dialog").close();
  await Promise.all([loadTasks(), loadOverview().catch(() => undefined)]);
}

byId("new-task-button").addEventListener("click", () => openForm(null));

byId<HTMLFormElement>("task-form").addEventListener("submit", (event) => {
  // "Abbrechen" closes the dialog as usual, "Speichern" first sends the task to the backend
  if (event.submitter?.getAttribute("value") === "save") {
    event.preventDefault();
    void saveForm();
  }
});

// start 

// Backup download: GET /backup returns the file with a timestamp in its name.
byId("backup-link").setAttribute("href", `${API_BASE_URL}/backup`);

const filterForm = byId<HTMLFormElement>("filters");
filterForm.addEventListener("input", () => void loadTasks());
filterForm.addEventListener("submit", (event) => event.preventDefault());
// the reset event fires before the fields are cleared, so load afterwards
filterForm.addEventListener("reset", () => setTimeout(() => void loadTasks()));

void loadTasks();
loadOverview().catch((error) => console.error(errorMessage(error)));
