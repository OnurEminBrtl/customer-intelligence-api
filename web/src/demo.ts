import summary from "../../demo/sample-summary.json" with { type: "json" };
import recommendations from "../../demo/sample-recommendations.json" with { type: "json" };
import type { CustomerSegment, Recommendations, Summary } from "./types";

// Captured API outputs only. No browser-side reconstruction of RFM business rules.
export const demoSummary = summary as Summary;
export const demoRecommendations = recommendations as Recommendations;
export const demoSegments: CustomerSegment[] = [
  {
    customerId: "00000000-0000-0000-0000-000000000001",
    recencyDays: 1,
    frequency: 5,
    monetary: "1000.00",
    rScore: 5,
    fScore: 4,
    mScore: 4,
    segment: "VIP",
  },
  {
    customerId: "00000000-0000-0000-0000-000000000002",
    recencyDays: 10,
    frequency: 2,
    monetary: "100.00",
    rScore: 4,
    fScore: 2,
    mScore: 2,
    segment: "LOYAL",
  },
  {
    customerId: "00000000-0000-0000-0000-000000000003",
    recencyDays: 2,
    frequency: 1,
    monetary: "25.00",
    rScore: 5,
    fScore: 1,
    mScore: 1,
    segment: "NEW",
  },
  {
    customerId: "00000000-0000-0000-0000-000000000004",
    recencyDays: 45,
    frequency: 3,
    monetary: "300.00",
    rScore: 3,
    fScore: 3,
    mScore: 2,
    segment: "AT_RISK",
  },
  {
    customerId: "00000000-0000-0000-0000-000000000005",
    recencyDays: 149,
    frequency: 1,
    monetary: "10.00",
    rScore: 1,
    fScore: 1,
    mScore: 1,
    segment: "INACTIVE",
  },
  {
    customerId: "00000000-0000-0000-0000-000000000006",
    recencyDays: null,
    frequency: 0,
    monetary: "0.00",
    rScore: null,
    fScore: null,
    mScore: null,
    segment: "INACTIVE",
  },
];
