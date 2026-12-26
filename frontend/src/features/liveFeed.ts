export function applyCommentary<T extends {seq: number; commentary: string; commentarySource?: string}>(
  balls: T[], update: {seq: number; commentary: string; source?: string},
): T[] {
  return balls.map(ball => ball.seq === update.seq
    ? {...ball, commentary: update.commentary, commentarySource: update.source}
    : ball);
}
