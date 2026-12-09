-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TYPE waitlist_status AS ENUM ('WAITING', 'OFFERED', 'EXPIRED', 'FULFILLED', 'CANCELLED');

CREATE TABLE waitlist_entries (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE CASCADE,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    requested_at    timestamptz NOT NULL DEFAULT now(),
    priority_score  numeric(10,4),          -- last-computed score for this entry, written whenever allocation runs against it (see note below)
    status          waitlist_status NOT NULL DEFAULT 'WAITING',
    offered_at      timestamptz,
    offer_expires_at timestamptz,
    UNIQUE (slot_id, student_id)             -- a student can only queue once per slot
);

CREATE INDEX idx_waitlist_slot_status ON waitlist_entries (slot_id, status);
CREATE INDEX idx_waitlist_student ON waitlist_entries (student_id, status);

CREATE TABLE allocation_policies (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        varchar(30) NOT NULL UNIQUE CHECK (name IN ('FCFS', 'NEED', 'ROUND_ROBIN', 'HYBRID')),
    config      jsonb NOT NULL DEFAULT '{}', -- HYBRID: {"needWeight":0.5,"waitTimeWeight":0.3,"fairnessWeight":0.2} (matches the FE's getMockAllocationPolicies()/admin allocation page field names — NOT "waitWeight"/"randomWeight", an earlier naming this doc used that the FE didn't follow)
    is_active   boolean NOT NULL DEFAULT false
);

CREATE UNIQUE INDEX uq_allocation_policies_one_active ON allocation_policies (is_active) WHERE is_active = true;

CREATE TYPE allocation_decision AS ENUM ('SELECTED', 'SKIPPED', 'OVERRIDDEN');

CREATE TABLE allocation_events (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    waitlist_entry_id   uuid NOT NULL REFERENCES waitlist_entries (id) ON DELETE CASCADE,
    policy_id           uuid REFERENCES allocation_policies (id),   -- NULL when decision = OVERRIDDEN (no policy ran)
    computed_score      numeric(10,4),                                -- NULL when decision = OVERRIDDEN
    decision            allocation_decision NOT NULL,
    random_seed         int,                                          -- NULL when decision = OVERRIDDEN. One seed per allocation RUN (i.e. per slot free-up event), shared by every SELECTED/SKIPPED row that run produces — not a fresh seed per candidate. This is what makes a run replayable: re-running allocate(slot, sameCandidates, config, seed) must reproduce the same winner. Distinct from experiments.seed/synthetic_demand_runs.seed (§4.4), which seed an entire synthetic demand stream, not a single allocation decision.
    overridden_by        uuid REFERENCES users (id),                -- admin who issued the override; set only when decision = OVERRIDDEN
    override_reason       varchar(255),                                -- set only when decision = OVERRIDDEN
    allocated_at        timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT chk_allocation_event_policy_fields CHECK (
        (decision <> 'OVERRIDDEN' AND policy_id IS NOT NULL AND computed_score IS NOT NULL AND random_seed IS NOT NULL
            AND overridden_by IS NULL AND override_reason IS NULL)
        OR
        (decision = 'OVERRIDDEN' AND overridden_by IS NOT NULL AND override_reason IS NOT NULL
            AND policy_id IS NULL AND computed_score IS NULL AND random_seed IS NULL)
    )
);

CREATE INDEX idx_allocation_events_waitlist ON allocation_events (waitlist_entry_id);
CREATE INDEX idx_allocation_events_policy_date ON allocation_events (policy_id, allocated_at);
CREATE INDEX idx_allocation_events_overridden ON allocation_events (overridden_by) WHERE decision = 'OVERRIDDEN';
