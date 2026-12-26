ALTER TABLE balls ADD COLUMN score_runs INTEGER;
ALTER TABLE balls ADD COLUMN score_wickets INTEGER;
ALTER TABLE balls ADD COLUMN score_legal_balls INTEGER;

WITH snapshots AS (
 SELECT id,
   SUM(runs) OVER w AS total_runs,
   SUM(CASE WHEN is_wicket THEN 1 ELSE 0 END) OVER w AS wickets,
   SUM(CASE WHEN is_legal THEN 1 ELSE 0 END) OVER w AS legal_balls
 FROM balls
 WINDOW w AS (PARTITION BY match_id, match_cycle, innings ORDER BY seq ROWS UNBOUNDED PRECEDING)
)
UPDATE balls b SET score_runs=s.total_runs, score_wickets=s.wickets, score_legal_balls=s.legal_balls
FROM snapshots s WHERE b.id=s.id;
