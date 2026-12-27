import { describe,expect,it } from "vitest";
import { reconnectDelay } from "./reconnect";

describe("websocket reconnect backoff",()=>{
  it("backs off and caps the delay",()=>{
    expect(reconnectDelay(0,0.5)).toBe(1000);
    expect(reconnectDelay(3,0.5)).toBe(8000);
    expect(reconnectDelay(20,0.5)).toBe(30000);
  });
});
