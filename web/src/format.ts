import type { Segment } from "./types";
export const segmentMeta: Record<
  Segment,
  { label: string; description: string; color: string; short: string }
> = {
  VIP: {
    label: "VIP",
    description: "Recent, high-value repeat buyers",
    color: "#5263e8",
    short: "Recognize your best customers",
  },
  LOYAL: {
    label: "Loyal",
    description: "Recent repeat purchasers",
    color: "#95bb49",
    short: "Give loyalty a reason to grow",
  },
  NEW: {
    label: "New",
    description: "One recent purchase in this window",
    color: "#61b9b1",
    short: "Make the next purchase easier",
  },
  AT_RISK: {
    label: "At risk",
    description: "Last purchase 31–90 days ago",
    color: "#eea56c",
    short: "Reconnect while it matters",
  },
  INACTIVE: {
    label: "Inactive",
    description: "Older or no eligible purchases",
    color: "#b9bdc9",
    short: "Understand the silence first",
  },
};
export function money(value: string | number, currency: string) {
  // Presentation only. Financial aggregation and eligibility remain in Java/SQL.
  return new Intl.NumberFormat("en-GB", {
    style: "currency",
    currency,
    maximumFractionDigits: 2,
  }).format(Number(value));
}
export function date(value: string) {
  return new Intl.DateTimeFormat("en-GB", {
    dateStyle: "medium",
    timeZone: "UTC",
  }).format(new Date(value));
}
export function shortId(id: string) {
  return "#" + id.slice(-6);
}
export function percent(count: number, total: number) {
  return total ? Math.round((count / total) * 100) : 0;
}
