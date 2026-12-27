import type { ChatMessage } from "../Dashboard";

export function mergeMessages(first:ChatMessage[], second:ChatMessage[]):ChatMessage[] {
  const byId=new Map<number,ChatMessage>();
  for(const message of [...first,...second])byId.set(message.id,message);
  return [...byId.values()].sort((a,b)=>a.createdAt.localeCompare(b.createdAt)||a.id-b.id).slice(-50);
}
