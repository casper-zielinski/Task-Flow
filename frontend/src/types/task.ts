// Types of the TaskFlow API, see openapi.yaml in the project root.

export type Status = "OFFEN" | "IN_BEARBEITUNG" | "ABGESCHLOSSEN";
export type Priority = "NIEDRIG" | "MITTEL" | "HOCH";
export type DueFilter = "overdue" | "today" | "thisWeek";

export interface Task {
  id: number;
  title: string;
  description?: string | null;
  priority: Priority;
  status: Status;
  /** Date without time, format YYYY-MM-DD */
  dueDate?: string | null;
  /** ISO timestamp, set by the server */
  createdAt: string;
  /** ISO timestamp of the last status change */
  changedAt?: string | null;
}

export interface StatusChange {
  status: Status;
  changedAt: string;
}

export interface TaskDetail extends Task {
  /** Status changes, oldest first */
  statusHistory: StatusChange[];
}

/** Body of POST /tasks. The status defaults to OFFEN if omitted. */
export interface TaskInput {
  title: string;
  description?: string;
  priority: Priority;
  status?: Status;
  dueDate?: string;
}

/** Body of PUT /tasks/{id}, a full replacement. Omitted optional fields are cleared. */
export interface TaskUpdate {
  title: string;
  description?: string;
  priority: Priority;
  status: Status;
  dueDate?: string;
}

export interface TaskStats {
  byStatus: Record<Status, number>;
  overdue: number;
}

/** Optional filters of GET /tasks, all can be combined. */
export interface TaskFilters {
  status?: Status;
  priority?: Priority;
  due?: DueFilter;
  search?: string;
}

export interface FieldError {
  field: string;
  message: string;
}

/** Error body of the API (400, 404). */
export interface ErrorBody {
  status: number;
  message: string;
  errors?: FieldError[];
}
