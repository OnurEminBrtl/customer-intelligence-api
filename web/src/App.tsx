import { useEffect, useRef, useState } from "react";
import type { FormEvent, ReactNode } from "react";
import {
  Activity,
  BarChart3,
  BookOpen,
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  CircleHelp,
  Download,
  ExternalLink,
  Layers3,
  LayoutDashboard,
  Lightbulb,
  LoaderCircle,
  Menu,
  RefreshCw,
  ShieldCheck,
  ShoppingBag,
  SlidersHorizontal,
  Sparkles,
  Users,
  X,
} from "lucide-react";
import type {
  Customer,
  CustomerSegment,
  Filters,
  Order,
  Page,
  Recommendation,
  Recommendations,
  Segment,
  Summary,
  View,
} from "./types";
import { SEGMENTS } from "./types";
import { downloadCsv, reportQuery, request } from "./api";
import { date, money, percent, segmentMeta, shortId } from "./format";
import { demoRecommendations, demoSegments, demoSummary } from "./demo";

import Campaigns from "./Campaigns";
import type { SessionUser } from "./SessionApp";

const nav = [
  { id: "overview", label: "Overview", icon: LayoutDashboard },
  { id: "customers", label: "Customers", icon: Users },
  { id: "orders", label: "Orders", icon: ShoppingBag },
  { id: "segments", label: "Segments", icon: Layers3 },
  { id: "campaigns", label: "Campaigns", icon: Activity },
  { id: "recommendations", label: "Recommendations", icon: Lightbulb },
] as const;
const titles: Record<View, { title: string; subtitle: string }> = {
  campaigns: { title: "Turn insight into a considered plan.", subtitle: "Manage campaigns and learn from recorded results." },
  overview: {
    title: "See the people behind the purchases.",
    subtitle: "Your customer relationships, brought into focus.",
  },
  customers: {
    title: "Every relationship starts here.",
    subtitle: "Explore the customers in your NovaShop workspace.",
  },
  orders: {
    title: "The purchases behind the patterns.",
    subtitle: "Review order records, currencies and current statuses.",
  },
  segments: {
    title: "Different customers. Different next steps.",
    subtitle: "Understand your audience through recency, frequency and spend.",
  },
  recommendations: {
    title: "From understanding to opportunity.",
    subtitle: "Thoughtful starting points for your next marketing experiment.",
  },
};
const initialFilters: Filters = {
  referenceDate: "2026-06-30",
  currency: "PLN",
  lookbackDays: 365,
};
const pageSize = 10;

