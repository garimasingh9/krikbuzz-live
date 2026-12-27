// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from "vitest";
import { waitForServer } from "./serverAvailability";

afterEach(()=>vi.unstubAllGlobals());
describe("server availability",()=>{
  it("retries temporary gateway failures using only health GET requests",async()=>{
    const fetcher=vi.fn().mockResolvedValueOnce({ok:false,status:502}).mockResolvedValueOnce({ok:true,status:200,json:async()=>({status:"ok"})});vi.stubGlobal("fetch",fetcher);
    await waitForServer("https://example.test",new AbortController().signal,{attempts:2,delay:0});
    expect(fetcher).toHaveBeenCalledTimes(2);
    expect(fetcher.mock.calls.every(([url,options])=>url==="https://example.test/api/health" && !options.method)).toBe(true);
  });
  it("stops after bounded network failures",async()=>{
    const fetcher=vi.fn().mockRejectedValue(new TypeError("offline"));vi.stubGlobal("fetch",fetcher);
    await expect(waitForServer("",new AbortController().signal,{attempts:2,delay:0})).rejects.toThrow("unavailable");
    expect(fetcher).toHaveBeenCalledTimes(2);
  });
  it("can be cancelled before making a request",async()=>{
    const fetcher=vi.fn();vi.stubGlobal("fetch",fetcher);const controller=new AbortController();controller.abort();
    await expect(waitForServer("",controller.signal)).rejects.toMatchObject({name:"AbortError"});expect(fetcher).not.toHaveBeenCalled();
  });
});
