import type { ApiProblem, Filters, Segment } from "./types";

export function reportQuery(filters: Filters, segment: Segment | "" = "") {
  const query = new URLSearchParams({
    referenceDate: filters.referenceDate,
    currency: filters.currency,
    lookbackDays: String(filters.lookbackDays),
  });
  if (segment) query.set("segment", segment);
  return query;
}

export async function request<T>(
  path: string,
  signal?: AbortSignal,
  init: RequestInit = {},
): Promise<T> {
  let response: Response;
  try {
    response = await fetch("/api/v1/" + path, {
      ...init,
      signal,
      cache: "no-store",
      headers: { Accept: "application/json", ...init.headers },
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError")
      throw error;
    throw new Error(
      "The local Java API is unavailable. Start the backend, then try again.",
    );
  }
  if (!response.ok) {
    if (response.status === 401) window.dispatchEvent(new Event("session-expired"));
    const problem = (await response.json().catch(() => ({}))) as ApiProblem;
    throw new Error(
      problem.detail ||
        (response.status >= 500
          ? "The local Java API could not complete this request."
          : "The request could not be processed."),
    );
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export async function downloadCsv(
  filters: Filters,
  segment: Segment | "" = "",
) {
  const response = await fetch(
    "/api/v1/reports/segments.csv?" + reportQuery(filters, segment),
    { cache: "no-store" },
  );
  if (!response.ok) {
    if (response.status === 401) window.dispatchEvent(new Event("session-expired"));
    const problem = (await response.json().catch(() => ({}))) as ApiProblem;
    throw new Error(
      problem.detail ||
        "Export failed. Check the API connection and try again.",
    );
  }
  const url = URL.createObjectURL(await response.blob());
  const link = document.createElement("a");
  link.href = url;
  link.download =
    "segments-" + filters.referenceDate + "-" + filters.currency + ".csv";
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export async function mutate<T>(path: string, method: "POST" | "PUT", body?: unknown): Promise<T> {
  // Fetch after each login/logout as Spring rotates CSRF tokens. Do not retry writes automatically.
  const csrf = await request<{ token: string; headerName: string }>("auth/csrf");
  const form = body instanceof URLSearchParams;
  return request<T>(path, undefined, {
    method,
    headers: { [csrf.headerName]: csrf.token,
      "Content-Type": form ? "application/x-www-form-urlencoded" : "application/json" },
    body: form ? body.toString() : body === undefined ? undefined : JSON.stringify(body),
  });
}
