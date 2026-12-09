ALTER TABLE synthetic_demand_runs ADD COLUMN dataset_hash varchar(64);
ALTER TABLE synthetic_demand_runs ADD COLUMN model_version varchar(40) NOT NULL DEFAULT 'legacy';
ALTER TABLE synthetic_demand_runs ADD COLUMN event_count integer NOT NULL DEFAULT 0;
ALTER TABLE synthetic_demand_runs ADD COLUMN candidate_count integer NOT NULL DEFAULT 0;
ALTER TABLE experiment_groups ADD COLUMN policy_snapshots jsonb NOT NULL DEFAULT '[]';
ALTER TABLE experiment_groups ADD COLUMN engine_version varchar(40) NOT NULL DEFAULT 'legacy';
ALTER TABLE experiment_groups ADD COLUMN metrics_definition jsonb NOT NULL DEFAULT '{}';
ALTER TABLE experiments ADD COLUMN result_snapshot jsonb NOT NULL DEFAULT '{}';
ALTER TABLE experiments ALTER COLUMN wait_time_variance TYPE numeric(24,4);
CREATE INDEX idx_synthetic_demand_generated ON synthetic_demand_runs(generated_at DESC,id);
CREATE INDEX idx_experiment_groups_run ON experiment_groups(run_at DESC,id);
CREATE FUNCTION protect_research_snapshot() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'Research snapshots are immutable'; END;
$$;
CREATE TRIGGER trg_synthetic_snapshot BEFORE UPDATE ON synthetic_demand_runs
FOR EACH ROW EXECUTE FUNCTION protect_research_snapshot();
CREATE TRIGGER trg_experiment_group_snapshot BEFORE UPDATE ON experiment_groups
FOR EACH ROW EXECUTE FUNCTION protect_research_snapshot();
CREATE TRIGGER trg_experiment_result_snapshot BEFORE UPDATE ON experiments
FOR EACH ROW EXECUTE FUNCTION protect_research_snapshot();
