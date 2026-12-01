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
): Promise<T> {
  let response: Response;
  try {
    response = await fetch("/api/v1/" + path, {
      signal,
      cache: "no-store",
      headers: { Accept: "application/json" },
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError")
      throw error;
    throw new Error(
      "The local Java API is unavailable. Start the backend, then try again.",
    );
  }
  if (!response.ok) {
    const problem = (await response.json().catch(() => ({}))) as ApiProblem;
    throw new Error(
      problem.detail ||
        (response.status >= 500
          ? "The local Java API could not complete this request."
          : "The request could not be processed."),
    );
  }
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
