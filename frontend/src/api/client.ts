// Thin fetch wrapper: one place for the base URL, JSON handling and errors.
import type { ErrorBody, FieldError } from "../types/task.js";

export const API_BASE_URL = "http://localhost:8080/api/v1";

/** Error of an API call. Status 0 means the server could not be reached. */
export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: FieldError[];

  constructor(status: number, message: string, fieldErrors: FieldError[] = []) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as ErrorBody;
    return new ApiError(response.status, body.message, body.errors ?? []);
  } catch {
    return new ApiError(response.status, `Request failed with status ${response.status}.`);
  }
}

/**
 * Sends a request to the API and returns the parsed JSON body.
 * Returns undefined for responses without content (204).
 */
export async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers: {
        Accept: "application/json",
        ...(options.body ? { "Content-Type": "application/json" } : {}),
        ...options.headers,
      },
    });
  } catch {
    throw new ApiError(
      0,
      "The server could not be reached. Check that the backend is running and try again.",
    );
  }

  if (!response.ok) {
    throw await toApiError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}
