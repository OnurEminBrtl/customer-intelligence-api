# Raw RFM report - Task #04

## Scope and approved business rules

The developer approved a small read-only slice: one endpoint, raw Recency/Frequency/Monetary values, and focused tests. No 1-5 scores, segment labels, snapshots, scheduled jobs, AI, new dependency or migration is added. Scoring thresholds and segment precedence require a later review.

`GET /api/v1/reports/rfm`

| Parameter | Rule |
|---|---|
| referenceDate | Required ISO date; no later than today in UTC |
| currency | Required PLN, EUR or TRY; never converted or mixed |
| lookbackDays | Default 365; 1-3660 days |
| page | Zero-based; default 0 |
| size | Default 20; 1-100 |

The inclusive first observation date is `referenceDate - (lookbackDays - 1)`. The last date is referenceDate. SQL uses a half-open UTC interval: `[windowStart at 00:00 UTC, referenceDate + 1 day at 00:00 UTC)`. A one-day window includes only the reference day. The start date must be in year 0001 or later; this prevents unsupported BCE/overflow inputs. Invalid parameters return 400 using the existing problem response format.

## Definitions

Only orders currently recorded as COMPLETED, in the selected currency and observation interval, are eligible.

- **Recency (recencyDays):** UTC calendar-day difference between referenceDate and the latest eligible orderedAt date. Lower means more recent; a purchase on the reference day is 0.
- **Frequency:** Count of eligible orders, not order line items or product units.
- **Monetary:** Exact sum of eligible totalAmount values. PostgreSQL numeric and Java BigDecimal preserve cents, including totals larger than a single order's amount limit.

All currently existing customers are included, regardless of their createdAt date. A customer with no eligible purchases has recencyDays=null, frequency=0 and monetary=0.00. Null recency is different from 0: it means there is no qualifying purchase in this report, rather than a purchase on the reference day.

PLACED, CANCELLED and REFUNDED orders are excluded. A fully refunded order contributes neither its original amount nor a negative adjustment. Deleted orders do not exist in the input and are excluded. Partial refunds are not supported by the order model.

## Current-state semantics

The report applies historical orderedAt windows to the **current customer and order records/statuses**. It does not reconstruct historical status, completion time or previously deleted rows. Later status changes/deletions can change a report generated with the same parameters. Customers created after referenceDate are still current customers and can appear with zero purchases or imported/backdated orders.

There is no completedAt or status history in this model. Do not describe this output as an accounting statement, historical snapshot, lifetime value, measured churn or a conversion improvement. Pagination is ordered by customer UUID; offset pages/counts can change during concurrent writes.

## Output and privacy

The response includes referenceDate, lookbackDays, selected currency, explicit UTC windowStart/windowEndExclusive, content and page/size/totalElements/totalPages. Rows contain customerId and the three raw metrics; no name, email or order collection is returned.

Illustrative synthetic row: a customer has two eligible PLN orders of 10.10 and 20.20, the latest on referenceDate. The row has recencyDays=0, frequency=2 and monetary=30.30. Another EUR order or a refunded PLN order does not change that PLN result.

```powershell
Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/reports/rfm?referenceDate=2026-01-10&currency=PLN&lookbackDays=365&page=0&size=20'
```

## Implementation and verification

The existing controller/service/repository style is retained. A read-only Spring Data repository uses one grouped LEFT JOIN query for a result page and a customer-count query when pagination needs it. Filters are in the JOIN condition, so customers without eligible orders remain visible. SQL computes MAX/COUNT/SUM; the application does not load all orders or run per-customer queries. The service builds UTC boundaries, validates the request and maps the projection to DTOs. No extra persistence model or schema change is needed.

Unit/HTTP tests cover defaults, leap-day boundaries, invalid input, pagination limits and null recency. Real PostgreSQL tests cover status/currency exclusions, deleted orders, microsecond interval boundaries, offset timestamps, exact cents/large sums, empty reports and pagination including zero-purchase customers. See tasks.md for actual execution results.

Sources: [PostgreSQL aggregates](https://www.postgresql.org/docs/17/functions-aggregate.html), [outer join semantics](https://www.postgresql.org/docs/17/queries-table-expressions.html).

## Marketing learning

The report gives an analyst a reproducible definition of purchase behavior for a specified observation period/currency under current-state semantics. It is a foundation for segmentation hypotheses: recency describes freshness, frequency repeat activity, and monetary purchase value. These dimensions do not independently establish retention, permission to contact a customer or future campaign performance. Validate calculations against synthetic reference fixtures before designing scores or campaign experiments.

For the subsequently approved scoring/segment/summary/export extension, see [segmentation.md](segmentation.md). The raw endpoint and its definitions remain unchanged.
