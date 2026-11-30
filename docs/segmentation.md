# Segmentation and export - Tasks #05-06

Status: business policy explicitly approved by the developer on 2026-11-30. Tasks #05-06 are implemented and verified with all 149 tests passing. The developer also authorized proceeding with proposed routine rules in later authorized stages without repeatedly asking for confirmation.

## Scope

Task #05: deterministic 1-5 R/F/M scores and exactly one VIP, LOYAL, NEW, AT_RISK or INACTIVE segment per current customer.

Task #06: optional segment filter applied before pagination, full-scope aggregate segment report and bounded CSV export. Reuse Task #04 UTC dates, observation period, current COMPLETED orders, per-currency totals and null/zero no-purchase behavior. No campaign sending, AI, new infrastructure or persistence schema is needed.

## Approved policy rfm-v1

These are fictional NovaShop learning assumptions, not empirically calibrated customer thresholds or exchange rates. Approved as an initial learning policy; calibrate against suitable data before real business use.

| Score | Recency days | Frequency | Monetary PLN | Monetary EUR | Monetary TRY |
|---|---|---|---|---|---|
| 5 | 0-7 | 10+ | 2000+ | 500+ | 20000+ |
| 4 | 8-30 | 5-9 | 1000-1999.99 | 250-499.99 | 10000-19999.99 |
| 3 | 31-60 | 3-4 | 500-999.99 | 125-249.99 | 5000-9999.99 |
| 2 | 61-90 | 2 | 100-499.99 | 25-124.99 | 1000-4999.99 |
| 1 | 91+ | 1 | below 100 | below 25 | below 1000 |

No eligible purchases: all three scores null, segment INACTIVE. Otherwise evaluate in order:

1. Recency >90 -> INACTIVE.
2. Recency 31-90 -> AT_RISK.
3. Remaining (recency <=30): frequency >=5 and monetary score >=4 -> VIP.
4. Remaining: frequency =1 -> NEW.
5. Remaining repeat purchasers -> LOYAL.

This precedence is mutually exclusive and exhaustive. NEW means a recent single eligible purchase in the observation window, not proof of the first lifetime purchase. INACTIVE includes customers with no eligible purchases; it is not proof of churn or marketing permission. A customer's segment can vary by currency/window and change after order status edits/refunds/deletions.

## API contracts

- GET /api/v1/segments: same required referenceDate/currency and lookbackDays/page/size defaults as Task #04, plus optional segment enum. Return raw metrics, nullable scores, segment and explicit policy version, with stable customer UUID ordering.
- GET /api/v1/reports/segments: same report parameters and optional segment; totals over the entire selected population, not a page. Include customer count, eligible order count, monetary total and counts/totals per segment in the selected currency.
- GET /api/v1/reports/segments.csv: all matching rows up to 10,000. Reject larger results explicitly (400 EXPORT_LIMIT_EXCEEDED); do not silently truncate. CSV includes report date/window/currency, customer UUID, R/F/M, scores, segment and policy version. No names/emails.

Keep list/summary/export eligibility and classification in one implementation. Never filter after page selection or report a page total as the population total. Scores use fixed reviewed thresholds rather than page-relative ranks.

## CSV behavior

UTF-8, comma-separated fields, CRLF rows, quoted fields and doubled embedded quotes. Export only typed identifiers/enums/dates/non-negative metrics. A small cell encoder additionally neutralizes formula-introducing text if later callers pass it. This is defense in depth, not a universal guarantee for edited/re-saved spreadsheet files. Sources: [OWASP CSV injection](https://community.owasp.org/attacks/CSV_Injection), [RFC 4180](https://www.rfc-editor.org/rfc/rfc4180).

## Implementation and acceptance criteria

Use a small segmentation feature package (enum, read repository, service/controller, DTOs and CSV helper), plus existing error handling and documentation. Share the actual raw-RFM eligibility query and date window rather than copying them into three endpoints. No generic rules platform, background export job or storage table.

Verify threshold boundaries, all currencies, no-purchase handling, segment precedence and coverage, filter-before-pagination, full-population summaries, empty exports, CSV escaping/formula cases and explicit export limits. Run the existing Maven Wrapper unit tests and complete PostgreSQL verification. Check no regressions or credential leaks. Do not mark unexecuted checks as passing or start Task #07 automatically.

## Preparation actually verified

- CsvCellTest: 13 tests passed (quoted fields, separators/quotes/newlines and formula introducers).
- RfmServiceTest after extracting the shared RfmWindow: 9 tests passed.
- Raw eligibility query exposed as a shared constant; no scoring policy has been applied.
- Final clean verify passed: 84 database-independent tests and 65 actual PostgreSQL integration tests (including 46 segmentation/report/export cases), 149 total, with no failures/errors/skips. The temporary cluster was stopped and removed. Detailed results are in tasks.md.

## Response details and limitations

List and summary responses carry the report window, currency, optional segmentFilter and policyVersion=rfm-v1. List rows expose rScore/fScore/mScore in addition to raw metrics and the segment, without names/emails. UUID order is fixed for an unchanged dataset. Offset pages and separately requested reports may differ if records change between calls.

The summary always contains all five segment groups, with zeros for unselected/empty groups. Its customerCount, eligibleOrderCount and monetary cover the entire filtered population, not a page. Size/page query arguments do not limit summary or CSV; pagination belongs to the list endpoint only. Example: 1 VIP row on a page can represent 200 VIP customers in the summary.

CSV uses text/csv;charset=UTF-8, a safe attachment filename and Cache-Control: no-store. Null recency/scores are empty CSV cells, distinct from numeric zero. A header-only file is valid for an empty filter. The implementation fetches at most 10001 rows, rejects an oversized result before serializing any CSV, and accepts exactly 10000. This is a bounded synchronous export, not a background job or a silent first-page download.

One native PostgreSQL CTE definition in SegmentationRepository owns the reviewed score/segment policy. It incorporates the existing raw aggregation SQL once and is reused for list/count/summary/export. RfmWindow supplies the same date validation and UTC boundaries to raw RFM and segmentation. Changing the policy must update its version and tests. No snapshots or migrations are required by this read-only slice.
