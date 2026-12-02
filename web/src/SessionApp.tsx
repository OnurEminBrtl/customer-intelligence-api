import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import App from "./App";
import { request, mutate } from "./api";
export interface SessionUser { username: string; roles: string[] }
export default function SessionApp() {
  const [user,setUser]=useState<SessionUser|null>(null);
  const [checking,setChecking]=useState(true);
  const [sample,setSample]=useState(false);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState("");
  useEffect(()=>{
    const controller=new AbortController();
    request<SessionUser>("auth/me",controller.signal).then(setUser).catch(e=>{
      if(e.name!=="AbortError") setError(e.message);
    }).finally(()=>{if(!controller.signal.aborted)setChecking(false);});
    const expired=()=>{setUser(null);setError("Your session ended. Sign in again.");};
    window.addEventListener("session-expired",expired);
    return ()=>{controller.abort();window.removeEventListener("session-expired",expired);};
  },[]);
  async function login(e:FormEvent<HTMLFormElement>) {
    e.preventDefault(); const form=e.currentTarget; setBusy(true);setError("");
    const data=new FormData(form);
    try {
      await mutate("auth/login","POST",new URLSearchParams({username:String(data.get("username")),password:String(data.get("password"))}));
      form.reset();setUser(await request<SessionUser>("auth/me"));
    } catch(e){setError(e instanceof Error?e.message:"Sign-in failed.");}
    finally{setBusy(false);}
  }
  async function logout() {
    setBusy(true);setError("");
    try{await mutate("auth/logout","POST");setUser(null);setSample(false);}
    catch(e){setError(e instanceof Error?e.message:"Sign-out failed.");}
    finally{setBusy(false);}
  }
  if(checking)return <main className="login-shell"><p role="status">Connecting to your workspace…</p></main>;
  if(user||sample)return <>
    <div className="session-bar"><span>{sample?"Fixed synthetic snapshot":`${user?.username} · ${user?.roles.join(", ")}`}</span>
      <button className="text-button" disabled={busy} onClick={()=>sample?setSample(false):void logout()}>{sample?"Back to sign in":"Sign out"}</button>
      {error&&<span role="alert">{error}</span>}
    </div>
    <App key={sample?"sample":user?.username} user={user} initialDemo={sample} />
  </>;
  return <main className="login-shell"><section className="panel login-panel">
    <div className="page-kicker">marketflow.</div><h1>Sign in to your workspace.</h1>
    <p>Customer intelligence and campaign planning for NovaShop.</p>
    <form className="campaign-form" onSubmit={login}>
      <label>Username<input name="username" autoComplete="username" required maxLength={100}/></label>
      <label>Password<input name="password" type="password" autoComplete="current-password" required maxLength={72}/></label>
      <button className="button button-dark" disabled={busy}>Sign in</button>
    </form>
    {error&&<p className="form-error" role="alert">{error}</p>}
    <button className="text-button" onClick={()=>{setSample(true);setError("");}}>Explore sample report</button>
    <p className="panel-note">Local learning workspace · Use synthetic data.</p>
  </section></main>;
}
