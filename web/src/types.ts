export const SEGMENTS = ["VIP", "LOYAL", "NEW", "AT_RISK", "INACTIVE"] as const;
export type Segment = (typeof SEGMENTS)[number];
export type Currency = "PLN" | "EUR" | "TRY";
export type View =
  "overview" | "customers" | "orders" | "segments" | "recommendations";
export interface Filters {
  referenceDate: string;
  currency: Currency;
  lookbackDays: number;
}
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export interface Customer {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  createdAt: string;
  updatedAt: string;
}
export interface Order {
  id: string;
  customerId: string;
  totalAmount: number | string;
  currency: Currency;
  orderedAt: string;
  status: "PLACED" | "COMPLETED" | "CANCELLED" | "REFUNDED";
  createdAt: string;
  updatedAt: string;
}
export interface CustomerSegment {
  customerId: string;
  recencyDays: number | null;
  frequency: number;
  monetary: number | string;
  rScore: number | null;
  fScore: number | null;
  mScore: number | null;
  segment: Segment;
}
export interface SegmentSummary {
  segment: Segment;
  customerCount: number;
  eligibleOrderCount: number;
  monetary: number | string;
}
export interface Summary extends Filters {
  policyVersion: string;
  customerCount: number;
  eligibleOrderCount: number;
  monetary: number | string;
  segments: SegmentSummary[];
}
export interface Recommendation {
  segment: Segment;
  audienceSize: number;
  campaignType: string;
  objective: string;
  suggestedAction: string;
  primaryKpi: string;
  rationale: string;
}
export interface Recommendations {
  recommendations: Recommendation[];
  requiresHumanReview: boolean;
  automatedSendingEnabled: boolean;
  recommendationPolicyVersion: string;
}
export interface ApiProblem {
  detail?: string;
  code?: string;
}
