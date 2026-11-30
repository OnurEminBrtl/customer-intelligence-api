# Deterministic campaign recommendations - Task #07

GET `/api/v1/recommendations?referenceDate=2026-06-30&currency=PLN`

Required referenceDate/currency and optional lookbackDays/segment follow the existing report contract. lookbackDays defaults to 365. There is no pagination: at most five segment-level recommendations are returned. A segment filter returns only that segment's recommendation, even if its audience is zero. Without a filter, all five planning entries are present.

## Policy campaign-v1

| Segment | Campaign type | Objective / suggested experiment | Primary KPI |
|---|---|---|---|
| VIP | VIP_EARLY_ACCESS | Recognize recent high-value repeat purchasing with relevant early access | Next purchase rate |
| LOYAL | LOYALTY_EXPERIMENT | Test a relevant loyalty benefit after budget/permission review | Repeat purchase rate |
| NEW | NEXT_PURCHASE_ONBOARDING | Test useful onboarding or complementary product guidance | Next purchase rate |
| AT_RISK | WIN_BACK_EXPERIMENT | Test value reminders or preference feedback | Reactivation rate |
| INACTIVE | REENGAGEMENT_REVIEW | Review history, freshness and contact eligibility before an experiment | Permission-checked audience coverage |

The service delegates to the full selected-population segment summary, preserving raw/scoring/filter/currency rules. It does not recompute segments, use page counts as audience sizes or include customer names/emails. Each entry has audienceSize, objective, suggestedAction, primaryKpi and rationale. Metadata carries segmentationPolicyVersion=rfm-v1 and recommendationPolicyVersion=campaign-v1.

For the same records, policy and request, the response is deterministic. A zero audience is shown as zero, not interpreted as a measured campaign opportunity. requiresHumanReview=true and automatedSendingEnabled=false. No provider call, AI output, message queue, sender, campaign execution or paid integration exists.

## Marketing interpretation and measurement

The API suggests hypotheses and KPI names, not measured uplift or computed campaign results. Agree on eligibility, contact permission, follow-up period, denominator and control group before an experiment.

- Next/repeat purchase rate: eligible audience members with a qualifying subsequent purchase divided by eligible members with a complete agreed follow-up window. Define whether the cohort is recent single-purchase or existing repeat purchasers.
- Reactivation rate: eligible past buyers completing a qualifying return purchase divided by eligible past buyers with complete follow-up. The lookback-based segment is not proof of churn.
- Permission-checked audience coverage: reviewed audience members with a valid documented contact basis/preference divided by the audience reviewed. The current API does not store consent or measure this KPI.

NEW is not proof of a first lifetime purchase. INACTIVE includes zero-purchase customers as well as older purchasers; review history before choosing activation versus reactivation. No discount amount or ROI promise is generated. Segmentation, targeting and positioning remain business decisions supported by these definitions, not replaced by them.

## Future AI comparison (not implemented)

campaign-v1 is the non-AI baseline. If an LLM experiment is later requested, use aggregate segment context rather than personal records, require structured drafts and compare against a reviewed evaluation set. Agree on cost/latency budgets before paid calls. Validate outputs, treat retrieved content as untrusted, fall back to this baseline on failure, and keep human approval. Authoritative scoring/financial rules and sending remain outside model control.
