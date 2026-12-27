export class ServerUnavailableError extends Error {
  constructor() { super("The match server is unavailable. It may be waking up; please try again."); }
}

/** Retry only a safe health GET; never replay authentication or other mutations. */
export async function waitForServer(base: string, signal: AbortSignal, options: { attempts?: number; delay?: number; timeout?: number } = {}): Promise<void> {
  const attempts=options.attempts ?? 8, initialDelay=options.delay ?? 1000, timeout=options.timeout ?? 6000;
  for(let index=0;index<attempts;index++) {
    if(signal.aborted) throw new DOMException("Cancelled", "AbortError");
    const request=new AbortController();
    const abort=()=>request.abort(); signal.addEventListener("abort",abort,{once:true});
    const deadline=setTimeout(()=>request.abort(),timeout);
    try {
      const response=await fetch(base+"/api/health",{signal:request.signal,cache:"no-store"});
      if(response.ok) {const body=await response.json();if(body.status==="ok")return;}
      else if(![502,503,504].includes(response.status))throw new ServerUnavailableError();
    } catch(error) {
      if(signal.aborted)throw new DOMException("Cancelled", "AbortError");
      if(error instanceof ServerUnavailableError)throw error;
    } finally {clearTimeout(deadline);signal.removeEventListener("abort",abort);}
    if(index+1<attempts) {
      const delay=Math.min(16000,initialDelay*2**index)*(0.8+Math.random()*0.4);
      await new Promise<void>((resolve,reject)=>{
        const abortDelay=()=>{clearTimeout(timer);reject(new DOMException("Cancelled", "AbortError"));};
        const timer=setTimeout(()=>{signal.removeEventListener("abort",abortDelay);resolve();},delay);
        signal.addEventListener("abort",abortDelay,{once:true});
        if(signal.aborted)abortDelay();
      });
    }
  }
  throw new ServerUnavailableError();
}
