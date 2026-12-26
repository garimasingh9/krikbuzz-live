ALTER TABLE predictions ADD COLUMN actual_runs INTEGER;
ALTER TABLE predictions ADD COLUMN actual_bucket VARCHAR(10);
ALTER TABLE predictions ADD COLUMN scored_at TIMESTAMP;
