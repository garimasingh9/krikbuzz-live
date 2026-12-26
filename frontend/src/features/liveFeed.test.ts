import {describe, expect, it} from "vitest";
import {applyCommentary} from "./liveFeed";

describe("commentary updates", () => {
  it("updates only the matching ball without adding a duplicate", () => {
    const balls = [{seq: 1, commentary: "fallback"}, {seq: 2, commentary: "two"}];
    const updated = applyCommentary(balls, {seq: 1, commentary: "One run.", source: "gemini"});
    expect(updated).toHaveLength(2);
    expect(updated[0]).toMatchObject({seq: 1, commentary: "One run.", commentarySource: "gemini"});
    expect(updated[1]).toEqual(balls[1]);
    expect(balls[0].commentary).toBe("fallback");
  });
  it("does not add an entry for an unknown sequence", () => {
    expect(applyCommentary([{seq: 1, commentary: "one"}], {seq: 9, commentary: "unknown"})).toEqual([{seq: 1, commentary: "one"}]);
  });
});
