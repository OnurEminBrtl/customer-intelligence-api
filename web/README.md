# MarketFlow web workspace

A local, read-only customer intelligence panel for the existing NovaShop Java API. The first web slice covers overview, customer/order browsing, RFM segments, campaign recommendations and CSV export. It does not add customer/order editing, authentication, campaign execution or AI calls.

## Run

Use Node.js 24 (verified: 24.18.0) and npm. From the repository root:

```powershell
# Terminal 1: project-local PostgreSQL 17 and Spring Boot
.\scripts\run.ps1

# Terminal 2: web workspace
cd web
npm ci
npm run dev
```

Open http://127.0.0.1:5173. The existing development database already contains the synthetic demo on this computer. A fresh checkout needs the separate documented PostgreSQL setup and explicit seed; never reset an existing database to obtain the demo.

The default report is 2026-06-30 / 365 days / PLN, matching the seed. Apply changes to reference date, window and currency together. Customer/order pages browse all records and do not inherit report eligibility filters. Segment filtering is performed by the API before pagination. Charts and the five segment tiles use the full unfiltered report; the explorer and its CSV can use a selected segment. Recommendation filtering selects entries with audience counts already supplied by the backend.

## Architecture

React 19.3.1 + TypeScript 7.0.2 + Vite 8.4.0. Plain CSS supplies the visual system; Lucide supplies icons. Manrope and Syne fonts are served locally from npm packages, without runtime font/CDN requests.

- `src/App.tsx`: workspace navigation, applied/draft report filters, abortable data loading and focused presentation components.
- `src/api.ts`: same-origin HTTP requests, problem responses and CSV download.
- `src/types.ts`: DTO types matching the Java contract.
- `src/format.ts`: display formatting and segment labels/colors, not eligibility or financial aggregation.
- `src/demo.ts`: fixed synthetic captured report. JSON is imported directly from repository demo outputs; segment rows mirror sample-segments.csv.
- `src/styles.css`: responsive layouts, tokens, CSS brand illustration, focus/reduced-motion support.
- `e2e/`: deterministic UI scenarios plus an explicit live Java API scenario.

Vite forwards /api to http://127.0.0.1:8080. Both servers bind to loopback. No backend CORS change, API key, environment file or alternate database is needed. Do not put secrets in client-side VITE_* variables.

RFM rules, score thresholds, aggregation, currencies and CSV policy remain in Java/SQL. JavaScript numbers are used only for formatting and chart geometry. Source DTO money currently arrives as JSON numbers under the existing API contract; arbitrary-precision monetary transport would require an intentional contract change.

The optional sample report is never an automatic fallback. After an API error the user may explicitly choose it. It is visibly labelled Snapshot demo, fixed to its date/window/currency, disables live record navigation and CSV, and provides a Connect Java API action. It never mutates the database.

## Verify

```powershell
npm run build
npm test
npm run test:e2e
# With scripts/run.ps1 running and the documented six-customer/16-order fixture:
$env:WEB_LIVE_API = '1'
npm run test:e2e
Remove-Item Env:WEB_LIVE_API
```

Browser tests use an existing Google Chrome installation through Playwright's chrome channel. No browser download is required on the verified development computer. If another machine lacks Chrome, install a supported browser intentionally or change the configured channel. Normal browser tests do not need PostgreSQL. The live fixture scenario is explicitly skipped unless WEB_LIVE_API=1.

Browser artifacts under test-results/ are ignored. The browser tests cover report rendering, submitted filters, server-side segment filtering, dialog focus, opt-in demo, empty states, export success/errors, mobile layout/navigation and live records/pagination/CSV.

For a compiled local preview: npm run build, then npm run preview at http://127.0.0.1:4173. The preview server also proxies /api to the running Java API. Vite development/preview servers are local tooling, not production hosting.

## Design and limitations

The visual direction uses a charcoal navigation shell, pale work surface, lime actions and consistent segment colors. The brand illustration is CSS/SVG, with no third-party photos or tracking. It adds no raster download or image generation service.

Charts show customer counts and eligible purchase values, not invented time series or uplift. Recommendation KPIs are future measurements, not achieved results. No consent, churn prediction or campaign performance is inferred from synthetic data. Production authentication, TLS, deployment/reverse-proxy configuration and authorization are outside this local slice. There is no public deployment and no automatic Git publication.

Dependencies are recorded in package-lock.json. React/Vite/Vitest/Playwright use MIT; TypeScript uses Apache-2.0; Lucide uses ISC; Manrope/Syne font distributions include SIL Open Font License notices in their packages. No paid service or new MCP connection is required.
