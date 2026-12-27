/** Bounded exponential reconnect delay with jitter, in milliseconds. */
export function reconnectDelay(attempt:number,random=Math.random()):number {
  return Math.round(Math.min(30000,1000*2**Math.min(attempt,5))*(0.8+0.4*random));
}
