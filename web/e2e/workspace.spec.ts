import { expect, test } from "@playwright/test";
import type { Page } from "@playwright/test";
import summary from "../../demo/sample-summary.json" with { type: "json" };
import recommendations from "../../demo/sample-recommendations.json" with { type: "json" };
import { demoSegments } from "../src/demo";

test.beforeEach(async ({page},info)=>{
  if(!info.title.includes("real Java API")) await page.route("**/api/v1/auth/me",route=>route.fulfill({json:{username:"admin",roles:["ADMIN"]}}));
});
async function reports(page: Page) {
  await page.route("**/api/v1/**", async (route) => {
    const url = new URL(route.request().url());
    if (url.pathname.endsWith("/reports/segments"))
      return route.fulfill({ json: summary });
    if (url.pathname.endsWith("/recommendations"))
      return route.fulfill({ json: recommendations });
    if (url.pathname.endsWith("/segments")) {
      const segment = url.searchParams.get("segment");
      const content = segment
        ? demoSegments.filter((s) => s.segment === segment)
        : demoSegments;
      return route.fulfill({
        json: {
          content,
          page: 0,
          size: 10,
          totalElements: content.length,
          totalPages: content.length ? 1 : 0,
        },
      });
    }
    return route.fallback();
  });
}
test("renders the report and captures the desktop design", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await reports(page);
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "Your audience, at a glance" }),
  ).toBeVisible();
  await expect(page.locator(".metric").nth(0).locator("strong")).toHaveText(
    "6",
  );
  await expect(page.locator(".metric").nth(2).locator("strong")).toContainText(
    "1,435.00",
  );
  await expect(page.locator("tbody tr")).toHaveCount(6);
  await expect(
    page.getByRole("img", { name: /Audience breakdown/ }),
  ).toBeVisible();
  await page.screenshot({
    path: "test-results/marketflow-desktop.png",
    fullPage: true,
  });
  expect(errors).toEqual([]);
});
test("filters segments through the server query and renders one matching row", async ({
  page,
}) => {
  await reports(page);
  await page.goto("/#segments");
  await page
    .getByRole("combobox", { name: "Filter by segment" })
    .selectOption("AT_RISK");
  await expect(page.locator("tbody tr")).toHaveCount(1);
  await expect(page.locator("tbody")).toContainText("At risk");
  await expect(page.locator("tbody")).toContainText("45");
});
test("applies date, currency and window as one submitted report query", async ({
  page,
}) => {
  await reports(page);
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "Your audience, at a glance" }),
  ).toBeVisible();
  await page
    .getByRole("combobox", { name: "Currency", exact: true })
    .selectOption("EUR");
  await page
    .getByRole("combobox", { name: "Lookback window" })
    .selectOption("90");
  await page.getByLabel("Reference date", { exact: true }).fill("2026-05-31");
  const sent = page.waitForRequest(
    (req) =>
      req.url().includes("/reports/segments?") &&
      req.url().includes("currency=EUR"),
  );
  await page.getByRole("button", { name: "Apply", exact: true }).click();
  const url = new URL((await sent).url());
  expect(Object.fromEntries(url.searchParams)).toEqual({
    referenceDate: "2026-05-31",
    currency: "EUR",
    lookbackDays: "90",
  });
});
test("opens a recommendation with human review, then restores focus on Escape", async ({
  page,
}) => {
  await reports(page);
  await page.goto("/#recommendations");
  const opener = page.getByRole("button", { name: "Review idea" }).first();
  await opener.click();
  await expect(page.getByRole("dialog")).toBeVisible();
  await expect(page.getByRole("dialog")).toContainText("No result is claimed.");
  await expect(page.getByRole("dialog")).toContainText("Nothing will be sent.");
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).not.toBeVisible();
  await expect(opener).toBeFocused();
});
test("keeps an offline API explicit and allows opt-in to the fixed snapshot", async ({
  page,
}) => {
  await page.route("**/api/v1/**", (route) => route.request().url().endsWith("/auth/me")
    ? route.fulfill({json:{username:"admin",roles:["ADMIN"]}}) : route.abort("connectionrefused"));
  await page.goto("/");
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(
    page.getByText("Snapshot demo", { exact: true }),
  ).not.toBeVisible();
  await page.getByRole("button", { name: "Explore sample report" }).click();
  await expect(page.getByText("Snapshot demo", { exact: true })).toBeVisible();
  await expect(
    page.getByRole("heading", { name: "Your audience, at a glance" }),
  ).toBeVisible();
  await expect(page.getByRole("button", { name: "Export CSV" })).toBeDisabled();
  await expect(
    page.getByRole("button", { name: "Customers", exact: true }),
  ).toBeDisabled();
});
test("renders a genuine empty report without pretending there are purchases", async ({
  page,
}) => {
  await reports(page);
  await page.route("**/api/v1/reports/segments?**", (route) =>
    route.fulfill({
      json: {
        ...summary,
        customerCount: 0,
        eligibleOrderCount: 0,
        monetary: 0,
        segments: summary.segments.map((s) => ({
          ...s,
          customerCount: 0,
          eligibleOrderCount: 0,
          monetary: 0,
        })),
      },
    }),
  );
  await page.route("**/api/v1/segments?**", (route) =>
    route.fulfill({
      json: { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 },
    }),
  );
  await page.goto("/#segments");
  await expect(
    page.getByRole("heading", { name: "Nothing here yet" }),
  ).toBeVisible();
  await expect(page.getByText("0 records", { exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Next page" })).toBeDisabled();
});
test("shows export errors and downloads the actual CSV response on success", async ({
  page,
}) => {
  await reports(page);
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "Your audience, at a glance" }),
  ).toBeVisible();
  await page.route("**/api/v1/reports/segments.csv?**", (route) =>
    route.fulfill({
      status: 400,
      json: { detail: "Export exceeds 10000 rows." },
    }),
  );
  await page.getByRole("button", { name: "Export CSV" }).click();
  await expect(page.getByRole("status")).toContainText(
    "Export exceeds 10000 rows.",
  );
  await page.route("**/api/v1/reports/segments.csv?**", (route) =>
    route.fulfill({
      contentType: "text/csv",
      body: '"customer_id","segment"\r\n"synthetic-id","VIP"\r\n',
    }),
  );
  const download = page.waitForEvent("download");
  await page.getByRole("button", { name: "Export CSV" }).click();
  expect((await download).suggestedFilename()).toBe(
    "segments-2026-06-30-PLN.csv",
  );
});
test("works on mobile without document overflow and navigates through the drawer", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await reports(page);
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "Your audience, at a glance" }),
  ).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  expect(
    await page
      .locator(".metric")
      .nth(2)
      .evaluate((element) => element.scrollWidth <= element.clientWidth),
  ).toBe(true);
  await page.screenshot({
    path: "test-results/marketflow-mobile.png",
    fullPage: true,
  });
  await page.getByRole("button", { name: "Open navigation" }).click();
  await page
    .getByRole("button", { name: "Recommendations", exact: true })
    .click();
  await expect(
    page.getByRole("heading", {
      name: "Good marketing starts with relevance.",
    }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Review idea" }).first().click();
  await expect(page.getByRole("dialog")).toBeVisible();
  await page.getByRole("button", { name: "Close dialog" }).click();
});
test("reads reports, currencies, records, pagination and CSV from the real Java API", async ({
  page,
  request,
}) => {
  test.skip(
    process.env.WEB_LIVE_API !== "1",
    "Set WEB_LIVE_API=1 with the Java API running to exercise the real backend.",
  );
  const csrf=await (await request.get("/api/v1/auth/csrf")).json();
  expect((await request.post("/api/v1/auth/login",{form:{username:"admin",password:process.env.WEB_ADMIN_PASSWORD!},headers:{[csrf.headerName]:csrf.token}})).status()).toBe(204);
  await page.goto("/");
  await page.getByLabel("Username",{exact:true}).fill("admin");
  await page.getByLabel("Password",{exact:true}).fill(process.env.WEB_ADMIN_PASSWORD!);
  await page.getByRole("button",{name:"Sign in",exact:true}).click();
  await expect(page.getByRole("button",{name:"Sign out",exact:true})).toBeVisible();
  const response = await request.get(
    "/api/v1/reports/segments?referenceDate=2026-06-30&currency=PLN&lookbackDays=365",
  );
  expect(response.ok()).toBe(true);
  const actual = await response.json();
  await page.goto("/");
  await expect(page.locator(".metric").nth(0).locator("strong")).toHaveText(
    String(actual.customerCount),
  );
  await page
    .getByRole("combobox", { name: "Currency", exact: true })
    .selectOption("EUR");
  await page.getByRole("button", { name: "Apply", exact: true }).click();
  const eur = await (
    await request.get(
      "/api/v1/reports/segments?referenceDate=2026-06-30&currency=EUR&lookbackDays=365",
    )
  ).json();
  await expect(page.locator(".metric").nth(2).locator("strong")).toContainText(
    new Intl.NumberFormat("en-GB", {
      style: "currency",
      currency: "EUR",
    }).format(eur.monetary),
  );
  const csv = page.waitForEvent("download");
  await page.getByRole("button", { name: "Export CSV" }).click();
  expect((await csv).suggestedFilename()).toBe("segments-2026-06-30-EUR.csv");
  await page.getByRole("button", { name: "Customers", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Customer directory" }),
  ).toBeVisible();
  await expect(page.locator("tbody tr")).toHaveCount(6);
  await page.getByRole("button", { name: "Orders", exact: true }).click();
  await expect(page.locator("tbody tr")).toHaveCount(10);
  await page.getByRole("button", { name: "Next page" }).click();
  await expect(page.locator("tbody tr")).toHaveCount(6);
  await expect(page.getByText("Page 2 of 2")).toBeVisible();
});
