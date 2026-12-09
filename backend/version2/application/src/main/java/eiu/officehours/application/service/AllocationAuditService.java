package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.AllocationEventQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.AllocationEventRepository;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import tools.jackson.databind.*;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class AllocationAuditService {
    private final DataAccess jdbc;
    private final ObjectMapper mapper;
    private final AllocationEngine engine;
    private final AllocationEventRepository events;
    private final eiu.officehours.application.validation.AllocationPolicyValidator validator;

    @Getter
    @AllArgsConstructor
    private static class History {
        Instant lastThis;
        Instant lastAny;
        int recent;
    }

    public List<AllocationCandidateInput> inputs(
            List<WaitlistEntry> queue,
            Map<UUID, ConflictService.Context> contexts,
            ConflictService conflicts,
            AllocationPolicy policy,
            Slot slot,
            Instant now) {
        List<UUID> ids = new ArrayList<>();
        for (WaitlistEntry entry : queue)
            if (entry.getStatus() == WaitlistStatus.WAITING) ids.add(entry.getStudent().getId());
        if (ids.isEmpty()) return List.of();
        int days = mapper.readTree(policy.getConfig()).path("windowDays").asInt(30);
        Instant cutoff = now.minus(Duration.ofDays(days));
        Map<String, Object> params =
                Map.of(
                        "ids",
                        ids,
                        "lecturer",
                        slot.getLecturer().getId(),
                        "now",
                        now,
                        "cutoff",
                        cutoff);
        DataAccess named = jdbc.named();
        // CẦN GIỮ: UNION loại owner đồng thời có trong participants, không đếm hai lần một buổi.
        Map<UUID, History> history = new HashMap<>();
        named.query(
                "AllocationAuditService.inputs.1",
                params,
                (DataAccess.Consumer)
                        row -> {
                            Instant lastThis = row.getInstant("last_this"),
                                    lastAny = row.getInstant("last_any");
                            history.put(
                                    row.getObject("student_id", UUID.class),
                                    new History(lastThis, lastAny, row.getInt("recent")));
                        });
        Map<UUID, Integer> held = new HashMap<>();
        named.query(
                "AllocationAuditService.inputs.2",
                params,
                (DataAccess.Consumer)
                        row ->
                                held.put(
                                        row.getObject("student_id", UUID.class),
                                        row.getInt("total")));
        List<AllocationCandidateInput> result = new ArrayList<>();
        for (WaitlistEntry entry : queue)
            if (entry.getStatus() == WaitlistStatus.WAITING) {
                User student = entry.getStudent();
                History previous =
                        history.getOrDefault(student.getId(), new History(null, null, 0));
                ConflictService.Context context = contexts.get(student.getId());
                boolean eligible =
                        context != null && conflicts.assess(slot, context).isRequestable();
                result.add(
                        new AllocationCandidateInput(
                                entry.getId(),
                                student.getId(),
                                student.getFullName(),
                                student.getEmail(),
                                entry.getRequestedAt(),
                                elapsed(previous.lastThis, now),
                                elapsed(previous.lastAny, now),
                                previous.recent + held.getOrDefault(student.getId(), 0),
                                eligible,
                                eligible ? null : "CURRENT_ELIGIBILITY"));
            }
        return result;
    }

    private Double elapsed(Instant previous, Instant now) {
        return previous == null ? null : (now.toEpochMilli() - previous.toEpochMilli()) / 86400000d;
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public UUID record(
            Slot slot,
            User actor,
            String trigger,
            AllocationPolicy policy,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs,
            List<AllocationCandidateScore> results,
            List<WaitlistEntry> queue,
            Long offerVersion) {
        UUID winner = engine.winner(results);
        UUID run =
                insertRun(
                        slot,
                        actor,
                        trigger,
                        policy,
                        seed,
                        now,
                        inputs,
                        results,
                        winner,
                        offerVersion,
                        winner == null ? "NO_ELIGIBLE" : "OFFERED");
        Map<UUID, WaitlistEntry> byId = new HashMap<>();
        for (WaitlistEntry row : queue) byId.put(row.getId(), row);
        Map<UUID, AllocationCandidateInput> snapshots = new HashMap<>();
        for (AllocationCandidateInput input : inputs)
            snapshots.put(input.getWaitlistEntryId(), input);
        for (AllocationCandidateScore result : results) {
            WaitlistEntry row = byId.get(result.getWaitlistEntryId());
            row.setPriorityScore(result.getComputedScore());
            events.save(
                    AllocationEvent.builder()
                            .waitlistEntry(row)
                            .policy(policy)
                            .computedScore(result.getComputedScore())
                            .decision(AllocationDecision.valueOf(result.getDecision()))
                            .randomSeed(seed)
                            .allocatedAt(now)
                            .runId(run)
                            .inputSnapshot(mapper.writeValueAsString(snapshots.get(row.getId())))
                            .reason(result.getReason())
                            .offerVersion(
                                    result.getDecision().equals("SELECTED") ? offerVersion : null)
                            .build());
        }
        return run;
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public UUID recordOverride(
            Slot slot, User actor, WaitlistEntry entry, String reason, Instant now) {
        Map<String, Object> input =
                Map.of(
                        "waitlistEntryId",
                        entry.getId(),
                        "studentId",
                        entry.getStudent().getId(),
                        "studentName",
                        entry.getStudent().getFullName(),
                        "studentEmail",
                        entry.getStudent().getEmail(),
                        "requestedAt",
                        entry.getRequestedAt(),
                        "overrideReason",
                        reason);
        UUID run =
                insertRun(
                        slot,
                        actor,
                        "ADMIN_OVERRIDE",
                        null,
                        null,
                        now,
                        List.of(input),
                        List.of(Map.of("waitlistEntryId", entry.getId(), "decision", "OVERRIDDEN")),
                        entry.getId(),
                        entry.getOfferVersion(),
                        "OVERRIDDEN");
        events.saveAndFlush(
                AllocationEvent.builder()
                        .waitlistEntry(entry)
                        .overriddenBy(actor)
                        .overrideReason(reason)
                        .decision(AllocationDecision.OVERRIDDEN)
                        .allocatedAt(now)
                        .runId(run)
                        .inputSnapshot(mapper.writeValueAsString(input))
                        .reason("ADMIN_OVERRIDE")
                        .offerVersion(entry.getOfferVersion())
                        .build());
        return run;
    }

    private UUID insertRun(
            Slot slot,
            User actor,
            String trigger,
            AllocationPolicy policy,
            Integer seed,
            Instant now,
            Object inputs,
            Object results,
            UUID winner,
            Long version,
            String outcome) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "AllocationAuditService.insertRun.1",
                id,
                slot.getId(),
                actor == null ? null : actor.getId(),
                trigger,
                policy == null ? null : policy.getId(),
                policy == null ? null : policy.getName(),
                policy == null ? null : policy.getVersion(),
                policy == null
                        ? null
                        : mapper.writeValueAsString(
                                validator.normalize(
                                        policy.getName(), mapper.readTree(policy.getConfig()))),
                AllocationEngine.VERSION,
                seed,
                now,
                mapper.writeValueAsString(
                        Map.of(
                                "slotId",
                                slot.getId(),
                                "lecturerId",
                                slot.getLecturer().getId(),
                                "lecturerName",
                                slot.getLecturer().getFullName(),
                                "startAt",
                                slot.getStartAt(),
                                "endAt",
                                slot.getEndAt(),
                                "capacity",
                                slot.getCapacity(),
                                "published",
                                slot.isPublished())),
                mapper.writeValueAsString(inputs),
                mapper.writeValueAsString(results),
                winner,
                version,
                outcome);
        return id;
    }

    public UUID offerRun(UUID entryId, long version) {
        List<UUID> ids =
                jdbc.query(
                        "AllocationAuditService.offerRun.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        entryId,
                        version);
        return ids.isEmpty() ? null : ids.get(0);
    }

    public boolean overrideRetry(UUID entryId, UUID actorId, String reason) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "AllocationAuditService.overrideRetry.1",
                        Boolean.class,
                        entryId,
                        actorId,
                        reason));
    }

    @UnitOfWork(readOnly = true)
    public AllocationRunResponse run(UUID id) {
        List<AllocationRunResponse> rows =
                jdbc.query(
                        "AllocationAuditService.run.1",
                        (row, index) ->
                                new AllocationRunResponse(
                                        row.getObject("id", UUID.class),
                                        row.getObject("slot_id", UUID.class),
                                        row.getObject("actor_id", UUID.class),
                                        row.getString("trigger_type"),
                                        row.getObject("policy_id", UUID.class),
                                        row.getString("policy_name"),
                                        (Long) row.getObject("policy_version"),
                                        json(row, "policy_config"),
                                        row.getString("engine_version"),
                                        (Integer) row.getObject("random_seed"),
                                        row.getInstant("allocated_at"),
                                        json(row, "slot_snapshot"),
                                        json(row, "candidate_snapshot"),
                                        json(row, "result_snapshot"),
                                        row.getObject("winner_entry_id", UUID.class),
                                        (Long) row.getObject("offer_version"),
                                        row.getString("outcome")),
                        id);
        if (rows.isEmpty()) throw new AppException(AllocationPolicyError.ALLOCATION_RUN_NOT_FOUND);
        return rows.get(0);
    }

    @UnitOfWork(readOnly = true)
    public AllocationReplayResponse replay(UUID id) {
        AllocationRunResponse run = run(id);
        if (!AllocationEngine.VERSION.equals(run.getEngineVersion()) || run.getPolicyName() == null)
            throw new AppException(AllocationPolicyError.ALLOCATION_REPLAY_UNSUPPORTED);
        List<AllocationCandidateInput> inputs = new ArrayList<>();
        for (JsonNode input : run.getCandidateSnapshot())
            inputs.add(mapper.treeToValue(input, AllocationCandidateInput.class));
        List<AllocationCandidateScore> results =
                engine.evaluate(
                        run.getPolicyName(),
                        run.getPolicyConfig(),
                        run.getRandomSeed(),
                        run.getAllocatedAt(),
                        inputs);
        boolean matches =
                Objects.equals(run.getWinnerEntryId(), engine.winner(results))
                        && results.size() == run.getResultSnapshot().size();
        for (int i = 0; i < results.size() && matches; i++) {
            AllocationCandidateScore result = results.get(i);
            JsonNode stored = run.getResultSnapshot().get(i);
            matches =
                    result.getWaitlistEntryId()
                                    .toString()
                                    .equals(stored.path("waitlistEntryId").asString())
                            && result.getDecision().equals(stored.path("decision").asString())
                            && Objects.equals(
                                    result.getReason(), stored.path("reason").asString(null))
                            && result.getComputedScore()
                                            .compareTo(stored.path("computedScore").decimalValue())
                                    == 0
                            && Double.compare(
                                            result.getRawScore(),
                                            stored.path("rawScore").asDouble())
                                    == 0;
        }
        return new AllocationReplayResponse(
                id, matches, run.getWinnerEntryId(), engine.winner(results), results);
    }

    private JsonNode json(Row row, String column) {
        String value = row.getString(column);
        return value == null ? null : mapper.readTree(value);
    }

    @UnitOfWork(readOnly = true, isolation = UnitOfWork.Isolation.REPEATABLE_READ)
    public PageResponse<AllocationEventResponse> list(AllocationEventQuery query) {
        if ((query.getFrom() == null) != (query.getTo() == null)
                || (query.getFrom() != null
                        && (query.getTo().isBefore(query.getFrom())
                                || Duration.between(query.getFrom(), query.getTo())
                                                .compareTo(Duration.ofDays(366))
                                        > 0)))
            throw new AppException(AllocationPolicyError.INVALID_ALLOCATION_QUERY);
        Map<String, Object> params = new HashMap<>();
        params.put("slot", query.getSlotId());
        params.put("policy", query.getPolicyId());
        params.put("decision", query.getDecision() == null ? null : query.getDecision().name());
        params.put("from", query.getFrom());
        params.put("to", query.getTo());
        Long total =
                jdbc.named().queryForObject("AllocationAuditService.list.1", params, Long.class);
        params.put("size", query.getSize());
        params.put("offset", (long) query.getPage() * query.getSize());
        List<AllocationEventResponse> rows =
                jdbc.named()
                        .query("AllocationAuditService.list.2", params, (row, index) -> event(row));
        return new PageResponse<>(
                rows,
                total,
                (int) ((total + query.getSize() - 1) / query.getSize()),
                query.getPage(),
                query.getSize());
    }

    @UnitOfWork(readOnly = true)
    public AllocationEventResponse detail(UUID id) {
        List<AllocationEventResponse> rows =
                jdbc.query("AllocationAuditService.detail.1", (row, index) -> event(row), id);
        if (rows.isEmpty()) throw new AppException(AllocationEventError.ALLOCATION_EVENT_NOT_FOUND);
        return rows.get(0);
    }

    private AllocationEventResponse event(Row row) {
        JsonNode input = json(row, "input_snapshot");
        String student =
                input == null
                        ? row.getString("current_student")
                        : input.path("studentName").asString(row.getString("current_student"));
        JsonNode slot = json(row, "slot_snapshot");
        String label =
                slot == null
                        ? row.getInstant("start_at") + " – " + row.getInstant("end_at")
                        : slot.path("startAt").asString() + " – " + slot.path("endAt").asString();
        return new AllocationEventResponse(
                row.getObject("id", UUID.class),
                row.getObject("run_id", UUID.class),
                row.getObject("slot_id", UUID.class),
                label,
                student,
                row.getObject("student_id", UUID.class),
                row.getString("decision"),
                row.getObject("policy_id", UUID.class),
                row.getString("snapshot_policy") == null
                        ? row.getString("current_policy")
                        : row.getString("snapshot_policy"),
                row.getBigDecimal("computed_score"),
                (Integer) row.getObject("random_seed"),
                row.getInstant("allocated_at"),
                row.getObject("overridden_by", UUID.class),
                row.getString("admin_name"),
                row.getString("override_reason"),
                row.getString("reason"),
                (Long) row.getObject("offer_version"),
                input);
    }
}
