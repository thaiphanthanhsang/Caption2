package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.validation.AllocationPolicyValidator;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.*;

import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class ResearchService {
    public static final String VERSION =
            ResearchSimulationService.VERSION + "|" + AllocationEngine.VERSION;
    private final ResearchSimulationService simulation;
    private final AllocationPolicyValidator validator;
    private final SyntheticDemandRunRepository demandRuns;
    private final ExperimentGroupRepository groups;
    private final ExperimentRepository experiments;
    private final AllocationPolicyRepository policies;
    private final CurrentUserService currentUsers;
    private final DataAccess jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    private User lockAdmin(AccessIdentity jwt) {
        jdbc.execute("ResearchService.lockAdmin.1");
        User actor = currentUsers.lock(jwt);
        if (actor.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
        return actor;
    }

    @UnitOfWork
    public SyntheticDemandResponse generate(AccessIdentity jwt, SyntheticDemandRequest request) {
        lockAdmin(jwt);
        SyntheticDataset dataset = simulation.generate(request);
        String json = mapper.writeValueAsString(dataset);
        int count = 0;
        for (SyntheticSlot slot : dataset.getSlots()) count += slot.getCandidates().size();
        SyntheticDemandRun run =
                demandRuns.saveAndFlush(
                        SyntheticDemandRun.builder()
                                .seed(request.getSeed().asInt())
                                .popularitySkew(request.getPopularitySkew())
                                .arrivalPattern(request.getArrivalPattern())
                                .numStudents(dataset.getNumStudents())
                                .numLecturers(dataset.getNumLecturers())
                                .generatedAt(clock.instant())
                                .dataset(json)
                                .datasetHash(hash(json))
                                .modelVersion(ResearchSimulationService.VERSION)
                                .eventCount(dataset.getSlots().size())
                                .candidateCount(count)
                                .build());
        return new SyntheticDemandResponse(
                run.getId(),
                run.getSeed(),
                run.getPopularitySkew(),
                run.getArrivalPattern(),
                run.getNumStudents(),
                run.getNumLecturers(),
                run.getGeneratedAt(),
                run.getDatasetHash(),
                run.getModelVersion(),
                run.getEventCount(),
                run.getCandidateCount());
    }

    @UnitOfWork(readOnly = true, isolation = UnitOfWork.Isolation.REPEATABLE_READ)
    public PageResponse<SyntheticDemandResponse> listDemand(ResearchPageQuery query) {
        long total = jdbc.queryForObject("ResearchService.listDemand.1", Long.class);
        List<SyntheticDemandResponse> rows =
                jdbc.query(
                        "ResearchService.listDemand.2",
                        (row, index) ->
                                new SyntheticDemandResponse(
                                        row.getObject("id", UUID.class),
                                        row.getInt("seed"),
                                        row.getBigDecimal("popularity_skew"),
                                        row.getString("arrival_pattern"),
                                        row.getInt("num_students"),
                                        row.getInt("num_lecturers"),
                                        row.getInstant("generated_at"),
                                        row.getString("dataset_hash"),
                                        row.getString("model_version"),
                                        row.getInt("event_count"),
                                        row.getInt("candidate_count")),
                        query.getSize(),
                        (long) query.getPage() * query.getSize());
        return new PageResponse<>(
                rows,
                total,
                (int) ((total + query.getSize() - 1) / query.getSize()),
                query.getPage(),
                query.getSize());
    }

    @UnitOfWork(readOnly = true)
    public SyntheticDataset dataset(UUID id) {
        SyntheticDemandRun run =
                demandRuns
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                SyntheticDemandError.SYNTHETIC_DEMAND_NOT_FOUND));
        if (!ResearchSimulationService.VERSION.equals(run.getModelVersion()))
            throw new AppException(ExperimentError.EXPERIMENT_SNAPSHOT_UNSUPPORTED);
        SyntheticDataset dataset = mapper.readValue(run.getDataset(), SyntheticDataset.class);
        // CẦN GIỮ: hash canonical POJO, không hash raw JSONB text vì PostgreSQL đổi whitespace/key
        // order.
        if (!hash(mapper.writeValueAsString(dataset)).equals(run.getDatasetHash()))
            throw new AppException(ExperimentError.EXPERIMENT_SNAPSHOT_UNSUPPORTED);
        return dataset;
    }

    @UnitOfWork
    public ExperimentResponse create(AccessIdentity jwt, ExperimentCreateRequest request) {
        lockAdmin(jwt);
        jdbc.execute("ResearchService.create.1");
        SyntheticDemandRun demand =
                demandRuns
                        .findById(request.getDemandRunId())
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                SyntheticDemandError.SYNTHETIC_DEMAND_NOT_FOUND));
        SyntheticDataset dataset = dataset(demand.getId());
        if ((long) dataset.getNumStudents()
                        * dataset.getNumLecturers()
                        * 8
                        * request.getPolicyNames().size()
                > 200000) throw new AppException(SyntheticDemandError.RESEARCH_WORK_LIMIT);
        Map<String, AllocationPolicy> byName = new HashMap<>();
        for (AllocationPolicy policy : policies.findAllByOrderByNameAsc())
            byName.put(policy.getName(), policy);
        List<Map<String, Object>> snapshots = new ArrayList<>();
        List<ResearchSimulationResult> results = new ArrayList<>();
        for (String name : request.getPolicyNames()) {
            AllocationPolicy policy = byName.get(name);
            if (policy == null)
                throw new AppException(AllocationPolicyError.ALLOCATION_POLICY_NOT_FOUND);
            JsonNode config = validator.normalize(name, mapper.readTree(policy.getConfig()));
            snapshots.add(
                    Map.of(
                            "id",
                            policy.getId(),
                            "name",
                            name,
                            "version",
                            policy.getVersion(),
                            "config",
                            config));
            results.add(simulation.simulate(dataset, name, config, request.getSeed().asInt()));
        }
        String definition =
                mapper.writeValueAsString(
                        Map.of(
                                "population",
                                "All configured students including zero access",
                                "access",
                                "Accepted synthetic appointments; simulated completed history only"
                                        + " after meeting end",
                                "utilization",
                                "Filled events / configured slot events",
                                "rejection",
                                "Declined or expired offers / all offers",
                                "wait",
                                "Accepted responseAt - requestedAt, seconds",
                                "timeToFill",
                                "Accepted responseAt - freedAt, seconds",
                                "variance",
                                "Population variance of accepted waits, seconds squared",
                                "overrides",
                                "Excluded; research contains no administrative assignments",
                                "datasetHash",
                                demand.getDatasetHash()));
        ExperimentGroup group =
                groups.saveAndFlush(
                        ExperimentGroup.builder()
                                .demandRun(demand)
                                .seed(request.getSeed().asInt())
                                .runAt(clock.instant())
                                .policySnapshots(mapper.writeValueAsString(snapshots))
                                .engineVersion(VERSION)
                                .metricsDefinition(definition)
                                .build());
        List<Experiment> children = new ArrayList<>();
        for (int index = 0; index < results.size(); index++) {
            ResearchSimulationResult result = results.get(index);
            ResearchMetricsResponse metric = result.getMetrics();
            children.add(
                    Experiment.builder()
                            .experimentGroup(group)
                            .policy(byName.get(metric.getPolicyName()))
                            .policyOrder((short) index)
                            .giniSlotsPerStudent(decimal(metric.getGiniSlotsPerStudent(), 4))
                            .giniLecturerAccess(decimal(metric.getGiniLecturerAccess(), 4))
                            .maxMinRatio(decimal(metric.getMaxMinRatio(), 4))
                            .pctStudentsWithSlot(decimal(metric.getPctStudentsWithSlot(), 2))
                            .slotUtilizationPct(decimal(metric.getSlotUtilizationPct(), 2))
                            .avgTimeToFillSeconds(metric.getAvgTimeToFillSeconds())
                            .offerRejectionRatePct(decimal(metric.getOfferRejectionRatePct(), 2))
                            .avgWaitTimeSeconds(metric.getAvgWaitTimeSeconds())
                            .waitTimeVariance(decimal(metric.getWaitTimeVariance(), 4))
                            .resultSnapshot(mapper.writeValueAsString(result))
                            .build());
        }
        experiments.saveAllAndFlush(children);
        return detail(group.getId());
    }

    private BigDecimal decimal(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }

    private String hash(String value) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @UnitOfWork(readOnly = true, isolation = UnitOfWork.Isolation.REPEATABLE_READ)
    public PageResponse<ExperimentResponse> list(ResearchPageQuery query) {
        long total = jdbc.queryForObject("ResearchService.list.1", Long.class);
        List<UUID> ids =
                jdbc.query(
                        "ResearchService.list.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        query.getSize(),
                        (long) query.getPage() * query.getSize());
        List<ExperimentResponse> rows = readGroups(ids);
        Map<UUID, ExperimentResponse> byId = new HashMap<>();
        for (ExperimentResponse row : rows) byId.put(row.getId(), row);
        List<ExperimentResponse> ordered = new ArrayList<>();
        for (UUID id : ids) ordered.add(byId.get(id));
        return new PageResponse<>(
                ordered,
                total,
                (int) ((total + query.getSize() - 1) / query.getSize()),
                query.getPage(),
                query.getSize());
    }

    @UnitOfWork(readOnly = true)
    public ExperimentResponse detail(UUID id) {
        List<ExperimentResponse> rows = readGroups(List.of(id));
        if (rows.isEmpty()) throw new AppException(ExperimentError.EXPERIMENT_NOT_FOUND);
        return rows.get(0);
    }

    private List<ExperimentResponse> readGroups(List<UUID> ids) {
        if (ids.isEmpty()) return List.of();
        DataAccess named = jdbc.named();
        Map<String, Object> params = Map.of("ids", ids);
        Map<UUID, List<ExperimentPolicyResponse>> results = new HashMap<>();
        Map<UUID, JsonNode> snapshots = new HashMap<>();
        List<ExperimentResponse> groups =
                named.query(
                        "ResearchService.readGroups.1",
                        params,
                        (row, index) -> {
                            UUID id = row.getObject("id", UUID.class);
                            JsonNode snapshot = mapper.readTree(row.getString("snapshots"));
                            snapshots.put(id, snapshot);
                            List<String> names = new ArrayList<>();
                            for (JsonNode policy : snapshot)
                                names.add(policy.path("name").asString());
                            List<ExperimentPolicyResponse> children = new ArrayList<>();
                            results.put(id, children);
                            return new ExperimentResponse(
                                    id,
                                    row.getObject("demand_run_id", UUID.class),
                                    row.getInt("seed"),
                                    row.getInstant("run_at"),
                                    row.getString("engine_version"),
                                    row.getString("dataset_hash"),
                                    mapper.readTree(row.getString("definitions")),
                                    names,
                                    children);
                        });
        named.query(
                "ResearchService.readGroups.2",
                params,
                (DataAccess.Consumer)
                        row -> {
                            UUID group = row.getObject("experiment_group_id", UUID.class);
                            String metrics = row.getString("metrics");
                            if (metrics != null) {
                                JsonNode snapshot =
                                        snapshots.get(group).get(row.getInt("policy_order"));
                                results.get(group)
                                        .add(
                                                new ExperimentPolicyResponse(
                                                        row.getObject("id", UUID.class),
                                                        snapshot.path("name").asString(),
                                                        snapshot.get("config"),
                                                        mapper.readValue(
                                                                metrics,
                                                                ResearchMetricsResponse.class),
                                                        row.getInt("attempts"),
                                                        snapshot.path("version").asLong()));
                            }
                        });
        return groups;
    }

    @UnitOfWork(readOnly = true)
    public ExperimentReplayResponse replay(UUID id) {
        ExperimentResponse group = detail(id);
        ensureVersion(group);
        SyntheticDataset dataset = dataset(group.getDemandRunId());
        List<JsonNode> stored = rawResults(id);
        boolean matches = stored.size() == group.getResults().size();
        List<ResearchMetricsResponse> results = new ArrayList<>();
        for (int index = 0; index < group.getResults().size(); index++) {
            ExperimentPolicyResponse policy = group.getResults().get(index);
            ResearchSimulationResult result =
                    simulation.simulate(
                            dataset, policy.getPolicyName(), policy.getConfig(), group.getSeed());
            results.add(result.getMetrics());
            if (index >= stored.size() || !sameJson(mapper.valueToTree(result), stored.get(index)))
                matches = false;
        }
        return new ExperimentReplayResponse(id, matches, results);
    }

    private boolean sameJson(JsonNode left, JsonNode right) {
        if (left == null || right == null) return left == right;
        // CẦN GIỮ: JSONB có thể trả 1.0000 bằng numeric node khác valueToTree(BigDecimal).
        // So giá trị số, đồng thời vẫn so toàn bộ trace/IDs/outcomes/seed và thứ tự array.
        if (left.isNumber() && right.isNumber())
            return left.decimalValue().compareTo(right.decimalValue()) == 0;
        if (left.isObject() && right.isObject()) {
            if (!new HashSet<>(left.propertyNames()).equals(new HashSet<>(right.propertyNames())))
                return false;
            for (String name : left.propertyNames())
                if (!sameJson(left.get(name), right.get(name))) return false;
            return true;
        }
        if (left.isArray() && right.isArray()) {
            if (left.size() != right.size()) return false;
            for (int i = 0; i < left.size(); i++)
                if (!sameJson(left.get(i), right.get(i))) return false;
            return true;
        }
        return left.equals(right);
    }

    private void ensureVersion(ExperimentResponse group) {
        if (!VERSION.equals(group.getEngineVersion()))
            throw new AppException(ExperimentError.EXPERIMENT_SNAPSHOT_UNSUPPORTED);
    }

    private List<JsonNode> rawResults(UUID id) {
        return jdbc.query(
                "ResearchService.rawResults.1",
                (row, index) -> mapper.readTree(row.getString(1)),
                id);
    }

    @UnitOfWork(readOnly = true)
    public byte[] export(UUID id, String format) {
        ExperimentResponse group = detail(id);
        ensureVersion(group);
        List<JsonNode> raw = rawResults(id);
        if (format.equals("json"))
            return mapper.writeValueAsBytes(
                    Map.of(
                            "experiment",
                            group,
                            "demand",
                            dataset(group.getDemandRunId()),
                            "rawResults",
                            raw));
        if (!format.equals("csv"))
            throw new AppException(SyntheticDemandError.INVALID_DEMAND_CONFIG);
        StringBuilder csv =
                new StringBuilder(
                        "experimentId,policy,slotId,studentId,waitlistEntryId,outcome,seed,score,requestedAt,offeredAt,responseAt\\r\\n"
                                .replace("\\r\\n", "\r\n"));
        for (JsonNode result : raw)
            for (JsonNode attempt : result.path("attempts")) {
                String score = "";
                for (JsonNode candidate : attempt.path("candidates"))
                    if (candidate.path("decision").asString().equals("SELECTED"))
                        score = candidate.path("computedScore").asString();
                List<String> row =
                        List.of(
                                id.toString(),
                                result.path("metrics").path("policyName").asString(),
                                attempt.path("slotId").asString(),
                                attempt.path("selectedStudentId").asString(""),
                                attempt.path("selectedEntryId").asString(""),
                                attempt.path("outcome").asString(),
                                attempt.path("randomSeed").asString(),
                                score,
                                attempt.path("requestedAt").asString(""),
                                attempt.path("offeredAt").asString(),
                                attempt.path("responseAt").asString(""));
                for (int index = 0; index < row.size(); index++) {
                    if (index > 0) csv.append(',');
                    csv.append('"').append(row.get(index).replace("\"", "\"\"")).append('"');
                }
                csv.append("\r\n");
            }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
}
