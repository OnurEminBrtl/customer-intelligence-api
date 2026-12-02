> Task #09 below records the first web slice. Tasks #10–17 now extend it with local login and campaign forms; see [campaigns.md](campaigns.md) for the current contract and workflow.

# Local web panel - first slice

## Scope and acceptance

The developer requested a modern website after reviewing design skills and MCP options. Implement a local MarketFlow panel over the existing Customer Intelligence API. Keep the Java backend and the new project-local PostgreSQL installation. Do not use the old internship PostgreSQL.

Acceptance:
- Distinct, coherent desktop/mobile interface with usable navigation and legible charts/tables.
- Overview, paginated customer/order browsing, RFM explorer and recommendation review.
- Date/window/currency parameters submitted together; segment filtering before list pagination.
- Charts reflect actual API summaries; financial calculations and scoring stay on the backend.
- Actual CSV download with visible backend failures; no made-up growth, conversion or KPI results.
- Explicit loading, empty and error states. No silent switch to sample data.
- Optional labelled synthetic report snapshot with fixed parameters and disabled live-only actions.
- Native dialog keyboard behavior, visible focus, mobile navigation and reduced-motion support.
- Reproducible install/build/tests, ignored dependencies/artifacts, no secrets or new external service.
- No deployment, commit/push, campaign sending, paid AI or additional roadmap module.

The panel is read-only except for downloading existing reports. Customer/order CRUD remains available in the Java API, not in web forms in this slice. This keeps the first UI focused on the marketing analyst's reporting decision.

## Marketing use

An analyst can compare audience size and purchase value by segment, inspect a customer's RFM signals and review a segment-appropriate experiment. A named KPI explains what a later experiment should measure. It is not evidence of commercial impact. No eligible purchase means null recency/scores; no zero-day recency or assumed churn is substituted.

## Engineering choices

Use React + TypeScript + Vite with plain CSS and Lucide. Native controls/dialogs fit this bounded scope; no additional UI kit, router, global store, charting engine or backend framework is needed yet. Hash navigation supports refresh/back navigation, and requests are aborted/ignored when the active view/query changes.

Development and compiled preview use same-origin /api proxying to the loopback Java API. No credentials reach the browser. Fonts are locally bundled. Sample JSON imports existing captured demo outputs; sample segment rows mirror the committed CSV, not a second implementation of the RFM algorithm.

## Verification record

See docs/tasks.md for executed checks and results. Run instructions and browser-test prerequisites are in web/README.md. The native browser helper reported Windows error 267 (invalid directory); browser verification uses Playwright with the existing Chrome installation. Desktop/mobile screenshots are ignored local test artifacts and were visually inspected.

## Learning review (Turkish)

- React ekrandaki durum ve etkileşimleri yönetir; Java iş kurallarının ve veritabanı işlemlerinin sahibidir. DTO tipleri iki taraf arasındaki sözleşmeyi görünür kılar.
- Formda seçilen değerler taslak durumdadır. Apply ile tek sorgu olarak uygulanır; ekranın başlığı ile grafiğin farklı parametrelere ait olması önlenir.
- Sayfalı tablo, bütün kitle özeti ve CSV farklı veri kapsamlarıdır. Özet kartlarını mevcut tablo satırlarından hesaplamıyoruz.
- API hatasında otomatik örnek veri göstermek sorunu gizler. Açıkça seçilen ve etiketlenen snapshot, portföy demosunu dürüst tutar.
- Tasarımda renk tek başına bilgi taşımaz: segment adı, metrik etiketi ve sayılar da görünürdür. Mobilde tablolar kendi alanında yatay kayar.
- Otomasyon testleri ve ekran görüntüsü incelemesi farklı sorunları bulur: bir test tıklamanın çalıştığını, görsel inceleme tutarın kartına sığdığını kontrol eder.

Discussion questions:
1. Why can a report summary not be calculated from one page of customer rows?
2. Why is Vite's API proxy useful locally, and what must replace it in a deployed setup?
3. Why does a KPI label on a recommendation differ from a measured campaign result?
