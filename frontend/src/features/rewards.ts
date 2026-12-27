import type { Prediction } from "../Dashboard";

/** Only newly observed server-confirmed transitions can trigger a reward. */
export function newlySettled(previous: ReadonlyMap<number,string> | null, history: Prediction[], fanId: string, storage: Pick<Storage,"getItem"|"setItem">): Prediction | null {
  if (!previous) return null;
  for (const item of history) {
    const key=`kb-reward-${fanId}-${item.id}`;
    if (item.status === "SETTLED" && previous.get(item.id) === "OPEN" && storage.getItem(key) === null) {
      storage.setItem(key,"1"); return item;
    }
  }
  return null;
}
