import { afterEach, describe, expect, it, vi } from "vitest";
import { downloadCsv, reportQuery, request, mutate } from "./api";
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

describe("Session writes", () => {
  it("fetches a fresh CSRF token for each write and accepts no-content login/logout", async () => {
    const fetch = vi.fn()
      .mockResolvedValueOnce(new Response(JSON.stringify({token:"first",headerName:"X-CSRF-TOKEN"})))
      .mockResolvedValueOnce(new Response(null,{status:204}))
      .mockResolvedValueOnce(new Response(JSON.stringify({token:"rotated",headerName:"X-CSRF-TOKEN"})))
      .mockResolvedValueOnce(new Response(null,{status:204}));
    vi.stubGlobal("fetch",fetch);
    await mutate("auth/login","POST",new URLSearchParams({username:"admin",password:"synthetic-test-only"}));
    await mutate("auth/logout","POST");
    expect(fetch.mock.calls[1][1].headers["X-CSRF-TOKEN"]).toBe("first");
    expect(fetch.mock.calls[3][1].headers["X-CSRF-TOKEN"]).toBe("rotated");
    expect(fetch.mock.calls[1][1].headers["Content-Type"]).toBe("application/x-www-form-urlencoded");
    expect(fetch).toHaveBeenCalledTimes(4);
  });
  it("does not retry a rejected write",async()=>{
    const fetch=vi.fn().mockResolvedValueOnce(new Response(JSON.stringify({token:"token",headerName:"X-CSRF-TOKEN"})))
      .mockResolvedValueOnce(new Response(JSON.stringify({detail:"Campaign changed. Reload."}),{status:409}));
    vi.stubGlobal("fetch",fetch);
    await expect(mutate("campaigns/id/status","PUT",{status:"ACTIVE",version:0})).rejects.toThrow("Campaign changed. Reload.");
    expect(fetch).toHaveBeenCalledTimes(2);
  });
  it("signals session expiry for reads and exports",async()=>{
    const dispatchEvent=vi.fn();vi.stubGlobal("window",{dispatchEvent});
    vi.stubGlobal("fetch",vi.fn().mockImplementation(()=>Promise.resolve(new Response(JSON.stringify({detail:"Sign in."}),{status:401}))));
    await expect(request("campaigns")).rejects.toThrow("Sign in.");
    await expect(downloadCsv(filters)).rejects.toThrow("Sign in.");
    expect(dispatchEvent).toHaveBeenCalledTimes(2);
    expect(dispatchEvent.mock.calls[0][0].type).toBe("session-expired");
  });
});
