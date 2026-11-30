# Reproducible synthetic demo - Task #08

The checked-in demo fixture is fictional and uses reserved example.test addresses. It creates six customers and 16 order records, with fixed UUIDs and timestamps. It is not real sales data, a campaign experiment or evidence of improved conversion.

## Run

On a fresh Windows checkout, follow README prerequisites and install the separate project-local PostgreSQL if needed. In the project directory:

```powershell
# Terminal 1: starts the project database and API; Flyway applies V1/V2.
.\scripts\run.ps1
# Terminal 2: explicitly loads the fixture only into empty customer/order tables.
.\scripts\seed-demo.ps1
```

The helper uses only the new project PostgreSQL and its local development database on port 55432. It does not use the old internship PostgreSQL, accept remote connection parameters or print credentials. SQL runs in one transaction with table locks and an empty-table guard. Non-empty or already seeded tables cause a refusal and rollback; no truncate/delete/reset path is provided. Normal application startup never seeds data. Run migrations first.

Use **referenceDate=2026-06-30, lookbackDays=365, currency=PLN** to reproduce the expected fixture results. Using another date/currency can deliberately change them.

## Expected synthetic results

| Customer suffix | Recency | Frequency | Monetary PLN | Segment |
|---|---|---|---|---|
| 000001 | 1 | 5 | 1000.00 | VIP |
| 000002 | 10 | 2 | 100.00 | LOYAL |
| 000003 | 2 | 1 | 25.00 | NEW |
| 000004 | 45 | 3 | 300.00 | AT_RISK |
| 000005 | 149 | 1 | 10.00 | INACTIVE |
| 000006 | null | 0 | 0.00 | INACTIVE |

Summary: six current customers, 12 eligible PLN orders, 1435.00 PLN. Segment counts are 1 VIP, 1 LOYAL, 1 NEW, 1 AT_RISK and 2 INACTIVE. There is a separate eligible 500.00 EUR order. PLACED/REFUNDED/CANCELLED example orders are excluded from RFM. The EUR amount is never added to PLN.

## Walkthrough

```powershell
$context = 'referenceDate=2026-06-30&currency=PLN&lookbackDays=365'
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/reports/rfm?$context"
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/segments?$context"
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/reports/segments?$context"
Invoke-RestMethod "http://127.0.0.1:8080/api/v1/recommendations?$context&segment=AT_RISK"
Invoke-WebRequest "http://127.0.0.1:8080/api/v1/reports/segments.csv?$context" -OutFile "$env:TEMP\novashop-demo.csv"
```

The At Risk recommendation is WIN_BACK_EXPERIMENT with audienceSize=1. It is a planning recommendation requiring human review; nothing is sent. The complete CSV has one header plus six rows and no names/emails. Passing segment=VIP filters before pagination; the summary/export still include every selected VIP customer.

## Verification and stopping

DemoScenarioIT executes the same SQL file against the disposable PostgreSQL test database, checks counts/summaries/recommendations/currencies/CSV and proves repeated/non-empty loads preserve existing data. The test helper never resets development data. Actual final results and locally captured sample responses are recorded in tasks.md.

Ctrl+C stops the API. Stop the project database separately with `.\scripts\database.ps1 -Action Stop`; its data remains. To keep your own records, do not try to seed on top of them. A disposable integration run via scripts/verify.ps1 needs no manual cleanup and does not touch this development dataset.

Verified local outputs: [summary](../demo/sample-summary.json), [recommendations](../demo/sample-recommendations.json), [CSV](../demo/sample-segments.csv). The packaged application and database were stopped after capture; the synthetic development data remains available for the next run.