function Badge({ segment }: { segment: Segment }) {
  return (
    <span className={"badge badge-" + segment.toLowerCase()}>
      <span />
      {segmentMeta[segment].label}
    </span>
  );
}
function Empty({ children }: { children: ReactNode }) {
  return (
    <div className="empty">
      <Layers3 size={30} />
      <h3>Nothing here yet</h3>
      <p>{children}</p>
    </div>
  );
}
function Pagination({
  page,
  totalPages,
  totalElements,
  onPage,
}: {
  page: number;
  totalPages: number;
  totalElements: number;
  onPage: (page: number) => void;
}) {
  return (
    <div className="pagination">
      <span>
        {totalElements === 0
          ? "0 records"
          : `${page * pageSize + 1}–${Math.min((page + 1) * pageSize, totalElements)} of ${totalElements} records`}
      </span>
      <div>
        <button
          className="icon-button"
          aria-label="Previous page"
          disabled={page === 0}
          onClick={() => onPage(page - 1)}
        >
          <ChevronLeft size={17} />
        </button>
        <span>
          Page {page + 1} of {Math.max(1, totalPages)}
        </span>
        <button
          className="icon-button"
          aria-label="Next page"
          disabled={page + 1 >= totalPages}
          onClick={() => onPage(page + 1)}
        >
          <ChevronRight size={17} />
        </button>
      </div>
    </div>
  );
}
function SegmentSelect({
  value,
  onChange,
}: {
  value: Segment | "";
  onChange: (segment: Segment | "") => void;
}) {
  return (
    <label className="select-wrap">
      <SlidersHorizontal size={15} />
      <span className="sr-only">Filter by segment</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value as Segment | "")}
      >
        <option value="">All segments</option>
        {SEGMENTS.map((s) => (
          <option key={s} value={s}>
            {segmentMeta[s].label}
          </option>
        ))}
      </select>
      <ChevronDown size={14} />
    </label>
  );
}
function SegmentTable({
  data,
  currency,
}: {
  data: CustomerSegment[];
  currency: string;
}) {
  return (
    <div
      className="table-scroll"
      tabIndex={0}
      aria-label="Customer RFM results"
    >
      <table>
        <thead>
          <tr>
            <th>Customer</th>
            <th>Segment</th>
            <th>
              Recency <span>days</span>
            </th>
            <th>Purchases</th>
            <th>Spend</th>
            <th>R / F / M</th>
          </tr>
        </thead>
        <tbody>
          {data.map((row) => (
            <tr key={row.customerId}>
              <td>
                <span className="customer-cell">
                  <span className="mini-avatar">
                    {row.customerId.slice(-2)}
                  </span>
                  <span>
                    <strong>Customer {shortId(row.customerId)}</strong>
                    <small title={row.customerId}>
                      {row.customerId.slice(0, 8)}…{row.customerId.slice(-4)}
                    </small>
                  </span>
                </span>
              </td>
              <td>
                <Badge segment={row.segment} />
              </td>
              <td>{row.recencyDays ?? "—"}</td>
              <td>{row.frequency}</td>
              <td className="numeric">{money(row.monetary, currency)}</td>
              <td>
                <span
                  className="scores"
                  aria-label={
                    row.rScore === null
                      ? "No eligible purchase; scores unavailable"
                      : `Recency ${row.rScore}, frequency ${row.fScore}, monetary ${row.mScore}`
                  }
                >
                  {[row.rScore, row.fScore, row.mScore].map((score, i) => (
                    <span
                      key={i}
                      className={
                        score !== null && score >= 4 ? "score-high" : ""
                      }
                    >
                      {score ?? "—"}
                    </span>
                  ))}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
function Audience({
  summary,
  onSelect,
}: {
  summary: Summary;
  onSelect: (segment: Segment) => void;
}) {
  let cursor = 0;
  const stops = summary.segments
    .map((s) => {
      const start = cursor;
      cursor += summary.customerCount
        ? (s.customerCount / summary.customerCount) * 100
        : 0;
      return `${segmentMeta[s.segment].color} ${start}% ${cursor}%`;
    })
    .join(", ");
  return (
    <section className="panel audience-panel">
      <div className="panel-heading">
        <div>
          <h2>Your audience, at a glance</h2>
          <p>A place for every customer.</p>
        </div>
        <Layers3 size={20} className="muted" />
      </div>
      <div className="audience-body">
        <div
          className="donut"
          role="img"
          aria-label={`Audience breakdown: ${summary.segments.map((s) => `${segmentMeta[s.segment].label} ${s.customerCount}`).join(", ")}`}
          style={{
            background: summary.customerCount
              ? `conic-gradient(${stops})`
              : "#e6e8ef",
          }}
        >
          <div>
            <strong>{summary.customerCount}</strong>
            <span>customers</span>
          </div>
        </div>
        <div className="legend">
          {summary.segments.map((s) => (
            <button key={s.segment} onClick={() => onSelect(s.segment)}>
              <span className="legend-label">
                <i style={{ background: segmentMeta[s.segment].color }} />
                {segmentMeta[s.segment].label}
              </span>
              <span>
                <strong>{s.customerCount}</strong>
                <small>
                  {percent(s.customerCount, summary.customerCount)}%
                </small>
              </span>
            </button>
          ))}
        </div>
      </div>
      <div className="panel-note">
        <ShieldCheck size={15} />
        One customer. One segment. No overlap.
      </div>
    </section>
  );
}
function Opportunities({
  summary,
  onSelect,
}: {
  summary: Summary;
  onSelect: (segment: Segment) => void;
}) {
  const max = Math.max(...summary.segments.map((s) => Number(s.monetary)), 1);
  return (
    <section className="panel spend-panel">
      <div className="panel-heading">
        <div>
          <h2>Where the value lives</h2>
          <p>Eligible purchase value by segment · {summary.currency}</p>
        </div>
        <BarChart3 size={20} className="muted" />
      </div>
      <div className="spend-bars">
        {summary.segments.map((s) => (
          <button
            key={s.segment}
            className="spend-row"
            onClick={() => onSelect(s.segment)}
          >
            <span>{segmentMeta[s.segment].label}</span>
            <span className="bar-track">
              <i
                style={{
                  width: (Number(s.monetary) / max) * 100 + "%",
                  background: segmentMeta[s.segment].color,
                }}
              />
            </span>
            <strong>{money(s.monetary, summary.currency)}</strong>
          </button>
        ))}
      </div>
      <div className="panel-note">
        Completed purchases only. Currencies stay separate.
      </div>
    </section>
  );
}
function RecommendationCard({
  item,
  onOpen,
}: {
  item: Recommendation;
  onOpen: () => void;
}) {
  return (
    <article
      className={"recommendation-card rec-" + item.segment.toLowerCase()}
    >
      <div className="recommendation-top">
        <Badge segment={item.segment} />
        <span>
          {item.audienceSize}{" "}
          {item.audienceSize === 1 ? "customer" : "customers"}
        </span>
      </div>
      <h3>{segmentMeta[item.segment].short}</h3>
      <p>{item.objective}</p>
      <div className="recommendation-bottom">
        <span>
          Measure: <strong>{item.primaryKpi}</strong>
        </span>
        <button className="text-button" onClick={onOpen}>
          Review idea <ExternalLink size={14} />
        </button>
      </div>
    </article>
  );
}

export default function App({user,initialDemo=false}:{user:SessionUser|null;initialDemo?:boolean}) {
  const [view, setView] = useState<View>(() => {
    if(initialDemo)return "overview";
    const hash = window.location.hash.slice(1);
    return nav.some((n) => n.id === hash) ? (hash as View) : "overview";
  });
  const [menuOpen, setMenuOpen] = useState(false);
  const [mobile, setMobile] = useState(
    () => window.matchMedia("(max-width: 900px)").matches,
  );
  const [filters, setFilters] = useState<Filters>(initialFilters);
  const [draft, setDraft] = useState<Filters>(initialFilters);
  const [segment, setSegment] = useState<Segment | "">("");
  const [page, setPage] = useState(0);
  const [refresh, setRefresh] = useState(0);
  const [source, setSource] = useState<"api" | "demo">(initialDemo?"demo":"api");
  const [summary, setSummary] = useState<Summary | null>(null);
  const [recommendations, setRecommendations] =
    useState<Recommendations | null>(null);
  const [segments, setSegments] = useState<Page<CustomerSegment> | null>(null);
  const [customers, setCustomers] = useState<Page<Customer> | null>(null);
  const [orders, setOrders] = useState<Page<Order> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [exporting, setExporting] = useState(false);
  const [selectedIdea, setSelectedIdea] = useState<Recommendation | null>(null);
  const [showGuide, setShowGuide] = useState(false);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const contentRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    const query = window.matchMedia("(max-width: 900px)");
    const resize = () => setMobile(query.matches);
    const escape = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMenuOpen(false);
    };
    query.addEventListener("change", resize);
    window.addEventListener("keydown", escape);
    return () => {
      query.removeEventListener("change", resize);
      window.removeEventListener("keydown", escape);
    };
  }, []);
  useEffect(() => {
    const onHash = () => {
      const hash = window.location.hash.slice(1);
      if (nav.some((n) => n.id === hash)) {
        setView(hash as View);
        setPage(0);
        setMenuOpen(false);
      }
    };
    window.addEventListener("hashchange", onHash);
    return () => window.removeEventListener("hashchange", onHash);
  }, []);
  useEffect(() => {
    if (selectedIdea || showGuide) dialogRef.current?.showModal();
    else dialogRef.current?.close();
  }, [selectedIdea, showGuide]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    setLoading(true);
    setError("");
    setSummary(null);
    setRecommendations(null);
    setSegments(null);
    setCustomers(null);
    setOrders(null);
    if (source === "demo") {
      const rows = segment
        ? demoSegments.filter((s) => s.segment === segment)
        : demoSegments;
      setSummary(demoSummary);
      setRecommendations(demoRecommendations);
      setSegments({
        content: rows,
        page: 0,
        size: pageSize,
        totalElements: rows.length,
        totalPages: rows.length ? 1 : 0,
      });
      setLoading(false);
      return () => {
        active = false;
        controller.abort();
      };
    }
    if(view === "campaigns") {
      setLoading(false);
      return ()=>controller.abort();
    }
    const query = reportQuery(filters);
    const jobs: Promise<void>[] = [];
    const get = <T,>(path: string, setter: (value: T) => void) =>
      request<T>(path, controller.signal).then((value) => {
        if (active) setter(value);
      });
    if (view === "customers")
      jobs.push(
        get<Page<Customer>>(
          `customers?page=${page}&size=${pageSize}`,
          setCustomers,
        ),
      );
    else if (view === "orders")
      jobs.push(
        get<Page<Order>>(`orders?page=${page}&size=${pageSize}`, setOrders),
      );
    else {
      jobs.push(get<Summary>("reports/segments?" + query, setSummary));
      jobs.push(
        get<Recommendations>("recommendations?" + query, setRecommendations),
      );
      if (view !== "recommendations")
        jobs.push(
          get<Page<CustomerSegment>>(
            "segments?" +
              reportQuery(filters, view === "segments" ? segment : "") +
              `&page=${page}&size=${pageSize}`,
            setSegments,
          ),
        );
    }
    Promise.all(jobs)
      .catch((err) => {
        if (active && err.name !== "AbortError") setError(err.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
      controller.abort();
    };
  }, [view, filters, segment, page, refresh, source]);

  function navigate(next: View, nextSegment: Segment | "" = "") {
    setView(next);
    setSegment(nextSegment);
    setPage(0);
    setMenuOpen(false);
    window.location.hash = next;
    setTimeout(() => contentRef.current?.focus(), 0);
  }
  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setFilters({ ...draft });
    setPage(0);
    setNotice("");
  }
  function exploreDemo() {
    setSource("demo");
    setFilters(initialFilters);
    setDraft(initialFilters);
    setPage(0);
    setSegment("");
    if (view === "customers" || view === "orders" || view === "campaigns") navigate("overview");
    setNotice(
      "You are exploring a fixed synthetic API snapshot from 30 June 2026.",
    );
  }
  async function exportData() {
    setExporting(true);
    setNotice("");
    try {
      await downloadCsv(filters, view === "segments" ? segment : "");
      setNotice(
        "CSV downloaded. It includes customer IDs, metrics and segments, without names or emails.",
      );
    } catch (err) {
      setNotice(
        err instanceof Error ? err.message : "Export failed. Please try again.",
      );
    } finally {
      setExporting(false);
    }
  }
  const isReport = view !== "customers" && view !== "orders" && view !== "campaigns";
  const busy = loading || !!error;
  const allIdeas = recommendations?.recommendations ?? [];
  const ideas = segment
    ? allIdeas.filter((r) => r.segment === segment)
    : allIdeas;
  const activeCustomers =
    summary?.segments
      .filter((s) => s.segment !== "INACTIVE")
      .reduce((count, s) => count + s.customerCount, 0) ?? 0;
  const atRisk =
    summary?.segments.find((s) => s.segment === "AT_RISK")?.customerCount ?? 0;
  const dialogTitle = showGuide
    ? "A little context goes a long way."
    : selectedIdea
      ? segmentMeta[selectedIdea.segment].short
      : "";

  return (
    <div className="app">
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      {menuOpen && (
        <button
          className="sidebar-backdrop"
          aria-label="Close navigation"
          onClick={() => setMenuOpen(false)}
        />
      )}
      <aside
        inert={mobile && !menuOpen}
        className={"sidebar " + (menuOpen ? "is-open" : "")}
        aria-label="Main navigation"
      >
        <a
          className="brand"
          href="#overview"
          onClick={() => navigate("overview")}
        >
          <span className="brand-mark">
            <svg viewBox="0 0 32 32" aria-hidden="true">
              <path d="M3 24V9h6l7 9 7-9h6v15h-6v-6l-7 9-7-9v6z" />
            </svg>
          </span>
          <span>
            marketflow<span className="brand-period">.</span>
          </span>
        </a>
        <div className="workspace">
          <span className="shop-logo">
            <ShoppingBag size={20} />
          </span>
          <div>
            <strong>NovaShop</strong>
            <span>Customer intelligence</span>
          </div>
          <span className="workspace-tag">Local</span>
        </div>
        <div className="nav-label">Workspace</div>
        <nav>
          {nav.map((n) => (
            <button
              key={n.id}
              className={"nav-item " + (view === n.id ? "active" : "")}
              aria-current={view === n.id ? "page" : undefined}
              disabled={
                source === "demo" && (n.id === "customers" || n.id === "orders" || n.id === "campaigns")
              }
              title={
                source === "demo" && (n.id === "customers" || n.id === "orders" || n.id === "campaigns")
                  ? "Connect the Java API to browse records"
                  : undefined
              }
              onClick={() => navigate(n.id)}
            >
              <n.icon size={19} strokeWidth={1.7} />
              <span>{n.label}</span>
              {n.id === "recommendations" && (
                <Sparkles className="nav-spark" size={14} />
              )}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="learning-card">
            <span className="learning-icon">
              <Activity size={22} />
            </span>
            <h3>
              Small insights.
              <br />
              Better decisions.
            </h3>
            <p>
              Know your audience.
              <br />
              Find your next move.
            </p>
            <button onClick={() => setShowGuide(true)}>
              Explore the method <BookOpen size={14} />
            </button>
          </div>
          <button className="guide-button" onClick={() => setShowGuide(true)}>
            <CircleHelp size={17} />
            Workspace guide
          </button>
          <div className="profile">
            <span className="avatar">OE</span>
            <div>
              <strong>Onurhan Emin</strong>
              <span>Learning workspace</span>
            </div>
          </div>
        </div>
      </aside>
      <div className="main-shell" inert={mobile && menuOpen}>
        <header className="topbar">
          <div className="breadcrumb">
            <button
              className="icon-button mobile-menu"
              aria-label="Open navigation"
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen(!menuOpen)}
            >
              <Menu size={21} />
            </button>
            <span>Workspace</span>
            <ChevronRight size={13} />
            <strong>{nav.find((n) => n.id === view)?.label}</strong>
          </div>
          <div className="topbar-right">
            <span
              className={
                "source-badge " + (source === "demo" ? "demo-source" : "")
              }
            >
              {source === "demo"
                ? "Snapshot demo"
                : error
                  ? "API unavailable"
                  : loading
                    ? "Connecting…"
                    : "Local Java API"}
            </span>
            <button
              className="icon-button help-top"
              aria-label="Open workspace guide"
              onClick={() => setShowGuide(true)}
            >
              <CircleHelp size={19} />
            </button>
            <span className="avatar top-avatar">OE</span>
          </div>
        </header>
        <main id="main">
          <div className="page-heading">
            <div>
              <div className="page-kicker">
                <span className="tiny-mark" />
                Customer intelligence
              </div>
              <h1 ref={contentRef} tabIndex={-1}>
                {titles[view].title}
              </h1>
              <p>{titles[view].subtitle}</p>
            </div>
            {isReport && (
              <button
                className="button button-light export-button"
                disabled={busy || exporting || source === "demo"}
                onClick={exportData}
              >
                {exporting ? (
                  <LoaderCircle size={16} className="spin" />
                ) : (
                  <Download size={16} />
                )}
                Export CSV
              </button>
            )}
          </div>
          <div className="report-toolbar">
            <span className="synthetic-label">
              <ShieldCheck size={15} />
              Synthetic learning workspace
            </span>
            {source === "demo" ? (
              <div className="snapshot-controls">
                <span>30 Jun 2026 · 365 days · PLN</span>
                <button
                  className="text-button"
                  onClick={() => {
                    setSource("api");
                    setNotice("");
                  }}
                >
                  Connect Java API <RefreshCw size={14} />
                </button>
              </div>
            ) : isReport ? (
              <form className="filter-form" onSubmit={applyFilters}>
                <label>
                  <span>Reference date</span>
                  <input
                    type="date"
                    aria-label="Reference date"
                    value={draft.referenceDate}
                    max={new Date().toISOString().slice(0, 10)}
                    required
                    onChange={(e) =>
                      setDraft({ ...draft, referenceDate: e.target.value })
                    }
                  />
                </label>
                <label>
                  <span>Window</span>
                  <select
                    aria-label="Lookback window"
                    value={draft.lookbackDays}
                    onChange={(e) =>
                      setDraft({
                        ...draft,
                        lookbackDays: Number(e.target.value),
                      })
                    }
                  >
                    <option value={30}>30 days</option>
                    <option value={90}>90 days</option>
                    <option value={365}>365 days</option>
                  </select>
                </label>
                <label>
                  <span>Currency</span>
                  <select
                    aria-label="Currency"
                    value={draft.currency}
                    onChange={(e) =>
                      setDraft({
                        ...draft,
                        currency: e.target.value as Filters["currency"],
                      })
                    }
                  >
                    <option>PLN</option>
                    <option>EUR</option>
                    <option>TRY</option>
                  </select>
                </label>
                <button
                  className="button button-dark"
                  type="submit"
                  disabled={loading}
                >
                  Apply <Check size={14} />
                </button>
              </form>
            ) : (
              <span className="toolbar-note">
                All records · amounts retain their original currency
              </span>
            )}
          </div>
          {notice && (
            <div className="notice" role="status">
              <span>{notice}</span>
              <button
                className="icon-button"
                aria-label="Dismiss message"
                onClick={() => setNotice("")}
              >
                <X size={16} />
              </button>
            </div>
          )}
          {view === "campaigns" && source === "api" ? (
            <Campaigns admin={user?.roles.includes("ADMIN")??false}/>
          ) : loading ? (
            <div className="loading-state" role="status">
              <LoaderCircle className="spin" size={27} />
              <h2>Bringing your workspace into focus</h2>
              <p>Reading customer intelligence from the Java API.</p>
              <div className="skeleton-row">
                <i />
                <i />
                <i />
              </div>
            </div>
          ) : error ? (
            <section className="error-state" role="alert">
              <span className="error-icon">
                <Activity size={28} />
              </span>
              <h2>Let’s reconnect your workspace.</h2>
              <p>{error}</p>
              <div>
                <button
                  className="button button-dark"
                  onClick={() => setRefresh(refresh + 1)}
                >
                  <RefreshCw size={16} />
                  Try again
                </button>
                <button className="button button-light" onClick={exploreDemo}>
                  Explore sample report
                </button>
              </div>
              <small>
                The sample report is a labelled, fixed snapshot. It never
                replaces a failed API response automatically.
              </small>
            </section>
          ) : (
            <>
              {view === "overview" && summary && (
                <>
                  <section className="welcome-banner">
                    <div className="banner-copy">
                      <span>
                        <Sparkles size={15} />
                        Clarity before your next campaign
                      </span>
                      <h2>
                        Your customers have a story.
                        <br />
                        Find the next chapter.
                      </h2>
                      <p>
                        Spot the relationships worth nurturing.
                        <br />
                        Turn purchase patterns into a thoughtful next step.
                      </p>
                      <button
                        className="button button-lime"
                        onClick={() => navigate("recommendations")}
                      >
                        Explore recommendations <Lightbulb size={16} />
                      </button>
                    </div>
                    <div className="flow-art" aria-hidden="true">
                      <div className="art-grid" />
                      <div className="orb orb-back" />
                      <div className="orbit orbit-one" />
                      <div className="orbit orbit-two" />
                      <div className="orb orb-front" />
                      <span className="art-label art-label-one">
                        <i />
                        Understand
                      </span>
                      <span className="art-label art-label-two">
                        <i />
                        Connect
                      </span>
                      <span className="art-cross">+</span>
                    </div>
                    <span className="banner-footnote">
                      Built on RFM. Guided by you.
                    </span>
                  </section>
                  <div className="metrics-grid">
                    <article className="metric">
                      <span className="metric-icon">
                        <Users size={18} />
                      </span>
                      <p>Total customers</p>
                      <strong>{summary.customerCount}</strong>
                      <span>Across your selected report</span>
                    </article>
                    <article className="metric">
                      <span className="metric-icon">
                        <ShoppingBag size={18} />
                      </span>
                      <p>Eligible purchases</p>
                      <strong>{summary.eligibleOrderCount}</strong>
                      <span>Completed, in-window orders</span>
                    </article>
                    <article className="metric">
                      <span className="metric-icon">
                        <BarChart3 size={18} />
                      </span>
                      <p>Purchase value</p>
                      <strong>
                        {money(summary.monetary, summary.currency)}
                      </strong>
                      <span>{summary.currency} only · no currency mixing</span>
                    </article>
                    <article className="metric metric-highlight">
                      <span className="metric-icon">
                        <Activity size={18} />
                      </span>
                      <p>Active relationships</p>
                      <strong>
                        {activeCustomers}
                        <small> / {summary.customerCount}</small>
                      </strong>
                      <span>Customers outside Inactive</span>
                    </article>
                  </div>
                  <div className="analytics-grid">
                    <Audience
                      summary={summary}
                      onSelect={(s) => navigate("segments", s)}
                    />
                    <Opportunities
                      summary={summary}
                      onSelect={(s) => navigate("segments", s)}
                    />
                  </div>
                  <section className="insight-strip">
                    <span className="insight-symbol">
                      <Lightbulb size={21} />
                    </span>
                    <div>
                      <strong>
                        {atRisk
                          ? `${atRisk} customer${atRisk === 1 ? "" : "s"} may be ready for a check-in.`
                          : "A useful next step starts with context."}
                      </strong>
                      <p>
                        {atRisk
                          ? "Their last eligible purchase was 31–90 days ago. Review a small win-back experiment."
                          : "Review your segments before choosing a marketing experiment."}
                      </p>
                    </div>
                    <button
                      className="text-button"
                      onClick={() =>
                        navigate("recommendations", atRisk ? "AT_RISK" : "")
                      }
                    >
                      Review opportunity <ExternalLink size={15} />
                    </button>
                  </section>
                </>
              )}
              {(view === "overview" || view === "segments") && segments && (
                <>
                  {view === "segments" && summary && (
                    <div className="segment-tiles">
                      {summary.segments.map((s) => (
                        <button
                          key={s.segment}
                          className={
                            "segment-tile " +
                            (segment === s.segment ? "selected" : "")
                          }
                          aria-pressed={segment === s.segment}
                          onClick={() => {
                            setSegment(segment === s.segment ? "" : s.segment);
                            setPage(0);
                          }}
                        >
                          <Badge segment={s.segment} />
                          <strong>{s.customerCount}</strong>
                          <span>{segmentMeta[s.segment].description}</span>
                          <div className="tile-meter">
                            <i
                              style={{
                                background: segmentMeta[s.segment].color,
                                width:
                                  percent(
                                    s.customerCount,
                                    summary.customerCount,
                                  ) + "%",
                              }}
                            />
                          </div>
                        </button>
                      ))}
                    </div>
                  )}
                  <section className="panel customer-panel">
                    <div className="panel-heading">
                      <div>
                        <h2>
                          {view === "overview"
                            ? "Meet your customer segments"
                            : "Customer RFM explorer"}
                        </h2>
                        <p>
                          {view === "overview"
                            ? "The signals behind more relevant relationships."
                            : "Filters apply before pagination. Scores are calculated by the Java API."}
                        </p>
                      </div>
                      {view === "overview" ? (
                        <button
                          className="text-button"
                          onClick={() => navigate("segments")}
                        >
                          Explore segments <Layers3 size={15} />
                        </button>
                      ) : (
                        <SegmentSelect
                          value={segment}
                          onChange={(s) => {
                            setSegment(s);
                            setPage(0);
                          }}
                        />
                      )}
                    </div>
                    {segments.content.length ? (
                      <SegmentTable
                        data={segments.content}
                        currency={filters.currency}
                      />
                    ) : (
                      <Empty>
                        No customers match this segment. Try another filter or
                        add synthetic records through the API.
                      </Empty>
                    )}
                    <Pagination {...segments} onPage={setPage} />
                  </section>
                </>
              )}
              {source === "demo" &&
                (view === "customers" || view === "orders") && (
                  <Empty>
                    Connect the Java API to browse customer and order records.
                    The snapshot contains reports only.
                  </Empty>
                )}
              {view === "customers" && customers && (
                <section className="panel">
                  <div className="panel-heading">
                    <div>
                      <h2>Customer directory</h2>
                      <p>
                        {customers.totalElements} customers · stable order by
                        creation date and ID
                      </p>
                    </div>
                    <Users className="muted" size={22} />
                  </div>
                  {customers.content.length ? (
                    <div
                      className="table-scroll"
                      tabIndex={0}
                      aria-label="Customer directory"
                    >
                      <table>
                        <thead>
                          <tr>
                            <th>Customer</th>
                            <th>Email</th>
                            <th>Customer ID</th>
                            <th>Created · UTC</th>
                          </tr>
                        </thead>
                        <tbody>
                          {customers.content.map((c) => (
                            <tr key={c.id}>
                              <td>
                                <span className="customer-cell">
                                  <span className="mini-avatar">
                                    {c.firstName.slice(0, 1)}
                                    {c.lastName.slice(0, 1)}
                                  </span>
                                  <strong>
                                    {c.firstName} {c.lastName}
                                  </strong>
                                </span>
                              </td>
                              <td>{c.email}</td>
                              <td>
                                <code title={c.id}>{shortId(c.id)}</code>
                              </td>
                              <td>{date(c.createdAt)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <Empty>
                      No customers are stored yet. This panel reads records from
                      the existing customer API.
                    </Empty>
                  )}
                  <Pagination {...customers} onPage={setPage} />
                </section>
              )}
              {view === "orders" && orders && (
                <section className="panel">
                  <div className="panel-heading">
                    <div>
                      <h2>Order ledger</h2>
                      <p>
                        {orders.totalElements} orders · all statuses and
                        currencies
                      </p>
                    </div>
                    <ShoppingBag className="muted" size={22} />
                  </div>
                  {orders.content.length ? (
                    <div
                      className="table-scroll"
                      tabIndex={0}
                      aria-label="Order ledger"
                    >
                      <table>
                        <thead>
                          <tr>
                            <th>Order</th>
                            <th>Customer</th>
                            <th>Amount</th>
                            <th>Status</th>
                            <th>Ordered · UTC</th>
                          </tr>
                        </thead>
                        <tbody>
                          {orders.content.map((o) => (
                            <tr key={o.id}>
                              <td>
                                <strong title={o.id}>{shortId(o.id)}</strong>
                              </td>
                              <td>
                                <code title={o.customerId}>
                                  {shortId(o.customerId)}
                                </code>
                              </td>
                              <td className="numeric">
                                {money(o.totalAmount, o.currency)}
                              </td>
                              <td>
                                <span
                                  className={
                                    "order-status status-" +
                                    o.status.toLowerCase()
                                  }
                                >
                                  {o.status.toLowerCase()}
                                </span>
                              </td>
                              <td>{date(o.orderedAt)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <Empty>
                      No orders are stored yet. Orders remain separate from
                      eligible RFM purchases.
                    </Empty>
                  )}
                  <Pagination {...orders} onPage={setPage} />
                </section>
              )}
              {view === "recommendations" && recommendations && (
                <>
                  <div className="recommendation-intro">
                    <span className="intro-icon">
                      <Sparkles size={23} />
                    </span>
                    <div>
                      <h2>Good marketing starts with relevance.</h2>
                      <p>
                        These rule-based ideas use your actual segment
                        audiences. Review permissions, budget and context before
                        testing.
                      </p>
                    </div>
                    <SegmentSelect value={segment} onChange={setSegment} />
                  </div>
                  <div className="recommendations-grid">
                    {ideas.map((item) => (
                      <RecommendationCard
                        key={item.segment}
                        item={item}
                        onOpen={() => setSelectedIdea(item)}
                      />
                    ))}
                  </div>
                  <div className="review-note">
                    <ShieldCheck size={19} />
                    <span>
                      Human review required · No campaigns are sent · KPIs are
                      measurement suggestions, not achieved results
                    </span>
                  </div>
                </>
              )}
            </>
          )}
          <footer className="page-footer">
            <span>
              <span className="footer-brand">marketflow.</span> Thoughtful
              marketing starts here.
            </span>
            <button className="text-button" onClick={() => setShowGuide(true)}>
              About the data <CircleHelp size={14} />
            </button>
          </footer>
        </main>
      </div>
      <dialog
        ref={dialogRef}
        className="detail-dialog"
        aria-labelledby="dialog-title"
        onCancel={() => {
          setSelectedIdea(null);
          setShowGuide(false);
        }}
        onClick={(e) => {
          if (e.target === e.currentTarget) {
            setSelectedIdea(null);
            setShowGuide(false);
          }
        }}
      >
        <div className="dialog-top">
          <span className="dialog-icon">
            {showGuide ? <BookOpen size={22} /> : <Lightbulb size={22} />}
          </span>
          <button
            className="icon-button"
            aria-label="Close dialog"
            onClick={() => {
              setSelectedIdea(null);
              setShowGuide(false);
            }}
          >
            <X size={20} />
          </button>
        </div>
        <h2 id="dialog-title">{dialogTitle}</h2>
        {showGuide ? (
          <div className="guide-content">
            <p>
              MarketFlow is a local Java portfolio project for the fictional
              NovaShop store. Use synthetic records only.
            </p>
            <h3>How RFM works</h3>
            <p>
              <strong>Recency:</strong> days since the latest eligible purchase.{" "}
              <strong>Frequency:</strong> eligible purchase count.{" "}
              <strong>Monetary:</strong> purchase value in one selected
              currency.
            </p>
            <h3>What counts?</h3>
            <p>
              Only currently COMPLETED orders within the inclusive UTC
              reference-date window. Refunded, placed and cancelled orders are
              excluded. A missing recency or score means no eligible purchase.
            </p>
            <h3>Read the segments carefully</h3>
            <p>
              “New” means one recent purchase in this window, not necessarily a
              first lifetime purchase. “Inactive” does not prove churn.
              Thresholds are learning assumptions under rfm-v1.
            </p>
            <h3>Honest by design</h3>
            <p>
              Charts show the current selected report, without invented growth
              trends. The sample snapshot is fixed to 30 June 2026 / 365 days /
              PLN. Customer and order browsing require the Java API. Marketing
              ideas use campaign-v1 rules, with human review and no sending.
            </p>
            <div className="guide-policy">
              Local prototype · Session authentication · Not for public production
              deployment
            </div>
          </div>
        ) : (
          selectedIdea && (
            <div className="guide-content">
              <div className="idea-meta">
                <Badge segment={selectedIdea.segment} />
                <span>
                  {selectedIdea.audienceSize} eligible{" "}
                  {selectedIdea.audienceSize === 1 ? "customer" : "customers"}
                </span>
              </div>
              <h3>Objective</h3>
              <p>{selectedIdea.objective}</p>
              <h3>Suggested experiment</h3>
              <p>{selectedIdea.suggestedAction}</p>
              <h3>Why this audience?</h3>
              <p>{selectedIdea.rationale}</p>
              <div className="kpi-box">
                <span>Suggested measurement</span>
                <strong>{selectedIdea.primaryKpi}</strong>
                <small>
                  A KPI to track in a future experiment. No result is claimed.
                </small>
              </div>
              {selectedIdea.audienceSize === 0 && (
                <p className="zero-audience">
                  No customers currently match this audience. There is no
                  audience to contact.
                </p>
              )}
              <div className="guide-policy">
                <ShieldCheck size={17} />
                Review contact permission and budget. Nothing will be sent.
              </div>
            </div>
          )
        )}
      </dialog>
    </div>
  );
}
