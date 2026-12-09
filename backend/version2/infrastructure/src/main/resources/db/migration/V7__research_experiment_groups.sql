-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TABLE synthetic_demand_runs (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    seed                int NOT NULL,
    popularity_skew     numeric(5,2),
    arrival_pattern     varchar(30),          -- e.g. 'POISSON', 'BURST_BEFORE_DEADLINE'
    num_students        int NOT NULL,
    num_lecturers       int NOT NULL,
    generated_at        timestamptz NOT NULL DEFAULT now(),
    dataset             jsonb NOT NULL         -- generated demand stream, or a pointer/URI to an external blob if large
);

CREATE TABLE experiment_groups (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    demand_run_id       uuid NOT NULL REFERENCES synthetic_demand_runs (id),
    seed                int NOT NULL,
    run_at              timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE experiments (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    experiment_group_id uuid NOT NULL REFERENCES experiment_groups (id) ON DELETE CASCADE,
    policy_id           uuid NOT NULL REFERENCES allocation_policies (id),
    policy_order        smallint NOT NULL CHECK (policy_order BETWEEN 0 AND 3),
    gini_slots_per_student      numeric(6,4),
    gini_lecturer_access        numeric(6,4),
    max_min_ratio               numeric(10,4),
    pct_students_with_slot      numeric(5,2),        -- % of the candidate population that won >= 1 slot — plan.md §11.3's 4th fairness metric ("% of students who got >= 1 slot"), missing from earlier drafts of this table
    slot_utilization_pct        numeric(5,2),
    avg_time_to_fill_seconds    int,
    offer_rejection_rate_pct    numeric(5,2),
    avg_wait_time_seconds       int,
    wait_time_variance          numeric(14,4),
    UNIQUE (experiment_group_id, policy_id),
    UNIQUE (experiment_group_id, policy_order)
);

CREATE INDEX idx_experiments_policy ON experiments (policy_id);
