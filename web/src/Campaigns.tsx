import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { request,mutate } from "./api";
import type { Campaign,CampaignStatus,CampaignResults,Page,Summary } from "./types";
import { SEGMENTS } from "./types";
import { money,segmentMeta } from "./format";
const pageSize=10;
export default function Campaigns({admin}:{admin:boolean}) {
  const [data,setData]=useState<Page<Campaign>|null>(null);
  const [selected,setSelected]=useState<Campaign|null>(null);
  const [audience,setAudience]=useState<Summary|null>(null);
  const [results,setResults]=useState<CampaignResults|null>(null);
  const [form,setForm]=useState<"new"|"edit"|null>(null);
  const [page,setPage]=useState(0);
  const [refresh,setRefresh]=useState(0);
  const [loading,setLoading]=useState(true);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState("");
  const [notice,setNotice]=useState("");
  useEffect(()=>{
    const c=new AbortController(); setLoading(true);setError("");setData(null);
    request<Page<Campaign>>(`campaigns?page=${page}&size=${pageSize}`,c.signal).then(setData)
      .catch(e=>{if(e.name!=="AbortError")setError(e.message);}).finally(()=>{if(!c.signal.aborted)setLoading(false);});
    return ()=>c.abort();
  },[page,refresh]);
  useEffect(()=>{
    setAudience(null);setResults(null);
    if(!selected)return;
    const c=new AbortController();
    Promise.all([request<Summary>(`campaigns/${selected.id}/audience`,c.signal),request<CampaignResults>(`campaigns/${selected.id}/results`,c.signal)])
      .then(([a,r])=>{setAudience(a);setResults(r);}).catch(e=>{if(e.name!=="AbortError")setError(e.message);});
    return ()=>c.abort();
  },[selected]);
  async function perform(action:()=>Promise<void>) {
    setBusy(true);setError("");setNotice("");
    try {await action();setRefresh(n=>n+1);}
    catch(e){setError(e instanceof Error?e.message:"The request failed.");}
    finally{setBusy(false);}
  }
  function save(e:FormEvent<HTMLFormElement>) {
    e.preventDefault();const fields=Object.fromEntries(new FormData(e.currentTarget));
    const editing=form==="edit"?selected:null;
    void perform(async()=>{
      const campaign=await mutate<Campaign>(editing?`campaigns/${editing.id}`:"campaigns",editing?"PUT":"POST",{
        ...fields,lookbackDays:Number(fields.lookbackDays),version:editing?.version??0,
      });
      setSelected(campaign);setForm(null);setPage(0);setNotice(editing?"Draft updated.":"Draft created.");
    });
  }
  function transition(status:CampaignStatus) {
    if(!selected)return;
    void perform(async()=>{
      setSelected(await mutate<Campaign>(`campaigns/${selected.id}/status`,"PUT",{status,version:selected.version}));
      setNotice("Planning status updated. No messages were sent.");
    });
  }
  function record(e:FormEvent<HTMLFormElement>) {
    e.preventDefault();if(!selected)return;
    const f=new FormData(e.currentTarget);
    const arm=(v:string)=>({exposed:Number(f.get(v+"-exposed")),conversions:Number(f.get(v+"-conversions")),newCustomers:Number(f.get(v+"-newCustomers")),spend:String(f.get(v+"-spend")),revenue:String(f.get(v+"-revenue"))});
    void perform(async()=>{
      await mutate(`campaigns/${selected.id}/results`,"PUT",{version:selected.version,a:arm("A"),b:arm("B")});
      setSelected(await request<Campaign>(`campaigns/${selected.id}`));setNotice("Manually entered results saved.");
    });
  }
  const editing=form==="edit"?selected:null;
  return <div className="campaign-workspace">
    <section className="panel"><div className="panel-heading"><div><h2>Campaigns</h2><p>Plan, review and compare your marketing experiments.</p></div>
      {admin&&<button className="button button-dark" disabled={busy} onClick={()=>{setForm("new");setError("");}}>New campaign</button>}
    </div>
    {loading?<p role="status">Loading campaigns…</p>:data?.content.length?<>
      <div className="table-scroll" tabIndex={0} aria-label="Campaign list"><table><thead><tr><th>Campaign</th><th>Audience</th><th>Status</th><th>Budget</th></tr></thead>
      <tbody>{data.content.map(c=><tr key={c.id}><td><button className="text-button" disabled={busy} onClick={()=>{setSelected(c);setForm(null);setError("");}}>{c.name}</button><small>{c.startDate} — {c.endDate}</small></td><td>{segmentMeta[c.segment].label}</td><td>{c.status}</td><td>{money(c.budget,c.currency)}</td></tr>)}</tbody></table></div>
      <div className="pagination"><span>{data.totalElements} campaigns · Page {page+1} of {Math.max(1,data.totalPages)}</span><div>
      <button className="button button-light" disabled={busy||page===0} onClick={()=>{setPage(page-1);setSelected(null);setForm(null);}}>Previous campaigns</button>
      <button className="button button-light" disabled={busy||page+1>=data.totalPages} onClick={()=>{setPage(page+1);setSelected(null);setForm(null);}}>Next campaigns</button></div></div>
    </>:!error?<p className="empty">No campaigns yet. Start with a draft.</p>:null}
    </section>
    {error&&<div className="form-error" role="alert"><p>{error}</p><button className="text-button" disabled={busy} onClick={()=>{setRefresh(n=>n+1);if(selected)void request<Campaign>(`campaigns/${selected.id}`).then(setSelected).catch(e=>setError(e.message));}}>Reload campaigns</button></div>}
    {notice&&<p className="notice" role="status">{notice}</p>}
    {form&&admin&&<section className="panel campaign-editor"><h2>{editing?"Edit draft":"New campaign draft"}</h2>
      <form key={editing?.id+":"+editing?.version} className="campaign-form" onSubmit={save}>
      <label>Name<input name="name" required maxLength={120} defaultValue={editing?.name}/></label>
      <label>Objective<input name="objective" required maxLength={1000} defaultValue={editing?.objective}/></label>
      <div className="form-grid">
      <label>Target segment<select name="segment" defaultValue={editing?.segment??"AT_RISK"}>{SEGMENTS.map(s=><option key={s} value={s}>{segmentMeta[s].label}</option>)}</select></label>
      <label>Channel<select name="channel" defaultValue={editing?.channel??"EMAIL"}><option>EMAIL</option><option>SMS</option><option>SOCIAL</option></select></label>
      <label>Budget<input name="budget" type="number" min="0" step="0.01" max="999999999999.99" required defaultValue={editing?.budget??"0.00"}/></label>
      <label>Currency<select name="currency" defaultValue={editing?.currency??"PLN"}><option>PLN</option><option>EUR</option><option>TRY</option></select></label>
      <label>Start date<input name="startDate" type="date" required defaultValue={editing?.startDate}/></label>
      <label>End date<input name="endDate" type="date" required defaultValue={editing?.endDate}/></label>
      <label>Audience reference date<input name="referenceDate" type="date" required defaultValue={editing?.referenceDate??"2026-06-30"}/></label>
      <label>Lookback days<input name="lookbackDays" type="number" min="1" max="3660" step="1" required defaultValue={editing?.lookbackDays??365}/></label>
      </div><div className="campaign-actions"><button className="button button-dark" disabled={busy}>Save draft</button><button className="button button-light" type="button" disabled={busy} onClick={()=>setForm(null)}>Close form</button></div>
      </form></section>}
    {selected&&!form&&<section className="panel campaign-detail" aria-labelledby="campaign-title">
      <div className="panel-heading"><div><h2 id="campaign-title">{selected.name}</h2><p>{selected.status} · {selected.channel} · {segmentMeta[selected.segment].label}</p></div>
      <button className="text-button" disabled={busy} onClick={()=>setSelected(null)}>Close details</button></div>
      <p>{selected.objective}</p>
      <dl className="campaign-facts"><div><dt>Planned budget</dt><dd>{money(selected.budget,selected.currency)}</dd></div><div><dt>Planned dates</dt><dd>{selected.startDate} — {selected.endDate}</dd></div>
      <div><dt>Audience preview now</dt><dd>{audience?.customerCount??"Loading…"}</dd></div><div><dt>Audience at activation</dt><dd>{selected.audienceCountAtActivation??"Not activated"}</dd></div></dl>
      <p className="panel-note">Audience: {selected.referenceDate} / {selected.lookbackDays} days / {selected.currency} · rfm-v1. Preview uses current records; activation stores a count, not a recipient list or consent.</p>
      {admin&&<div className="campaign-actions">
      {selected.status==="DRAFT"&&<><button className="button button-light" disabled={busy} onClick={()=>setForm("edit")}>Edit draft</button><button className="button button-dark" disabled={busy||!audience?.customerCount} onClick={()=>transition("ACTIVE")}>Mark active</button></>}
      {selected.status==="ACTIVE"&&<button className="button button-dark" disabled={busy} onClick={()=>transition("COMPLETED")}>Mark completed</button>}
      {(selected.status==="DRAFT"||selected.status==="ACTIVE")&&<button className="button button-light" disabled={busy} onClick={()=>transition("CANCELLED")}>Cancel campaign</button>}
      </div>}
      <h3>Recorded results</h3><p>Manually entered, unverified attribution. Use distinct people per arm. No random assignment, statistical significance or causal lift is calculated.</p>
      {results?.variants.length?<><div className="table-scroll" tabIndex={0} aria-label="Recorded campaign results"><table><thead><tr><th>Arm</th><th>Exposed</th><th>Conversions</th><th>New customers</th><th>Spend</th><th>Revenue</th><th>Conversion %</th><th>CAC</th><th>ROAS</th></tr></thead>
        <tbody>{results.variants.map(v=><tr key={v.variant}><td>{v.variant}</td><td>{v.exposed}</td><td>{v.conversions}</td><td>{v.newCustomers}</td><td>{money(v.spend,selected.currency)}</td><td>{money(v.revenue,selected.currency)}</td><td>{v.conversionRatePercent??"—"}</td><td>{v.cac===null?"—":money(v.cac,selected.currency)}</td><td>{v.roas??"—"}</td></tr>)}</tbody></table></div>
        <p>B − A conversion rate: {results.conversionRateDifferencePercentagePoints??"—"} percentage points. “—” means insufficient denominator.</p></>:<p>No results recorded.</p>}
      {admin&&selected.status==="COMPLETED"&&results&&<form key={selected.id+":"+selected.version} className="campaign-form" onSubmit={record}>
      <h3>Enter or correct A/B results</h3><p>For a single arm, leave B at zero. Currency is {selected.currency}; totals must fit the activation audience.</p>
      <div className="form-grid">{["A","B"].map(variant=><fieldset key={variant}><legend>Arm {variant}</legend>{(["exposed","conversions","newCustomers","spend","revenue"] as const).map(field=>{
        const row=results.variants.find(v=>v.variant===variant);const amount=field==="spend"||field==="revenue";
        return <label key={field}>{field==="newCustomers"?"New customers":field.charAt(0).toUpperCase()+field.slice(1)}<input name={`${variant}-${field}`} aria-label={`${variant} ${field}`} type="number" min="0" max={amount?"999999999999.99":"1000000000"} step={amount?"0.01":"1"} required defaultValue={row?.[field]??0}/></label>;
      })}</fieldset>)}</div><button className="button button-dark" disabled={busy}>Save results</button>
      </form>}
    </section>}
    <p className="review-note">Planning only · Status changes do not send messages · Budget is a plan, spend is a separate recorded amount.</p>
  </div>;
}
