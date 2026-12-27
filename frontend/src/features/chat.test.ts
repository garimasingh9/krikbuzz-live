import { describe, expect, it } from "vitest";
import { mergeMessages } from "./chat";

describe("chat history and live messages",()=>{
  it("merges a delayed history response with live messages without duplicates",()=>{
    const a={id:1,displayName:"Fan",text:"One",createdAt:"2026-01-01T00:00:01Z"};
    const b={id:2,displayName:"Fan",text:"Two",createdAt:"2026-01-01T00:00:02Z"};
    expect(mergeMessages([a],[a,b])).toEqual([a,b]);
  });
});
