ALTER TABLE allocation_policies ADD COLUMN version bigint NOT NULL DEFAULT 1;
INSERT INTO allocation_policies(name,config,is_active) VALUES
 ('FCFS','{}',false),('NEED','{"needWeight":1,"waitTimeWeight":0}',false),
 ('ROUND_ROBIN','{"maxPerWindow":1,"windowDays":30}',false),
 ('HYBRID','{"needWeight":0.5,"waitTimeWeight":0.3,"fairnessWeight":0.2}',false)
ON CONFLICT(name) DO NOTHING;
UPDATE allocation_policies SET is_active=true WHERE name='FCFS'
 AND NOT EXISTS(SELECT 1 FROM allocation_policies WHERE is_active=true);

CREATE TABLE allocation_runs (
 id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
 slot_id uuid NOT NULL REFERENCES slots(id) ON DELETE CASCADE,
 actor_id uuid,
 trigger_type varchar(30) NOT NULL,
 policy_id uuid REFERENCES allocation_policies(id),
 policy_name varchar(30), policy_version bigint, policy_config jsonb,
 engine_version varchar(30) NOT NULL,
 random_seed integer, allocated_at timestamptz NOT NULL,
 slot_snapshot jsonb NOT NULL, candidate_snapshot jsonb NOT NULL, result_snapshot jsonb NOT NULL,
 winner_entry_id uuid, offer_version bigint,
 outcome varchar(30) NOT NULL CHECK(outcome IN ('OFFERED','NO_ELIGIBLE','OVERRIDDEN')),
 CHECK((outcome='OVERRIDDEN' AND policy_id IS NULL AND policy_name IS NULL AND policy_config IS NULL AND random_seed IS NULL)
    OR (outcome<>'OVERRIDDEN' AND policy_id IS NOT NULL AND policy_name IS NOT NULL AND policy_config IS NOT NULL AND random_seed IS NOT NULL))
);
CREATE INDEX idx_allocation_runs_slot_date ON allocation_runs(slot_id,allocated_at DESC,id);
ALTER TABLE allocation_events ADD COLUMN run_id uuid REFERENCES allocation_runs(id) ON DELETE CASCADE;
ALTER TABLE allocation_events ADD COLUMN input_snapshot jsonb;
ALTER TABLE allocation_events ADD COLUMN reason varchar(100);
ALTER TABLE allocation_events ADD COLUMN offer_version bigint;
CREATE UNIQUE INDEX uq_allocation_run_candidate ON allocation_events(run_id,waitlist_entry_id) WHERE run_id IS NOT NULL;
CREATE INDEX idx_allocation_events_run ON allocation_events(run_id);

-- Snapshots are append-only. Parent deletion follows the existing lifecycle retention rules.
CREATE FUNCTION protect_allocation_snapshot() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 RAISE EXCEPTION 'Allocation snapshots are immutable';
END;
$$;
CREATE TRIGGER trg_allocation_run_snapshot BEFORE UPDATE ON allocation_runs
FOR EACH ROW EXECUTE FUNCTION protect_allocation_snapshot();
CREATE TRIGGER trg_allocation_event_snapshot BEFORE UPDATE ON allocation_events
FOR EACH ROW WHEN (OLD.run_id IS NOT NULL) EXECUTE FUNCTION protect_allocation_snapshot();
