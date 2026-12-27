import { describe, expect, it } from "vitest";
import { newlySettled } from "./rewards";
import type { Prediction } from "../Dashboard";

describe("settlement celebrations", () => {
  it("only celebrates a new confirmed transition once per fan and prediction", () => {
    const data=new Map<string,string>(); const storage={getItem:(k:string)=>data.get(k)??null,setItem:(k:string,v:string)=>{data.set(k,v);}};
    const item:Prediction={id:12,matchCycle:1,innings:1,over:2,bucket:"0-5",status:"SETTLED",actualRuns:4,points:10};
    expect(newlySettled(null,[item],"fan",storage)).toBeNull();
    expect(newlySettled(new Map([[12,"OPEN"]]),[item],"fan",storage)).toEqual(item);
    expect(newlySettled(new Map([[12,"OPEN"]]),[item],"fan",storage)).toBeNull();
    expect(newlySettled(new Map([[12,"SETTLED"]]),[item],"other",storage)).toBeNull();
  });
});
