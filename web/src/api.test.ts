import { afterEach, describe, expect, it, vi } from "vitest";
import { downloadCsv, reportQuery, request } from "./api";
const filters = {
  referenceDate: "2026-06-30",
  currency: "PLN" as const,
  lookbackDays: 365,
};
afterEach(() => vi.unstubAllGlobals());
describe("API boundary", () => {
  it("keeps currency, date, window and server-side segment filtering in the query", () => {
    expect(Object.fromEntries(reportQuery(filters, "AT_RISK"))).toEqual({
      referenceDate: "2026-06-30",
      currency: "PLN",
      lookbackDays: "365",
      segment: "AT_RISK",
    });
    expect(reportQuery(filters).has("segment")).toBe(false);
  });
  it("propagates backend validation errors without inventing data", async () => {
    vi.stubGlobal(
      "fetch",
      vi
        .fn()
        .mockResolvedValue(
          new Response(
            JSON.stringify({
              detail: "referenceDate must not be in the future.",
            }),
            { status: 400 },
          ),
        ),
    );
    await expect(request("segments")).rejects.toThrow(
      "referenceDate must not be in the future.",
    );
  });
  it("explains an offline API and preserves aborts", async () => {
    const fetch = vi.fn().mockRejectedValue(new TypeError("fetch failed"));
    vi.stubGlobal("fetch", fetch);
    await expect(request("customers")).rejects.toThrow(
      "local Java API is unavailable",
    );
    fetch.mockRejectedValueOnce(new DOMException("Aborted", "AbortError"));
    await expect(request("customers")).rejects.toMatchObject({
      name: "AbortError",
    });
  });
  it("does not turn an unsuccessful export into a CSV download", async () => {
    vi.stubGlobal(
      "fetch",
      vi
        .fn()
        .mockResolvedValue(
          new Response(
            JSON.stringify({ detail: "Export exceeds 10000 rows." }),
            { status: 400 },
          ),
        ),
    );
    await expect(downloadCsv(filters)).rejects.toThrow(
      "Export exceeds 10000 rows.",
    );
  });
});
