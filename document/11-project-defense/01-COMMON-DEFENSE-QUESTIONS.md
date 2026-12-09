# Câu hỏi bảo vệ phổ biến

Backend V2 · Tài liệu ôn tập nội bộ · Đối chiếu source ngày 20/11/2026.

[Hướng dẫn đọc](README.md) · [Tra cứu source](05-SOURCE-CODE-QUICK-REFERENCE.md) · [Hạn chế](06-KEY-LIMITATIONS.md)

## Mục lục

- [Q001 — Đề tài OfficeHours là gì?](#q001)
- [Q002 — Tại sao nhóm chọn đề tài này?](#q002)
- [Q003 — Vấn đề thực tế cụ thể mà hệ thống giải quyết là gì?](#q003)
- [Q004 — Mục tiêu của đề tài và tiêu chí hoàn thành là gì?](#q004)
- [Q005 — Ai sử dụng hệ thống và mỗi người được làm gì?](#q005)
- [Q006 — Những chức năng chính nào đã có mã triển khai?](#q006)
- [Q007 — Điểm nổi bật của đồ án là gì?](#q007)
- [Q008 — OfficeHours khác các cách đặt lịch sẵn có như thế nào?](#q008)
- [Q009 — Phạm vi đề tài gồm gì và không gồm gì?](#q009)
- [Q010 — Nhóm đánh giá mức độ thành công của đồ án ra sao?](#q010)
- [Q011 — Tại sao sử dụng Next.js trong OfficeHours?](#q011)
- [Q012 — Java có vai trò gì và nhóm dùng phiên bản nào?](#q012)
- [Q013 — Spring Boot giải quyết việc gì trong dự án?](#q013)
- [Q014 — Tại sao PostgreSQL phù hợp với OfficeHours?](#q014)
- [Q015 — TypeScript giúp gì và có thay backend validation không?](#q015)
- [Q016 — Docker mang lại lợi ích gì cho việc bàn giao?](#q016)
- [Q017 — Kiến trúc tổng thể của OfficeHours là gì?](#q017)
- [Q018 — Bốn layer V2 có trách nhiệm gì?](#q018)
- [Q019 — Tại sao chia module thay vì viết mọi thứ trong controller?](#q019)
- [Q020 — Một request đi từ frontend đến backend như thế nào?](#q020)
- [Q021 — Backend làm việc với database qua ORM hay SQL trực tiếp?](#q021)
- [Q022 — Những Design Patterns nào có bằng chứng trong dự án?](#q022)
- [Q023 — Dự án áp dụng SOLID như thế nào?](#q023)
- [Q024 — OOP được thể hiện ở đâu thay vì chỉ có các class chứa dữ liệu?](#q024)
- [Q025 — Những nhóm bảng quan trọng của database là gì?](#q025)
- [Q026 — Quan hệ giữa slot, booking và participant là gì?](#q026)
- [Q027 — Primary key và foreign key bảo vệ dữ liệu gì trong dự án?](#q027)
- [Q028 — REST API trong OfficeHours được tổ chức ra sao?](#q028)
- [Q029 — Hệ thống bảo đảm tính toàn vẹn dữ liệu bằng những lớp nào?](#q029)
- [Q030 — Authentication và authorization khác nhau thế nào?](#q030)
- [Q031 — JWT là gì và OfficeHours kiểm nó như thế nào?](#q031)
- [Q032 — Trình bày quy trình đăng nhập từ giao diện đến token?](#q032)
- [Q033 — Phân quyền theo role và ownership được thực thi ở đâu?](#q033)
- [Q034 — Mật khẩu và refresh token có được lưu plaintext không?](#q034)
- [Q035 — Hệ thống bảo vệ dữ liệu cá nhân như thế nào?](#q035)
- [Q036 — Validation được thực hiện ở những đâu?](#q036)
- [Q037 — Lỗi được xử lý và hiển thị như thế nào?](#q037)
- [Q038 — Nhóm có những loại kiểm thử nào?](#q038)
- [Q039 — Làm sao đối chiếu hệ thống với yêu cầu?](#q039)
- [Q040 — Khó khăn kỹ thuật đáng chú ý của dự án là gì?](#q040)
- [Q041 — Những hạn chế hiện tại cần nói thẳng là gì?](#q041)
- [Q042 — Nếu có thêm thời gian, ưu tiên cải tiến gì?](#q042)
- [Q043 — Mỗi thành viên đóng góp gì và làm sao chứng minh?](#q043)
- [Q044 — Cách chạy toàn bộ dự án chỉ với Backend V2?](#q044)
- [Q045 — Nên demo gì để chứng minh hiểu hệ thống trong ít phút?](#q045)

<a id="q001"></a>

## Q001. Đề tài OfficeHours là gì?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ thưa thầy, OfficeHours là hệ thống hỗ trợ đặt và quản lý giờ tư vấn trong trường đại học. Sinh viên tìm giờ phù hợp, gửi yêu cầu; giảng viên quản lý lịch và xác nhận buổi hẹn; admin quản lý học kỳ và chính sách phân bổ. Bản em bảo vệ dùng frontend Next.js và backend V2 Spring Boot, có PostgreSQL lưu dữ liệu và ràng buộc chống trùng lịch.

### Giải thích để hiểu

[Source + tài liệu] Trọng tâm là consultation scheduling gắn với timetable, học kỳ và hàng chờ, không phải LMS quản lý điểm. Một slot là khoảng thời gian tư vấn; booking là yêu cầu/cuộc hẹn gắn slot. Engine allocation xử lý cơ hội được giải phóng trong waitlist, không quyết định mọi booking trực tiếp.

### Source Code Evidence

- [document/01-requirements/capstone-officehours-plan.md](<../../document/01-requirements/capstone-officehours-plan.md#L1-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Đề cương`; layer: Documentation; dòng 1–4.

  Đề cương là nguồn cho mục tiêu/phạm vi, không phải bằng chứng chức năng đã chạy đạt.

```text
# OfficeHours — University Office-Hours Scheduling Platform
### Capstone Project Planning Document

| | |
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L79-L91>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `createRequest`; layer: Application; dòng 79–91.

  CreateRequest thực hiện kiểm quyền/dữ liệu và tạo booking; không đồng nghĩa tự xác nhận.

```java
    private BookingResponse createRequest(
            AccessIdentity jwt,
            UUID slotId,
            String topic,
            List<String> emails,
            boolean group,
            String key,
            String hash) {
        BookingResponse replay = replay(jwt, key, hash, false);
        if (replay != null) return replay;
        UUID lecturerId = slotLecturer(slotId);
        Map<String, UUID> resolved = resolveEmails(emails, actorId(jwt));
        List<UUID> ids = new ArrayList<>(resolved.values());
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L22-L36>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 22–36.

  Evaluate xác định candidate eligible và thứ tự trước khi chấm điểm.

```java
    public List<AllocationCandidateScore> evaluate(
            String name,
            JsonNode config,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs) {
        JsonNode normalized = validator.normalize(name, config);
        List<AllocationCandidateInput> ranked = new ArrayList<>();
        for (AllocationCandidateInput input : inputs) if (input.isEligible()) ranked.add(input);
        // CẦN GIỮ: Date trong TS có độ chính xác milliseconds; UUID dùng chuỗi, không compareTo
        // UUID signed.
        ranked.sort(
                Comparator.comparingLong(
                                (AllocationCandidateInput c) -> c.getRequestedAt().toEpochMilli())
                        .thenComparing(c -> c.getWaitlistEntryId().toString()));
```

### Câu hỏi nối tiếp và đáp án

Hệ thống có thay thế LMS không? → Không; phạm vi hiện tại là tư vấn, lịch và phân bổ cơ hội.

### Cần tránh khi trả lời

Không gọi đây là thuật toán tối ưu toàn bộ thời khóa biểu.

### Gợi ý demo

Mở ba màn hình theo role rồi chỉ vào createRequest và AllocationEngine.

<a id="q002"></a>

## Q002. Tại sao nhóm chọn đề tài này?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, đề cương mô tả nhu cầu tập trung việc hẹn tư vấn thay vì trao đổi rời rạc. OfficeHours bổ sung kiểm tra lịch bận và cách xử lý khi nhiều sinh viên muốn cùng thời gian. Đây là động cơ thể hiện trong tài liệu; em không dùng nó để khẳng định đã khảo sát đủ sinh viên EIU hay đo được mức tiết kiệm thời gian ngoài thực tế.

### Giải thích để hiểu

[Documentation + nhận định] Cần tách động cơ hợp lý khỏi bằng chứng nhu cầu đã đo. Các chức năng timetable, waitlist và research cho thấy sản phẩm hướng đến bài toán đó. Muốn chứng minh nhu cầu triển khai thật cần khảo sát, quan sát quy trình và pilot; không có dữ liệu đó thì trình bày như bước tiếp theo.

### Source Code Evidence

- [document/01-requirements/capstone-officehours-plan.md](<../../document/01-requirements/capstone-officehours-plan.md#L1-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Đề cương`; layer: Documentation; dòng 1–4.

  Đề cương là nguồn cho mục tiêu/phạm vi, không phải bằng chứng chức năng đã chạy đạt.

```text
# OfficeHours — University Office-Hours Scheduling Platform
### Capstone Project Planning Document

| | |
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java#L54-L66>)

  Lớp/tên khai báo: `WaitlistService`; method hoặc vị trí khai báo: `join`; layer: Application; dòng 54–66.

  Join kiểm eligibility và trạng thái slot/queue trước đưa vào hàng chờ.

```java
    public WaitlistResponse join(AccessIdentity jwt, UUID slotId) {
        UUID lecturerId = slotLecturer(slotId);
        Map<UUID, User> locked = lockUsers(jwt, List.of(actorId(jwt), lecturerId));
        User actor = locked.get(actorId(jwt));
        requireStudent(actor);
        semesters.lockForScheduling();
        Slot slot = lockSlot(slotId);
        WaitlistEntry entry = entries.findBySlotIdAndStudentId(slotId, actor.getId()).orElse(null);
        if (entry != null && ACTIVE.contains(entry.getStatus()))
            throw new AppException(WaitlistEntryError.ALREADY_WAITLISTED);
        if (entry != null && entry.getStatus() == WaitlistStatus.FULFILLED)
            throw new AppException(WaitlistEntryError.INVALID_WAITLIST_TRANSITION);
        if (bookings.hasActiveRequest(
```

### Câu hỏi nối tiếp và đáp án

Có bao nhiêu sinh viên được khảo sát? → Chưa xác minh dataset khảo sát trong repository; không tự đưa số.

### Cần tránh khi trả lời

Không bịa câu chuyện phỏng vấn hoặc lý do riêng của thành viên.

<a id="q003"></a>

## Q003. Vấn đề thực tế cụ thể mà hệ thống giải quyết là gì?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, một người có thể thấy giảng viên còn giờ rảnh nhưng lại trùng lịch học của mình, hoặc nhiều yêu cầu cùng nhắm một slot. Nhóm tách tìm giờ phù hợp, gửi yêu cầu và xác nhận; khi xác nhận, hệ thống kiểm tra lại và dùng ràng buộc PostgreSQL. Hàng chờ giúp tái phân bổ cơ hội khi slot mở lại.

### Giải thích để hiểu

[Source] ConflictService kiểm tra tính khả dụng và xung đột; booking_commitments kiểm soát khoảng thời gian của từng người tại storage. Kiểm tra trên màn hình là ảnh chụp tại thời điểm đọc, nên không thể thay bước kiểm lại khi ghi. Ví dụ hai slot khác nhau vẫn có thể xung đột nếu cùng sinh viên và thời gian chồng nhau.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ConflictService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ConflictService.java#L121-L132>)

  Lớp/tên khai báo: `ConflictService`; method hoặc vị trí khai báo: `assess`; layer: Application; dòng 121–132.

  Assessment gom các điều kiện xung đột; cần phân biệt kiểm trước với ràng buộc khi commit.

```java
    public Assessment assess(Slot slot, Context context) {
        return assess(slot, context, false, false);
    }

    public Assessment assessExistingBooking(Slot slot, Context context) {
        return assess(slot, context, true, false);
    }

    public Assessment assessForWaitlist(Slot slot, Context context) {
        return assess(slot, context, false, true);
    }

```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

### Câu hỏi nối tiếp và đáp án

Nếu giao diện hiện còn trống thì có chắc đặt được không? → Không, dữ liệu có thể thay đổi trước lúc transaction ghi.

### Cần tránh khi trả lời

Không đồng nhất slot còn trống với sinh viên đủ điều kiện.

<a id="q004"></a>

## Q004. Mục tiêu của đề tài và tiêu chí hoàn thành là gì?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, mục tiêu chức năng là quản lý tư vấn xuyên suốt, từ lịch khả dụng đến booking, hàng chờ và thông báo. Mục tiêu nghiên cứu là so sánh các chính sách trên dữ liệu và điều kiện có thể tái lập. Em đánh giá bằng các tiêu chí riêng: đúng nghiệp vụ, tính toàn vẹn, khả năng chạy lại thí nghiệm và trải nghiệm người dùng; không gộp chúng thành một lời khẳng định hệ thống đã hoàn hảo.

### Giải thích để hiểu

[Source + kế hoạch đánh giá] Replay kiểm tính tái lập từ snapshot; integration tests kiểm quy tắc dữ liệu; user acceptance cần người dùng thực hiện kịch bản. Có implementation không đồng nghĩa tiêu chí đã được kiểm chứng. Báo cáo kiểm chứng hiện tại vẫn ghi lỗi môi trường ở full backend tests.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L327-L342>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 327–342.

  Replay so kết quả với snapshot gốc để kiểm tính tái lập.

```java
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
```

- [backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java#L31-L38>)

  Lớp/tên khai báo: `BookingDatabaseSafetyIntegrationTest`; method hoặc vị trí khai báo: `integration test class`; layer: Web tests; dòng 31–38.

  Class chứa kiểm thử tính toàn vẹn; sự tồn tại test không chứng minh lần chạy gần nhất PASS.

```java
class BookingDatabaseSafetyIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired JwtEncoder encoder;
    @LocalServerPort int port;
    UUID semester, teacher1, teacher2, student1, student2, member;
    List<UUID> users;

```

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

### Câu hỏi nối tiếp và đáp án

Replay PASS có đồng nghĩa đề tài thành công không? → Chỉ đạt một tiêu chí, chưa đủ cho nghiệp vụ, usability hay external validity.

### Cần tránh khi trả lời

Không dùng số tests tồn tại làm tỷ lệ hoàn thành yêu cầu.

<a id="q005"></a>

## Q005. Ai sử dụng hệ thống và mỗi người được làm gì?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, hệ thống có Student, Lecturer và Admin. Student tạo yêu cầu, quản lý lịch cá nhân và hàng chờ; Lecturer quản lý availability và buổi hẹn của mình; Admin quản lý danh mục, người dùng, chính sách và research. Role quyết định nhóm quyền, nhưng backend vẫn phải kiểm quyền sở hữu đối tượng cụ thể, chẳng hạn giảng viên không được xác nhận booking của người khác.

### Giải thích để hiểu

[Source] CurrentAccountAuthorities lấy role hiện tại từ user trong DB sau khi JWT được kiểm. BookingConfirmation.confirm kiểm cả role LECTURER và lecturerId. ResearchController yêu cầu ADMIN ở cấp controller. Đây là RBAC kết hợp kiểm ownership, không chỉ là ẩn menu.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java#L29-L38>)

  Lớp/tên khai báo: `CurrentAccountAuthorities`; method hoặc vị trí khai báo: `convert`; layer: Web; dòng 29–38.

  Converter đối chiếu trạng thái user hiện tại khi tạo authorities.

```java
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        User user =
                userRepository
                        .findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
        if (!matches(user, jwt)) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java#L22-L29>)

  Lớp/tên khai báo: `ResearchController`; method hoặc vị trí khai báo: `controller authorization`; layer: Web; dòng 22–29.

  ADMIN guard của controller là kiểm quyền backend, không phải chỉ ẩn menu.

```java
@PreAuthorize("hasRole('ADMIN')")
public class ResearchController {
    private final ResearchService service;

    @PostMapping("/synthetic-demand")
    @ResponseStatus(HttpStatus.CREATED)
    public SyntheticDemandResponse generate(
            @AuthenticatedIdentity AccessIdentity jwt,
```

### Câu hỏi nối tiếp và đáp án

Admin có được gọi mọi use case mặc định không? → Không suy ra; đọc guard của từng endpoint/use case.

### Cần tránh khi trả lời

Không nói role cao hơn tự động thừa kế mọi hành vi.

<a id="q006"></a>

## Q006. Những chức năng chính nào đã có mã triển khai?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, source có tài khoản và phiên đăng nhập, học kỳ, lịch bận, availability, discovery, booking cá nhân/nhóm/định kỳ, waitlist, thông báo, analytics và research. Khi trình bày em phân biệt có mã triển khai với đã chạy đạt trong đợt kiểm chứng. Những tính năng như LMS integration hay dự báo AI trong hướng phát triển không được tính là đã có.

### Giải thích để hiểu

[Source] BookingService, RecurringBookingService, WaitlistService và ResearchService là các điểm triển khai cụ thể. Notification delivery sử dụng outbox/worker. Tài liệu báo cáo cũ còn nhắc backend như future work; danh sách hiện tại phải xác minh từ V2, không từ câu chữ báo cáo cũ.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L67-L77>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `createGroup`; layer: Application; dòng 67–77.

  Luồng group tái sử dụng việc tạo yêu cầu với tập participant.

```java
    public BookingResponse createGroup(
            AccessIdentity jwt, GroupBookingCreateRequest request, String key) {
        return createRequest(
                jwt,
                request.getSlotId(),
                request.getTopic(),
                request.getParticipantEmails(),
                true,
                key,
                requestHash("GROUP_CREATE", request));
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/RecurringBookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/RecurringBookingService.java#L39-L51>)

  Lớp/tên khai báo: `RecurringBookingService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 39–51.

  Recurring tạo nhiều yêu cầu theo các slot phù hợp, không hứa mọi occurrence đều được tạo.

```java
    public RecurringSeriesResponse create(
            AccessIdentity jwt, RecurringCreateRequest request, String key) {
        String hash = hash(request);
        validateKey(key);
        Map<UUID, User> locked = lockUsers(jwt, List.of(actorId(jwt), request.getLecturerId()));
        User actor = locked.get(actorId(jwt));
        if (actor.getRole() != UserRole.STUDENT) throw new AppException(AuthError.ACCESS_DENIED);
        if (key != null) {
            List<Map<String, Object>> saved =
                    jdbc.queryForList("RecurringBookingService.create.1", actor.getId(), key);
            if (!saved.isEmpty()) {
                if (!hash.equals(saved.get(0).get("request_hash")))
                    throw new AppException(BookingError.IDEMPOTENCY_KEY_REUSED);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java#L257-L271>)

  Lớp/tên khai báo: `WaitlistService`; method hoặc vị trí khai báo: `issue`; layer: Application; dòng 257–271.

  Issue chọn candidate dựa trên input/policy và tạo offer có thời hạn.

```java
    private IssuedOffer issue(
            AccessIdentity jwt, UUID slotId, String trigger, Integer suppliedSeed) {
        UUID lecturerId = slotLecturer(slotId);
        List<UUID> candidates =
                jdbc.query(
                        "WaitlistService.issue.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        slotId,
                        properties.getMaxActivePerSlot() + 2);
        if (candidates.size() > properties.getMaxActivePerSlot() + 1)
            throw new AppException(WaitlistEntryError.WAITLIST_QUEUE_LIMIT);
        List<UUID> ids = new ArrayList<>(candidates);
        ids.add(lecturerId);
        if (jwt != null) ids.add(actorId(jwt));
        Map<UUID, User> locked = lockUsers(jwt, ids);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L131-L144>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 131–144.

  Create lưu cấu hình và dữ liệu thí nghiệm; có chức năng không đồng nghĩa đã có kết quả xác nhận abstract.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Có AI dự báo nhu cầu chưa? → Chưa thấy implementation trong phạm vi đã kiểm; synthetic generator không phải AI.

### Cần tránh khi trả lời

Không đọc danh sách future works như chức năng đã hoàn thành.

<a id="q007"></a>

## Q007. Điểm nổi bật của đồ án là gì?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, phần đáng chú ý là kết hợp lịch học và tư vấn với cơ chế phân bổ waitlist có thể giải thích và replay. Mỗi lần phân bổ có input snapshot, policy, seed và kết quả để truy lại. Đây là đóng góp kỹ thuật có thể minh chứng; em không khẳng định đã phát minh thuật toán công bằng mới hoặc vượt mọi hệ thống đặt lịch.

### Giải thích để hiểu

[Source + nhận định] Engine là hàm tính không tự đọc DB/Clock; AllocationAuditService lưu dữ liệu cho replay. Sự kết hợp audit và ràng buộc booking có giá trị thực hành, nhưng tính mới khoa học cần đối chiếu nghiên cứu và thực nghiệm có kiểm soát. Không có benchmark cạnh tranh trong repository đã xem.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L22-L36>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 22–36.

  Evaluate xác định candidate eligible và thứ tự trước khi chấm điểm.

```java
    public List<AllocationCandidateScore> evaluate(
            String name,
            JsonNode config,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs) {
        JsonNode normalized = validator.normalize(name, config);
        List<AllocationCandidateInput> ranked = new ArrayList<>();
        for (AllocationCandidateInput input : inputs) if (input.isEligible()) ranked.add(input);
        // CẦN GIỮ: Date trong TS có độ chính xác milliseconds; UUID dùng chuỗi, không compareTo
        // UUID signed.
        ranked.sort(
                Comparator.comparingLong(
                                (AllocationCandidateInput c) -> c.getRequestedAt().toEpochMilli())
                        .thenComparing(c -> c.getWaitlistEntryId().toString()));
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java#L112-L124>)

  Lớp/tên khai báo: `AllocationAuditService`; method hoặc vị trí khai báo: `record`; layer: Application; dòng 112–124.

  Record lưu quyết định và snapshot phục vụ giải thích/replay.

```java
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
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java#L312-L324>)

  Lớp/tên khai báo: `AllocationAuditService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 312–324.

  Replay tính lại từ dữ liệu đã lưu để đối chiếu quyết định.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Tái lập có gì khác lưu log? → Log có thể thiếu input; replay cần snapshot, seed và version đủ để tính lại.

### Cần tránh khi trả lời

Không gọi tính xác định là bằng chứng tối ưu hoặc công bằng tuyệt đối.

<a id="q008"></a>

## Q008. OfficeHours khác các cách đặt lịch sẵn có như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, em mô tả khác biệt của thiết kế hiện tại: có học kỳ, timetable, vai trò trường học và nhiều allocation policies để khảo sát. Em chưa có benchmark độc lập với một sản phẩm thương mại cụ thể, nên không khẳng định sản phẩm đó thiếu các tính năng tương tự. Lợi thế nhóm muốn kiểm tra là mức phù hợp với quy trình tư vấn của trường.

### Giải thích để hiểu

[Nhận định dựa trên source] So sánh phạm vi thiết kế được phép từ code, nhưng so sánh chất lượng với đối thủ cần cùng kịch bản, dữ liệu và tiêu chí. Tránh câu tuyệt đối như “không ứng dụng nào xử lý được group booking”. Đề xuất đánh giá sau này không được viết như nghiên cứu đã thực hiện.

### Source Code Evidence

- [document/01-requirements/capstone-officehours-plan.md](<../../document/01-requirements/capstone-officehours-plan.md#L1-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Đề cương`; layer: Documentation; dòng 1–4.

  Đề cương là nguồn cho mục tiêu/phạm vi, không phải bằng chứng chức năng đã chạy đạt.

```text
# OfficeHours — University Office-Hours Scheduling Platform
### Capstone Project Planning Document

| | |
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ScheduleImportService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ScheduleImportService.java#L30-L43>)

  Lớp/tên khai báo: `ScheduleImportService`; method hoặc vị trí khai báo: `importBatch`; layer: Application; dòng 30–43.

  ImportBatch kiểm dữ liệu rồi ghi theo mode; PDF được parse phía browser.

```java
    public ScheduleBatchResponse importBatch(AccessIdentity jwt, UUID targetId, JsonNode body) {
        ScheduleBatchRequest request = scheduleImportValidator.validate(body);
        User owner = scheduleService.lockOwner(jwt, targetId);
        Semester semester = semesterService.resolveForScheduleWrite(request.getSemesterId());
        List<ScheduleEntry> existing =
                scheduleEntryRepository
                        .findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                                owner.getId(), semester.getId());
        List<ScheduleEntry> removed = new ArrayList<>();
        Set<List<Object>> knownKeys = new HashSet<>();
        for (ScheduleEntry entry : existing) {
            if (request.getMode() == ImportMode.REPLACE && "AAO_IMPORT".equals(entry.getSource())) {
                removed.add(entry);
            } else {
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L22-L36>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 22–36.

  Evaluate xác định candidate eligible và thứ tự trước khi chấm điểm.

```java
    public List<AllocationCandidateScore> evaluate(
            String name,
            JsonNode config,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs) {
        JsonNode normalized = validator.normalize(name, config);
        List<AllocationCandidateInput> ranked = new ArrayList<>();
        for (AllocationCandidateInput input : inputs) if (input.isEligible()) ranked.add(input);
        // CẦN GIỮ: Date trong TS có độ chính xác milliseconds; UUID dùng chuỗi, không compareTo
        // UUID signed.
        ranked.sort(
                Comparator.comparingLong(
                                (AllocationCandidateInput c) -> c.getRequestedAt().toEpochMilli())
                        .thenComparing(c -> c.getWaitlistEntryId().toString()));
```

### Câu hỏi nối tiếp và đáp án

Vậy chứng minh vượt trội bằng gì? → Hiện chưa chứng minh; cần đánh giá đối chứng về task completion, lỗi lịch và chi phí vận hành.

### Cần tránh khi trả lời

Không suy đoán khả năng hiện tại của sản phẩm bên ngoài.

<a id="q009"></a>

## Q009. Phạm vi đề tài gồm gì và không gồm gì?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, phạm vi là tư vấn học thuật và cơ hội tiếp cận giờ tư vấn: tài khoản, lịch, booking, waitlist, thông báo và nghiên cứu mô phỏng. Meeting record chỉ ghi nhận buổi gặp; hệ thống không quản lý điểm, học phí hay đầy đủ quy trình đào tạo. Research hiện dùng dữ liệu tổng hợp, chưa đại diện mặc nhiên cho toàn trường.

### Giải thích để hiểu

[Source] meeting_records chứa attended/notes, không có mô hình LMS đầy đủ. ResearchSimulationService.generate tạo population nhân tạo với seed. Giới hạn phạm vi giúp giải thích tại sao có notes mà không có grading, hoặc có synthetic demand mà không có mô hình hành vi đã được hiệu chỉnh từ dữ liệu EIU.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql#L23-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL bookings`; layer: Database migration; dòng 23–32.

  DDL là nguồn kiểm trạng thái, foreign key và ràng buộc booking; đọc toàn migration để thấy trigger.

```sql
CREATE TABLE bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE RESTRICT,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    status          booking_status NOT NULL DEFAULT 'PENDING',
    is_group        boolean NOT NULL DEFAULT false,
    topic           varchar(255),
    time_range      tstzrange NOT NULL,     -- denormalized copy of the slot's [start_at, end_at) for the EXCLUDE constraint
    decline_reason  varchar(255),
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java#L28-L41>)

  Lớp/tên khai báo: `ResearchSimulationService`; method hoặc vị trí khai báo: `generate`; layer: Application; dòng 28–41.

  Generator dựng dữ liệu synthetic theo giả định và seed.

```java
    public SyntheticDataset generate(SyntheticDemandRequest request) {
        int seed = request.getSeed().asInt(),
                students = request.getNumStudents().asInt(),
                lecturers = request.getNumLecturers().asInt();
        if ((long) students * lecturers * 8 > 100000)
            throw new AppException(SyntheticDemandError.RESEARCH_WORK_LIMIT);
        double skew = request.getPopularitySkew().doubleValue();
        List<UUID> population = new ArrayList<>();
        for (int student = 0; student < students; student++)
            population.add(id(seed, "student:" + student));
        List<SyntheticSlot> slots = new ArrayList<>();
        for (int week = 0; week < 8; week++)
            for (int lecturer = 0; lecturer < lecturers; lecturer++) {
                UUID lecturerId = id(seed, "lecturer:" + lecturer),
```

### Câu hỏi nối tiếp và đáp án

Notes có phải hồ sơ học vụ chính thức không? → Không có bằng chứng hệ thống được công nhận làm hồ sơ học vụ.

### Cần tránh khi trả lời

Không mở rộng lời hứa sản phẩm vượt schema/use cases.

<a id="q010"></a>

## Q010. Nhóm đánh giá mức độ thành công của đồ án ra sao?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, nhóm có thể chứng minh source có các luồng chính, các ràng buộc và công cụ replay. Tuy nhiên em trình bày kết quả theo từng loại bằng chứng: build frontend từng đạt, full backend tests ở lần kiểm chứng được ghi nhận còn lỗi do môi trường PostgreSQL. Vì chưa có pilot và benchmark đầy đủ, em không kết luận hệ thống đã sẵn sàng phục vụ toàn trường.

### Giải thích để hiểu

[Historical verification] VERIFICATION ngày 19/11 là bản ghi trước nhiệm vụ soạn tài liệu này; đây không phải kết quả tests vừa chạy lại. Mức thành công kỹ thuật, chất lượng UX và hiệu quả phân bổ ngoài thực tế là ba trục khác nhau. Khi môi trường được khắc phục, cần chạy lại suite và demo trước buổi bảo vệ.

### Source Code Evidence

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L327-L342>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 327–342.

  Replay so kết quả với snapshot gốc để kiểm tính tái lập.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Vậy nhóm có được nói tất cả tests PASS không? → Không; chỉ nêu đúng tập tests, thời điểm và môi trường đã ghi nhận.

### Cần tránh khi trả lời

Không dùng test failure do môi trường để phủ nhận hoàn toàn code, cũng không bỏ qua nó.

<a id="q011"></a>

## Q011. Tại sao sử dụng Next.js trong OfficeHours?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, Next.js phù hợp với cấu trúc ứng dụng đang có: App Router cho trang và layout, Route Handlers làm BFF, React cho giao diện tương tác. Nhờ BFF, browser không cần trực tiếp quản lý bearer token. Đây là lý do kỹ thuật phù hợp với implementation; em không khẳng định đó là lý do lịch sử duy nhất của nhóm nếu chưa có biên bản lựa chọn.

### Giải thích để hiểu

[Source] Login Route Handler gọi backend, lưu cookie rồi chỉ trả user. Server-side API_BASE_URL không cần công khai qua NEXT_PUBLIC. Đổi lại có thêm một hop và trách nhiệm session ở Node, cần vận hành cả frontend server chứ không chỉ hosting tĩnh.

### Source Code Evidence

- [frontend/package.json](<../../frontend/package.json#L20-L23>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dependencies`; layer: Frontend configuration; dòng 20–23.

  Manifest xác định dependency frontend, không chứng minh hiệu năng runtime.

```json
    "next": "16.2.12",
    "pdfjs-dist": "^6.2.108",
    "react": "19.2.4",
    "react-dom": "19.2.4",
```

- [frontend/app/api/auth/login/route.ts](<../../frontend/app/api/auth/login/route.ts#L6-L13>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `POST`; layer: Frontend BFF; dòng 6–13.

  Route BFF gọi backend và thiết lập phiên browser; cần đọc cả route để kiểm coverage Origin.

```typescript
export async function POST(request: Request) {
  try {
    const body = await request.json() as LoginPayload;
    const data = await apiFetch<LoginResponse>("/auth/login", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    await setSessionCookies(data);
    return NextResponse.json({ user: data.user });
  } catch (error) { return authErrorResponse(error, "Login failed. Please try again."); }
}
```

- [frontend/lib/auth/session.ts](<../../frontend/lib/auth/session.ts#L14-L21>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `setSessionCookies`; layer: Frontend BFF; dòng 14–21.

  Cookie options xác nhận httpOnly, secure và SameSite tại BFF.

```typescript
  store.set(ACCESS_TOKEN_COOKIE, params.accessToken, {
    httpOnly: true,
    secure: isProd,
    sameSite: "lax",
    path: "/",
    maxAge: params.expiresIn,
  });

```

### Câu hỏi nối tiếp và đáp án

Có thể export toàn bộ thành static site không? → Các route auth/BFF cần server runtime, không chỉ static HTML.

### Cần tránh khi trả lời

Không nói dùng Next.js tự động bảo mật hoặc tự động nhanh hơn SPA.

<a id="q012"></a>

## Q012. Java có vai trò gì và nhóm dùng phiên bản nào?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, backend V2 dùng Java với target 17 trong Maven; lần kiểm chứng được ghi nhận chạy trên JDK 21. Java cung cấp kiểu tĩnh, collections, java.time và ecosystem phục vụ các use case. Ví dụ engine nhận danh sách candidate và Instant rõ kiểu. Em phân biệt Java target của artifact với JDK đang cài trên máy demo.

### Giải thích để hiểu

[Configuration + source] Parent POM đặt java.version=17 cho reactor. Dùng JDK cao hơn để biên dịch target 17 không có nghĩa source tự động cần Java 21. Các phép int overflow trong PRNG là chủ ý tương thích TypeScript, cho thấy hiểu ngôn ngữ quan trọng hơn chỉ biết tên runtime.

### Source Code Evidence

- [backend/version2/pom.xml](<../../backend/version2/pom.xml#L15-L22>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `properties / modules`; layer: Maven configuration; dòng 15–22.

  POM xác định Java target và cấu trúc build; không đồng nhất target với JDK đang cài.

```xml
        <java.version>17</java.version>
    </properties>
    <modules>
        <module>domain</module>
        <module>application</module>
        <module>infrastructure</module>
        <module>web</module>
    </modules>
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L119-L128>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `random`; layer: Application; dòng 119–128.

  Random có seed và salt để tái lập, không chứng minh công bằng.

```java
    public double random(int seed, String salt) {
        // CẦN GIỮ: overflow int và >>> tái hiện Math.imul/unsigned shift của seededHash +
        // mulberry32 TS.
        int hash = seed;
        for (int i = 0; i < salt.length(); i++) hash = hash * 31 + salt.charAt(i);
        int a = hash + 0x6d2b79f5;
        int t = (a ^ (a >>> 15)) * (1 | a);
        t = (t + (t ^ (t >>> 7)) * (61 | t)) ^ t;
        return Integer.toUnsignedLong(t ^ (t >>> 14)) / 4294967296d;
    }
```

### Câu hỏi nối tiếp và đáp án

Tại sao không nói backend yêu cầu JDK 21 tuyệt đối? → POM target 17; 21 là môi trường đã dùng kiểm chứng.

### Cần tránh khi trả lời

Không bịa benchmark Java vượt ngôn ngữ khác.

<a id="q013"></a>

## Q013. Spring Boot giải quyết việc gì trong dự án?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, Spring Boot cấu hình và chạy HTTP server, tích hợp Security, datasource, JPA, Flyway và mail. V2 dùng Spring ở Web/Infrastructure để nối các use case; Domain không cần Spring annotation. Ví dụ UseCaseConfiguration tạo bean cho ports và services, còn OfficeHoursApplication là entry point.

### Giải thích để hiểu

[Source] Auto-configuration giảm phần wiring hạ tầng thông thường, nhưng rule như ai được confirm nằm trong domain/use case. Dependency Injection không tự quyết định đúng giao dịch hoặc ownership. Khi cấu hình thiếu DB/JWT, việc framework khởi động thất bại là kiểm tra cấu hình chứ không phải chứng minh rule nghiệp vụ sai.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/OfficeHoursApplication.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/OfficeHoursApplication.java#L6-L15>)

  Lớp/tên khai báo: `OfficeHoursApplication`; method hoặc vị trí khai báo: `main`; layer: Web; dòng 6–15.

  Entry point và annotation xác định cách khởi động backend.

```java
@SpringBootApplication(scanBasePackages = "eiu.officehours")
@org.springframework.data.jpa.repository.config.EnableJpaRepositories(
        basePackages = "eiu.officehours.infrastructure.persistence")
@org.springframework.boot.context.properties.EnableConfigurationProperties(
        eiu.officehours.web.configuration.CorsProperties.class)
public class OfficeHoursApplication {
    public static void main(String[] args) {
        SpringApplication.run(OfficeHoursApplication.class, args);
    }
}
```

- [backend/version2/web/src/main/java/eiu/officehours/web/Wiring.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/Wiring.java#L29-L32>)

  Lớp/tên khai báo: `Wiring`; method hoặc vị trí khai báo: `confirm`; layer: Web; dòng 29–32.

  Bean wiring ghép use case với adapter thực thi.

```java
    ConfirmBooking confirm(Transactions tx, BookingGateway gateway, Clock clock) {
        return new ConfirmBooking(tx, gateway, clock);
    }
}
```

### Câu hỏi nối tiếp và đáp án

Spring có tự đảm bảo mọi business rule không? → Không, Spring thực thi cơ chế; nhóm vẫn phải lập trình invariant và transaction boundary.

### Cần tránh khi trả lời

Không nhầm Spring Boot với web frontend hoặc database.

<a id="q014"></a>

## Q014. Tại sao PostgreSQL phù hợp với OfficeHours?

**Độ khó:** Medium · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, hệ thống cần quan hệ chặt giữa user, slot, booking và các ràng buộc cạnh tranh. PostgreSQL cung cấp transaction, foreign key và exclusion constraint trên khoảng thời gian. V19 dùng GiST để ngăn một người có hai cuộc hẹn confirmed chồng nhau. Vì code còn dùng JSONB, enum và advisory locks, lựa chọn này có ảnh hưởng thực tế tới thiết kế.

### Giải thích để hiểu

[Source] booking_commitments lưu (booking_id,user_id,time_range); EXCLUDE kết hợp user bằng nhau và khoảng thời gian giao nhau. Đây không chỉ là chọn SQL vì quen thuộc. Lợi ích là invariant được bảo vệ khi nhiều request cùng ghi; trade-off là chuyển DBMS sẽ không đơn thuần đổi driver.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L94-L103>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `lock`; layer: Infrastructure; dòng 94–103.

  Gateway đọc/khóa dữ liệu trước quyết định, là điểm kiểm cơ chế đồng thời tại storage.

```java
        for (UUID user : locked.stream().sorted(Comparator.comparing(UUID::toString)).toList())
            jdbc.queryForList(
                    "select id from users where id=:id for no key update", Map.of("id", user));
        List<Map<String, Object>> users =
                jdbc.queryForList(
                        "select * from users where id=:id", Map.of("id", identity.getId()));
        Instant now = clock.instant();
        if (users.isEmpty()) throw new AppException(AuthError.UNAUTHENTICATED);
        Map<String, Object> user = users.get(0);
        if (!Boolean.TRUE.equals(user.get("is_active"))
```

### Câu hỏi nối tiếp và đáp án

Tại sao không chỉ kiểm tra bằng SELECT trước INSERT? → Hai request có thể cùng thấy không xung đột; constraint bảo vệ lúc ghi.

### Cần tránh khi trả lời

Không khẳng định mọi PostgreSQL installation đều chạy được extensions.

<a id="q015"></a>

## Q015. TypeScript giúp gì và có thay backend validation không?

**Độ khó:** Easy · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, TypeScript giúp mô tả kiểu dữ liệu UI và API, ví dụ LiveBooking có trạng thái, slot và participants. Nó giúp phát hiện sai kiểu khi phát triển, nhưng type assertion sau response.json không kiểm dữ liệu thực lúc chạy. Backend vẫn phải validate DTO, quyền và ràng buộc database, kể cả khi request bỏ qua frontend.

### Giải thích để hiểu

[Source + lý thuyết] officeHoursFetch trả response.json() as Promise<T>: đây là lời hứa với compiler, không phải JSON schema validator. @Valid/Bean Validation và domain rules là các lớp kiểm độc lập. Một payload từ client khác không bị ràng buộc bởi interfaces TypeScript của nhóm.

### Source Code Evidence

- [frontend/lib/office-hours/bookings.ts](<../../frontend/lib/office-hours/bookings.ts#L2-L7>)

  Lớp/tên khai báo: `LiveBooking`; method hoặc vị trí khai báo: `type declaration`; layer: Frontend; dòng 2–7.

  Interface mô tả kiểu dữ liệu phía TypeScript; không tự kiểm dữ liệu JSON lúc chạy.

```typescript
export interface LiveBooking {
  id: string; slotId: string; lecturerId: string; studentId: string; semesterId: string;
  lecturerName: string; studentName: string; department: string | null; topic: string | null;
  startAt: string; endAt: string; status: BookingStatus; meetingUrl: string | null;
  participants: { id: string; name: string; email: string }[]; group: boolean;
  declineReason: string | null; createdAt: string; confirmedAt: string | null; cancelledAt: string | null;
```

- [frontend/lib/office-hours/api.ts](<../../frontend/lib/office-hours/api.ts#L19-L27>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `officeHoursFetch`; layer: Frontend; dòng 19–27.

  Frontend helper gọi BFF và chuyển lỗi thành thông tin cho UI.

```typescript
export async function officeHoursFetch<T>(path: string, options: { method?: string; body?: unknown; signal?: AbortSignal; idempotencyKey?: string; locale?: string } = {}): Promise<T> {
  const response = await fetch(`/api/auth/office-hours${path}`, {
    method: options.method ?? "GET", signal: options.signal, cache: "no-store", credentials: "same-origin",
    headers: { "Content-Type": "application/json", ...(options.idempotencyKey ? { "Idempotency-Key": options.idempotencyKey } : {}), ...(options.locale ? { "Accept-Language": options.locale } : {}) },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as ProblemDetail | null;
    const error = new OfficeHoursApiError(response.status, problem);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java#L15-L23>)

  Lớp/tên khai báo: `BookingCreateRequest`; method hoặc vị trí khai báo: `validation fields`; layer: Application; dòng 15–23.

  Bean Validation giới hạn request trước khi service kiểm nghiệp vụ.

```java
public class BookingCreateRequest {
    @NotNull private UUID slotId;

    @Size(max = 255)
    private String topic;

    @Size(max = 0, message = "Group creation is available in P11")
    private List<String> participantEmails;
}
```

### Câu hỏi nối tiếp và đáp án

Nếu API trả thiếu field thì TypeScript có tự chặn không? → Không ở runtime nếu chỉ dùng cast; cần validation runtime hoặc contract tests.

### Cần tránh khi trả lời

Không gọi kiểu tĩnh là một lớp bảo mật.

<a id="q016"></a>

## Q016. Docker mang lại lợi ích gì cho việc bàn giao?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Docker đóng gói runtime và lệnh build, Compose mô tả PostgreSQL, Mailpit, backend và frontend. Dockerfile backend V2 build Maven ở stage đầu rồi chỉ đưa JAR sang JRE stage chạy bằng user riêng. Nó giúp giảm khác biệt môi trường, nhưng không bảo đảm tự động chạy được nếu Engine, mạng, secrets hoặc database volume cấu hình sai.

### Giải thích để hiểu

[Configuration] Multi-stage hạn chế đưa build tools vào runtime image. Volume lưu dữ liệu ngoài vòng đời container. Root Compose cần override V2, vì file gốc chọn backend khác; lệnh đúng cho bản bảo vệ là dùng đồng thời compose.yaml và compose.version2.yaml. Đây là hướng dẫn cấu hình, không khẳng định Docker đã chạy thành công trong phiên soạn tài liệu.

### Source Code Evidence

- [backend/version2/Dockerfile](<../../backend/version2/Dockerfile#L1-L8>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `multi-stage build`; layer: Deployment; dòng 1–8.

  Các stage cho thấy tách build artifact và runtime image.

```text
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -ntp -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system officehours && useradd --system --gid officehours officehours
COPY --from=build --chown=officehours:officehours /workspace/web/target/officehours-v2.jar app.jar
```

- [compose.yaml](<../../compose.yaml#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `services / volumes`; layer: Deployment; dòng 3–10.

  Cấu hình PostgreSQL/volume là cơ sở đọc môi trường demo; không phải chứng nhận backup.

```yaml
  postgres:
    image: postgres:18
    environment:
      POSTGRES_DB: officehours_demo
      POSTGRES_USER: officehours
      POSTGRES_PASSWORD: ${COMPOSE_DB_PASSWORD:?Run scripts/setup.ps1 or create the root .env}
    ports:
      - "127.0.0.1:5434:5432"
```

- [compose.version2.yaml](<../../compose.version2.yaml#L2-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `backend.build`; layer: Deployment; dòng 2–4.

  Override chọn build context của backend V2 khi chạy Compose.

```yaml
services:
  backend:
    build: ./backend/version2
```

### Câu hỏi nối tiếp và đáp án

Xóa container có xóa dữ liệu không? → Named volume thường còn; down -v có thể xóa volume nên không dùng tùy tiện.

### Cần tránh khi trả lời

Không nhầm image, container và volume.

<a id="q017"></a>

## Q017. Kiến trúc tổng thể của OfficeHours là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, browser tương tác với Next.js; các API có xác thực đi qua BFF rồi tới một Spring Boot V2 và PostgreSQL. SMTP phục vụ email, còn thông báo trong ứng dụng lưu ở database và truyền qua SSE. Đây là một backend modular monolith, không phải mỗi Maven module là một microservice.

### Giải thích để hiểu

[Source/configuration] Một JAR Web khởi động các modules cùng process; calls Application/Infrastructure là calls trong JVM. Có nhiều container do tách runtime/DB/mail không đồng nghĩa business microservices. BFF thêm trách nhiệm cookie/refresh và che token khỏi JavaScript browser, nhưng cũng thêm điểm có thể lỗi.

### Source Code Evidence

- [compose.yaml](<../../compose.yaml#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `services / volumes`; layer: Deployment; dòng 3–10.

  Cấu hình PostgreSQL/volume là cơ sở đọc môi trường demo; không phải chứng nhận backup.

```yaml
  postgres:
    image: postgres:18
    environment:
      POSTGRES_DB: officehours_demo
      POSTGRES_USER: officehours
      POSTGRES_PASSWORD: ${COMPOSE_DB_PASSWORD:?Run scripts/setup.ps1 or create the root .env}
    ports:
      - "127.0.0.1:5434:5432"
```

- [backend/version2/pom.xml](<../../backend/version2/pom.xml#L15-L22>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `properties / modules`; layer: Maven configuration; dòng 15–22.

  POM xác định Java target và cấu trúc build; không đồng nhất target với JDK đang cài.

```xml
        <java.version>17</java.version>
    </properties>
    <modules>
        <module>domain</module>
        <module>application</module>
        <module>infrastructure</module>
        <module>web</module>
    </modules>
```

- [frontend/app/api/auth/office-hours/[...path]/route.ts](<../../frontend/app/api/auth/office-hours/[...path]/route.ts#L40-L52>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `forward`; layer: Frontend BFF; dòng 40–52.

  Catch-all áp allowlist/kiểm request trước forward; không phải proxy tùy ý mọi đường dẫn.

```typescript
async function forward(request: Request, context: Context) {
  const { path: segments } = await context.params;
  const path = `/${segments.map(encodeURIComponent).join("/")}`;
  if (!routes[request.method]?.some((pattern) => pattern.test(path))) {
    return NextResponse.json({ status: 404, code: 1002, error: "RESOURCE_NOT_FOUND", message: "Unknown endpoint." }, { status: 404 });
  }
  try {
    const url = new URL(request.url);
    if (request.method !== "GET") {
      if (!isSameOriginRequest(request)) {
        return NextResponse.json({ status: 403, code: 3003, error: "ACCESS_DENIED", message: "Invalid request origin." }, { status: 403 });
      }
    }
```

### Câu hỏi nối tiếp và đáp án

Domain có server và port riêng không? → Không, nó là module thư viện được Web dùng trong một ứng dụng.

### Cần tránh khi trả lời

Không vẽ frontend đồng thời gọi nhiều backend cho bản bảo vệ V2.

<a id="q018"></a>

## Q018. Bốn layer V2 có trách nhiệm gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Domain chứa model và rule độc lập framework; Application điều phối use cases và khai báo ports; Infrastructure thực hiện persistence, transaction và các tích hợp; Web xử lý HTTP, xác thực transport và composition. Luồng confirm thể hiện rõ: controller tạo identity, ConfirmBooking điều phối, BookingConfirmation kiểm rule, gateway khóa và ghi PostgreSQL.

### Giải thích để hiểu

[Source] Không phải mọi rule đã dồn vào rich domain model: nhiều rule còn nằm trong Application services. “Domain thuần” nghĩa không phụ thuộc Spring/JPA theo boundary đang kiểm, không có nghĩa zero dependencies vì vẫn dùng Lombok khi compile. Luồng dependency compile hướng vào trong khác thứ tự gọi lúc runtime.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java#L34-L45>)

  Lớp/tên khai báo: `BookingController`; method hoặc vị trí khai báo: `confirm`; layer: Web; dòng 34–45.

  HTTP confirm gọi ConfirmBooking, giúp mở đúng luồng đang được route tới.

```java
    @PostMapping("/bookings/{id}/confirm")
    public Map<String, Object> confirm(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) Reason request) {
        Identity identity;
        try {
            Object version = jwt.getClaim("ver");
            if (!(version instanceof Number) || jwt.getExpiresAt() == null)
                throw new AppException(AuthError.UNAUTHENTICATED);
            identity =
                    new Identity(
```

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java#L20-L28>)

  Lớp/tên khai báo: `ConfirmBooking`; method hoặc vị trí khai báo: `execute`; layer: Application; dòng 20–28.

  Use case điều phối identity, transaction và gateway cho luồng xác nhận thực tế.

```java
    public Map<String, Object> execute(Identity identity, UUID id, String reason) {
        return transactions.required(
                () -> {
                    ConfirmationContext context = gateway.lock(identity, id, clock.instant());
                    Instant now = clock.instant();
                    BookingConfirmation booking = context.getBooking();
                    booking.confirm(context.getActor(), context.getFacts(), now);
                    gateway.save(booking, context.getActor(), "CONFIRMED", reason, now);
                    for (BookingConfirmation competitor : context.getCompetitors()) {
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L94-L103>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `lock`; layer: Infrastructure; dòng 94–103.

  Gateway đọc/khóa dữ liệu trước quyết định, là điểm kiểm cơ chế đồng thời tại storage.

```java
        for (UUID user : locked.stream().sorted(Comparator.comparing(UUID::toString)).toList())
            jdbc.queryForList(
                    "select id from users where id=:id for no key update", Map.of("id", user));
        List<Map<String, Object>> users =
                jdbc.queryForList(
                        "select * from users where id=:id", Map.of("id", identity.getId()));
        Instant now = clock.instant();
        if (users.isEmpty()) throw new AppException(AuthError.UNAUTHENTICATED);
        Map<String, Object> user = users.get(0);
        if (!Boolean.TRUE.equals(user.get("is_active"))
```

### Câu hỏi nối tiếp và đáp án

Infrastructure gọi Domain có đảo chiều sai không? → Không; outer layer được phụ thuộc inner layer, còn inner layer gọi port do mình định nghĩa.

### Cần tránh khi trả lời

Không đánh đồng dependency direction và call direction.

<a id="q019"></a>

## Q019. Tại sao chia module thay vì viết mọi thứ trong controller?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, chia trách nhiệm giúp rule nghiệp vụ có thể đọc và kiểm thử riêng với HTTP hay SQL. Ví dụ ConfirmBooking phụ thuộc BookingGateway và Transactions, có thể thay bằng test double. Maven modules và boundary test làm phụ thuộc sai khó lọt hơn. Chi phí là nhiều wiring và abstraction hơn, nên em chỉ bảo vệ lợi ích có minh chứng, không coi nhiều module tự động tốt.

### Giải thích để hiểu

[Source + trade-off] Controller ít nghiệp vụ giúp thay cách giao tiếp mà giữ use case. Tuy nhiên DataAccess còn dùng operation string/Row, nên không đạt độc lập hoàn toàn với hình dạng dữ liệu persistence. Boundary test kiểm một tập phụ thuộc cấm, không chứng minh mọi quyết định phân tầng hợp lý.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java#L20-L28>)

  Lớp/tên khai báo: `ConfirmBooking`; method hoặc vị trí khai báo: `execute`; layer: Application; dòng 20–28.

  Use case điều phối identity, transaction và gateway cho luồng xác nhận thực tế.

```java
    public Map<String, Object> execute(Identity identity, UUID id, String reason) {
        return transactions.required(
                () -> {
                    ConfirmationContext context = gateway.lock(identity, id, clock.instant());
                    Instant now = clock.instant();
                    BookingConfirmation booking = context.getBooking();
                    booking.confirm(context.getActor(), context.getFacts(), now);
                    gateway.save(booking, context.getActor(), "CONFIRMED", reason, now);
                    for (BookingConfirmation competitor : context.getCompetitors()) {
```

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java#L9-L18>)

  Lớp/tên khai báo: `BookingGateway`; method hoặc vị trí khai báo: `port declarations`; layer: Application; dòng 9–18.

  Interface là hợp đồng Application cần; adapter cung cấp phần truy cập bên ngoài.

```java
public interface BookingGateway {
    ConfirmationContext lock(Identity identity, UUID bookingId, Instant now);

    void save(BookingConfirmation booking, Actor actor, String action, String reason, Instant now);

    void markSlotFull(UUID slotId);

    Map<String, Object> view(UUID bookingId);

    void publish(BookingConfirmation booking, Actor actor, Instant now);
```

- [backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java#L46-L54>)

  Lớp/tên khai báo: `ModuleBoundaryTest`; method hoặc vị trí khai báo: `domainAndApplicationCannotDependOnFrameworksOrOuterModules`; layer: Web tests; dòng 46–54.

  Test kiểm ranh giới dependency bằng bytecode; chỉ có ý nghĩa trong phạm vi rule đã viết.

```java
    void domainAndApplicationCannotDependOnFrameworksOrOuterModules() throws Exception {
        var forbidden =
                Pattern.compile(
                        "org/springframework/|jakarta/persistence/|org/hibernate/|java/sql/|org/postgresql/|eiu/officehours/(?:v2/)?(?:infrastructure|web)/");
        for (Class<?> module : List.of(User.class, BookingService.class)) {
            for (Bytecode file : classes(module)) {
                String bytes = new String(file.bytes(), StandardCharsets.ISO_8859_1);
                assertFalse(
                        forbidden.matcher(bytes).find(),
```

### Câu hỏi nối tiếp và đáp án

Với ứng dụng nhỏ có over-engineering không? → Có thể; đánh đổi giữa học thuật, testability và chi phí bảo trì phải được thừa nhận.

### Cần tránh khi trả lời

Không khẳng định toàn bộ V2 là Clean Architecture hoàn hảo.

<a id="q020"></a>

## Q020. Một request đi từ frontend đến backend như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, với booking, BookSlotModal gọi officeHoursFetch tới route BFF trong /api/auth/office-hours. BFF kiểm endpoint được phép, origin của request ghi, đọc cookie và gắn bearer token khi gọi Spring. Security kiểm token/tài khoản, controller gọi Application service, rồi ports/adapters truy cập PostgreSQL. Response hoặc lỗi được BFF trả lại UI.

### Giải thích để hiểu

[Source] Đây là flow API browser có xác thực, không phải mọi request trang/static asset. Controller create dùng identity được chuyển từ Jwt; confirm có controller và use case riêng. Nếu backend không phản hồi, BFF chuyển lỗi kết nối thành 502; không được coi 502 là lỗi validation nghiệp vụ.

### Source Code Evidence

- [frontend/components/dashboard/BookSlotModal.tsx](<../../frontend/components/dashboard/BookSlotModal.tsx#L27-L36>)

  Lớp/tên khai báo: `BookSlotModal`; method hoặc vị trí khai báo: `submit`; layer: Frontend; dòng 27–36.

  Submit lấy dữ liệu UI và gọi API booking; không thực hiện transaction database trong browser.

```tsx
  async function submit(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    const emails = participantEmails.split(/[\n,;]/).map((email) => email.trim()).filter(Boolean);
    const body = { slotId: slot.id, topic: topic.trim() || null, ...(emails.length ? { participantEmails: emails } : {}) };
    retry.current = submissionKey(retry.current, body);
    try {
      const booking = await officeHoursFetch<LiveBooking>(emails.length ? "/bookings/group" : "/bookings", { method: "POST", body, idempotencyKey: retry.current.key });
      setSubmitted(booking); onBooked(booking);
    } catch (failure) {
```

- [frontend/lib/office-hours/api.ts](<../../frontend/lib/office-hours/api.ts#L19-L27>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `officeHoursFetch`; layer: Frontend; dòng 19–27.

  Frontend helper gọi BFF và chuyển lỗi thành thông tin cho UI.

```typescript
export async function officeHoursFetch<T>(path: string, options: { method?: string; body?: unknown; signal?: AbortSignal; idempotencyKey?: string; locale?: string } = {}): Promise<T> {
  const response = await fetch(`/api/auth/office-hours${path}`, {
    method: options.method ?? "GET", signal: options.signal, cache: "no-store", credentials: "same-origin",
    headers: { "Content-Type": "application/json", ...(options.idempotencyKey ? { "Idempotency-Key": options.idempotencyKey } : {}), ...(options.locale ? { "Accept-Language": options.locale } : {}) },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as ProblemDetail | null;
    const error = new OfficeHoursApiError(response.status, problem);
```

- [frontend/app/api/auth/office-hours/[...path]/route.ts](<../../frontend/app/api/auth/office-hours/[...path]/route.ts#L40-L52>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `forward`; layer: Frontend BFF; dòng 40–52.

  Catch-all áp allowlist/kiểm request trước forward; không phải proxy tùy ý mọi đường dẫn.

```typescript
async function forward(request: Request, context: Context) {
  const { path: segments } = await context.params;
  const path = `/${segments.map(encodeURIComponent).join("/")}`;
  if (!routes[request.method]?.some((pattern) => pattern.test(path))) {
    return NextResponse.json({ status: 404, code: 1002, error: "RESOURCE_NOT_FOUND", message: "Unknown endpoint." }, { status: 404 });
  }
  try {
    const url = new URL(request.url);
    if (request.method !== "GET") {
      if (!isSameOriginRequest(request)) {
        return NextResponse.json({ status: 403, code: 3003, error: "ACCESS_DENIED", message: "Invalid request origin." }, { status: 403 });
      }
    }
```

- [frontend/lib/auth/bff.ts](<../../frontend/lib/auth/bff.ts#L51-L62>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `authenticatedFetch`; layer: Frontend BFF; dòng 51–62.

  Wrapper xử lý access token, phản hồi 401 và thử refresh theo logic BFF.

```typescript
export async function authenticatedFetch<T>(path: string, options: { method?: string; body?: unknown; headers?: Record<string, string> } = {}): Promise<T> {
  let accessToken = await getAccessToken();
  if (accessToken) {
    try {
      return await apiFetch<T>(path, { ...options, accessToken, signal: AbortSignal.timeout(15_000) });
    } catch (error) {
      if (!(error instanceof ApiError) || error.status !== 401) throw error;
    }
  }
  const refreshed = await rotateSession();
  accessToken = refreshed.accessToken;
  try {
```

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/SecurityConfiguration.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/SecurityConfiguration.java#L30-L41>)

  Lớp/tên khai báo: `SecurityConfiguration`; method hoặc vị trí khai báo: `filterChain`; layer: Web; dòng 30–41.

  Filter chain thể hiện boundary xác thực/phân quyền HTTP của backend.

```java
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtDecoder decoder,
            JwtAuthenticationConverter converter,
            SecurityProblemHandler problems,
            @Qualifier("corsConfigurationSource") CorsConfigurationSource cors,
            Environment environment)
            throws Exception {
        http.cors(config -> config.configurationSource(cors))
                // Backend xác thực bằng Authorization: Bearer, không dùng cookie để xác thực.
                // Nếu sau này nhận auth cookie trực tiếp ở backend, phải xem lại bảo vệ CSRF.
                .csrf(AbstractHttpConfigurer::disable)
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L79-L91>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `createRequest`; layer: Application; dòng 79–91.

  CreateRequest thực hiện kiểm quyền/dữ liệu và tạo booking; không đồng nghĩa tự xác nhận.

```java
    private BookingResponse createRequest(
            AccessIdentity jwt,
            UUID slotId,
            String topic,
            List<String> emails,
            boolean group,
            String key,
            String hash) {
        BookingResponse replay = replay(jwt, key, hash, false);
        if (replay != null) return replay;
        UUID lecturerId = slotLecturer(slotId);
        Map<String, UUID> resolved = resolveEmails(emails, actorId(jwt));
        List<UUID> ids = new ArrayList<>(resolved.values());
```

### Câu hỏi nối tiếp và đáp án

BFF có thay backend authorization không? → Không; backend vẫn kiểm role/owner kể cả request gọi trực tiếp.

### Cần tránh khi trả lời

Khi trace, phân biệt route handler của Next và controller của Spring.

<a id="q021"></a>

## Q021. Backend làm việc với database qua ORM hay SQL trực tiếp?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, V2 có cả hai. Repository adapters dùng Spring Data/JPA với mapping XML cho domain model; các truy vấn đặc thù dùng JdbcDataAccess/QueryCatalog, riêng confirmation dùng JdbcBookingGateway. Vì vậy em không nói toàn bộ persistence đều do ORM tự sinh SQL. Chọn cách nào tùy truy vấn và yêu cầu lock, nhưng phải cùng transaction khi xử lý một nghiệp vụ.

### Giải thích để hiểu

[Source] DataAccess nhận tên operation và parameters, adapter lấy SQL từ catalog. NamedParameterJdbcTemplate trong gateway bind values và thực hiện row/advisory locks. ORM XML mô tả field/relationship của POJO. Kiểm consistency khi trộn JDBC/JPA cần chú ý flush và persistence context; source đã có explicit flush ở một số luồng.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/BookingRepositoryAdapter.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/BookingRepositoryAdapter.java#L13-L20>)

  Lớp/tên khai báo: `BookingRepositoryAdapter`; method hoặc vị trí khai báo: `class declaration`; layer: Infrastructure; dòng 13–20.

  Adapter chuyển hợp đồng port sang repository triển khai.

```java
public class BookingRepositoryAdapter implements BookingRepository {
    private final JpaBookingRepository delegate;

    public java.util.Optional<Booking> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Booking> findAll() {
```

- [backend/version2/infrastructure/src/main/resources/META-INF/officehours-orm.xml](<../../backend/version2/infrastructure/src/main/resources/META-INF/officehours-orm.xml#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `entity mapping`; layer: Infrastructure metadata; dòng 3–10.

  XML đặt ánh xạ ORM ở Infrastructure cho model; không có cơ sở nói mọi model đều có bản entity riêng.

```xml
  <entity class="eiu.officehours.domain.model.AllocationEvent" access="FIELD" metadata-complete="true">
    <table name="allocation_events" />
    <attributes>
      <id name="id">
        <column name="id" />
        <generated-value strategy="UUID" />
      </id>
      <many-to-one name="waitlistEntry" target-entity="eiu.officehours.domain.model.WaitlistEntry" fetch="LAZY" optional="false">
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JdbcDataAccess.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JdbcDataAccess.java#L44-L49>)

  Lớp/tên khai báo: `JdbcDataAccess`; method hoặc vị trí khai báo: `update`; layer: Infrastructure; dòng 44–49.

  Operation được tra trong catalog rồi bind parameters; phải review thêm các SQL cụ thể.

```java
    public int update(String op, Object... params) {
        return jdbc.update(QueryCatalog.sql(op), args(params));
    }

    public int update(String op, Map<String, ?> params) {
        return named.update(QueryCatalog.sql(op), args(params));
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L94-L103>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `lock`; layer: Infrastructure; dòng 94–103.

  Gateway đọc/khóa dữ liệu trước quyết định, là điểm kiểm cơ chế đồng thời tại storage.

```java
        for (UUID user : locked.stream().sorted(Comparator.comparing(UUID::toString)).toList())
            jdbc.queryForList(
                    "select id from users where id=:id for no key update", Map.of("id", user));
        List<Map<String, Object>> users =
                jdbc.queryForList(
                        "select * from users where id=:id", Map.of("id", identity.getId()));
        Instant now = clock.instant();
        if (users.isEmpty()) throw new AppException(AuthError.UNAUTHENTICATED);
        Map<String, Object> user = users.get(0);
        if (!Boolean.TRUE.equals(user.get("is_active"))
```

### Câu hỏi nối tiếp và đáp án

JPA có loại bỏ nhu cầu hiểu SQL không? → Không, đặc biệt với exclusion constraints, locking, indexes và execution plans.

### Cần tránh khi trả lời

Không mô tả hai bộ Domain/Persistence entity riêng khi source dùng cùng model được XML map.

<a id="q022"></a>

## Q022. Những Design Patterns nào có bằng chứng trong dự án?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, có Ports and Adapters ở BookingGateway/JdbcBookingGateway, Repository abstraction ở Application và adapter ở Infrastructure, và Dependency Injection tại composition. BFF là pattern ở ranh giới web. Engine có các nhánh policy nhưng em không gọi nó là Strategy classes theo nghĩa mỗi policy một object vì implementation hiện dùng tên policy và điều kiện.

### Giải thích để hiểu

[Source + phân loại] Pattern phải dựa vào cấu trúc và mục đích, không chỉ tên class. DTO là cách thiết kế dữ liệu qua boundary; MapStruct tạo mapping boilerplate. Việc dùng một class AllocationEngine với if/switch là lựa chọn thực tế, không cần gán thêm Factory/Observer nếu không có bằng chứng.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java#L9-L18>)

  Lớp/tên khai báo: `BookingGateway`; method hoặc vị trí khai báo: `port declarations`; layer: Application; dòng 9–18.

  Interface là hợp đồng Application cần; adapter cung cấp phần truy cập bên ngoài.

```java
public interface BookingGateway {
    ConfirmationContext lock(Identity identity, UUID bookingId, Instant now);

    void save(BookingConfirmation booking, Actor actor, String action, String reason, Instant now);

    void markSlotFull(UUID slotId);

    Map<String, Object> view(UUID bookingId);

    void publish(BookingConfirmation booking, Actor actor, Instant now);
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/BookingRepositoryAdapter.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/BookingRepositoryAdapter.java#L13-L20>)

  Lớp/tên khai báo: `BookingRepositoryAdapter`; method hoặc vị trí khai báo: `class declaration`; layer: Infrastructure; dòng 13–20.

  Adapter chuyển hợp đồng port sang repository triển khai.

```java
public class BookingRepositoryAdapter implements BookingRepository {
    private final JpaBookingRepository delegate;

    public java.util.Optional<Booking> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Booking> findAll() {
```

- [backend/version2/web/src/main/java/eiu/officehours/web/Wiring.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/Wiring.java#L29-L32>)

  Lớp/tên khai báo: `Wiring`; method hoặc vị trí khai báo: `confirm`; layer: Web; dòng 29–32.

  Bean wiring ghép use case với adapter thực thi.

```java
    ConfirmBooking confirm(Transactions tx, BookingGateway gateway, Clock clock) {
        return new ConfirmBooking(tx, gateway, clock);
    }
}
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L22-L36>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 22–36.

  Evaluate xác định candidate eligible và thứ tự trước khi chấm điểm.

```java
    public List<AllocationCandidateScore> evaluate(
            String name,
            JsonNode config,
            int seed,
            Instant now,
            List<AllocationCandidateInput> inputs) {
        JsonNode normalized = validator.normalize(name, config);
        List<AllocationCandidateInput> ranked = new ArrayList<>();
        for (AllocationCandidateInput input : inputs) if (input.isEligible()) ranked.add(input);
        // CẦN GIỮ: Date trong TS có độ chính xác milliseconds; UUID dùng chuỗi, không compareTo
        // UUID signed.
        ranked.sort(
                Comparator.comparingLong(
                                (AllocationCandidateInput c) -> c.getRequestedAt().toEpochMilli())
                        .thenComparing(c -> c.getWaitlistEntryId().toString()));
```

### Câu hỏi nối tiếp và đáp án

FCFS và HYBRID có class Strategy riêng không? → Không trong engine hiện tại; evaluate phân nhánh theo tên policy.

### Cần tránh khi trả lời

Không liệt kê pattern để làm câu trả lời có vẻ nhiều kiến thức.

<a id="q023"></a>

## Q023. Dự án áp dụng SOLID như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, ví dụ rõ nhất là Dependency Inversion: ConfirmBooking phụ thuộc port BookingGateway, adapter JDBC thực hiện port đó. Single Responsibility được thể hiện khi domain quyết định confirm còn adapter lo lưu và khóa. Em cũng thấy giới hạn: BookingService lớn, DataAccess rộng và policy dùng nhánh điều kiện, nên không nói mọi class đã đáp ứng đầy đủ năm nguyên tắc.

### Giải thích để hiểu

[Source + nhận định] SOLID là tiêu chí thiết kế, không phải checklist annotation. DIP giúp test use case bằng adapter giả; thay adapter vẫn phải giữ semantic lock/transaction. Open/Closed chưa hoàn toàn vì thêm policy phải sửa validator/engine. Nhận diện trade-off đáng tin hơn khẳng định mọi principle đều đạt.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java#L20-L28>)

  Lớp/tên khai báo: `ConfirmBooking`; method hoặc vị trí khai báo: `execute`; layer: Application; dòng 20–28.

  Use case điều phối identity, transaction và gateway cho luồng xác nhận thực tế.

```java
    public Map<String, Object> execute(Identity identity, UUID id, String reason) {
        return transactions.required(
                () -> {
                    ConfirmationContext context = gateway.lock(identity, id, clock.instant());
                    Instant now = clock.instant();
                    BookingConfirmation booking = context.getBooking();
                    booking.confirm(context.getActor(), context.getFacts(), now);
                    gateway.save(booking, context.getActor(), "CONFIRMED", reason, now);
                    for (BookingConfirmation competitor : context.getCompetitors()) {
```

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java#L9-L18>)

  Lớp/tên khai báo: `BookingGateway`; method hoặc vị trí khai báo: `port declarations`; layer: Application; dòng 9–18.

  Interface là hợp đồng Application cần; adapter cung cấp phần truy cập bên ngoài.

```java
public interface BookingGateway {
    ConfirmationContext lock(Identity identity, UUID bookingId, Instant now);

    void save(BookingConfirmation booking, Actor actor, String action, String reason, Instant now);

    void markSlotFull(UUID slotId);

    Map<String, Object> view(UUID bookingId);

    void publish(BookingConfirmation booking, Actor actor, Instant now);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java#L17-L30>)

  Lớp/tên khai báo: `AllocationPolicyValidator`; method hoặc vị trí khai báo: `normalize`; layer: Application; dòng 17–30.

  Validator chuẩn hóa policy, weights và giới hạn đầu vào.

```java
    public ObjectNode normalize(String name, JsonNode config) {
        if (name == null
                || !Set.of("FCFS", "NEED", "ROUND_ROBIN", "HYBRID").contains(name)
                || config == null
                || !config.isObject()) throw invalid();
        Set<String> allowed =
                switch (name) {
                    case "NEED" -> Set.of("needWeight", "waitTimeWeight");
                    case "HYBRID" -> Set.of("needWeight", "waitTimeWeight", "fairnessWeight");
                    case "ROUND_ROBIN" -> Set.of("maxPerWindow", "windowDays");
                    default -> Set.of();
                };
        for (String key : config.propertyNames()) if (!allowed.contains(key)) throw invalid();
        ObjectNode result = mapper.createObjectNode();
```

### Câu hỏi nối tiếp và đáp án

Thêm policy mới có phải sửa engine không? → Có trong thiết kế hiện tại; đây là điểm mở rộng cần cân nhắc nếu số policy tăng.

### Cần tránh khi trả lời

Không nhầm constructor injection với bằng chứng hệ thống hoàn toàn loosely coupled.

<a id="q024"></a>

## Q024. OOP được thể hiện ở đâu thay vì chỉ có các class chứa dữ liệu?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, BookingConfirmation giữ trạng thái và cung cấp confirm để chuyển trạng thái sau khi kiểm actor và facts. Caller không chỉ tùy tiện đổi status trong luồng này. Các interface như BookingGateway cho phép use case dùng nhiều implementation. Tuy vậy nhiều model khác chủ yếu chứa dữ liệu và rule nằm trong service, nên V2 có cả rich model và service-based logic.

### Giải thích để hiểu

[Source] Encapsulation ở confirm gắn phép chuyển PENDING sang CONFIRMED với invariant. Polymorphism được thể hiện qua interface/adapters, không bắt buộc tạo cây kế thừa sâu. Nếu bypass method bằng ghi SQL thì domain không bảo vệ được; vì vậy storage constraints vẫn cần.

### Source Code Evidence

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/port/BookingGateway.java#L9-L18>)

  Lớp/tên khai báo: `BookingGateway`; method hoặc vị trí khai báo: `port declarations`; layer: Application; dòng 9–18.

  Interface là hợp đồng Application cần; adapter cung cấp phần truy cập bên ngoài.

```java
public interface BookingGateway {
    ConfirmationContext lock(Identity identity, UUID bookingId, Instant now);

    void save(BookingConfirmation booking, Actor actor, String action, String reason, Instant now);

    void markSlotFull(UUID slotId);

    Map<String, Object> view(UUID bookingId);

    void publish(BookingConfirmation booking, Actor actor, Instant now);
```

### Câu hỏi nối tiếp và đáp án

Có cần inheritance mới gọi là OOP không? → Không; encapsulation, abstraction và polymorphism qua interface đã là các yếu tố quan trọng.

### Cần tránh khi trả lời

Không gọi mọi Lombok data class là rich domain model.

<a id="q025"></a>

## Q025. Những nhóm bảng quan trọng của database là gì?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, nhóm danh tính gồm users và tokens; nhóm lịch gồm semesters, schedule_entries, availability và slots; nhóm nghiệp vụ gồm bookings, participants, recurring và meeting_records. Ngoài ra có waitlist/allocation audit, notifications/deliveries và research snapshots. Em dùng Flyway migrations làm bằng chứng schema hiện hành vì ERD/báo cáo có thể phản ánh baseline cũ.

### Giải thích để hiểu

[Source] Bookings liên kết slot, student, semester và lecturer; V19 bổ sung booking_commitments để biểu diễn lịch của mọi participant. Các bảng audit lưu quyết định và input nhằm truy vết, không thay bảng business state. Tên/quan hệ cuối phải đọc tất cả migrations, không chỉ V5.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/resources/db/migration/V2__identity_and_semesters.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V2__identity_and_semesters.sql#L6-L15>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL users`; layer: Database migration; dòng 6–15.

  DDL users thể hiện cấu trúc dữ liệu tài khoản, không thay quy trình xác minh danh tính.

```sql
CREATE TABLE users (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email           citext NOT NULL UNIQUE,      -- requires citext extension; else use LOWER(email) unique index
    password_hash   text NOT NULL,                -- bcrypt/argon2, never plaintext (NFR-4)
    full_name       varchar(150) NOT NULL,
    role            user_role NOT NULL,
    department      varchar(100),
    notification_prefs jsonb NOT NULL DEFAULT '{"bookingConfirmed":true,"bookingDeclined":true,"waitlistOffer":true,"reminders":true}',
    is_active       boolean NOT NULL DEFAULT true, -- soft-delete flag
    created_at      timestamptz NOT NULL DEFAULT now(),
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql#L23-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL bookings`; layer: Database migration; dòng 23–32.

  DDL là nguồn kiểm trạng thái, foreign key và ràng buộc booking; đọc toàn migration để thấy trigger.

```sql
CREATE TABLE bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE RESTRICT,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    status          booking_status NOT NULL DEFAULT 'PENDING',
    is_group        boolean NOT NULL DEFAULT false,
    topic           varchar(255),
    time_range      tstzrange NOT NULL,     -- denormalized copy of the slot's [start_at, end_at) for the EXCLUDE constraint
    decline_reason  varchar(255),
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

### Câu hỏi nối tiếp và đáp án

ERD cũ thiếu booking_commitments thì dựa vào đâu? → Migrations là nguồn thực thi; ghi rõ ERD cần đồng bộ, không sửa số liệu trong lúc trả lời.

### Cần tránh khi trả lời

Không gọi diagram hiện có là schema cuối nếu chưa đối chiếu.

<a id="q026"></a>

## Q026. Quan hệ giữa slot, booking và participant là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, slot là khung giờ của giảng viên; nhiều booking PENDING có thể cùng tham chiếu nó. Mỗi booking có một owner student; booking nhóm bổ sung thành viên qua booking_participants. Capacity là số người trong một cuộc hẹn nhóm, không có nghĩa một slot capacity bốn cho phép bốn cuộc hẹn độc lập cùng được confirmed.

### Giải thích để hiểu

[Source] Bảng participants có khóa ghép booking_id/student_id. Domain confirm kiểm số students trong facts với capacity và từ chối khi slot đã có confirmed booking. V19 tạo commitment cho lecturer, owner và members; UNION loại người trùng. Điều này giải thích sự khác nhau giữa số request và số cuộc hẹn được xác nhận.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql#L23-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL bookings`; layer: Database migration; dòng 23–32.

  DDL là nguồn kiểm trạng thái, foreign key và ràng buộc booking; đọc toàn migration để thấy trigger.

```sql
CREATE TABLE bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE RESTRICT,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    status          booking_status NOT NULL DEFAULT 'PENDING',
    is_group        boolean NOT NULL DEFAULT false,
    topic           varchar(255),
    time_range      tstzrange NOT NULL,     -- denormalized copy of the slot's [start_at, end_at) for the EXCLUDE constraint
    decline_reason  varchar(255),
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L29-L40>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 29–40.

  Biểu thức availability cho thấy các điều kiện phải đồng thời thỏa khi xác nhận.

```java
        boolean available =
                "OPEN".equals(facts.getSlotStatus())
                        && facts.isLecturerActive()
                        && "LECTURER".equals(facts.getLecturerRole())
                        && facts.getStudents().size() <= facts.getCapacity()
                        && !startAt.isBefore(facts.getSemesterStart())
                        && !endAt.isAfter(facts.getSemesterEnd())
                        && !facts.isHeld()
                        && !(facts.isBlocked() && !facts.isAdded())
                        && !facts.isBusy();
        if (!startAt.isAfter(now) || !available) throw new AppException(SlotError.SLOT_UNAVAILABLE);
        if (facts.isStudentsBusy()) throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L20-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `sync_booking_commitments`; layer: Database migration; dòng 20–32.

  Function đồng bộ commitments khi dữ liệu booking thay đổi trong transaction.

```sql
CREATE FUNCTION sync_booking_commitments(target uuid) RETURNS void LANGUAGE plpgsql AS $$
DECLARE appointment bookings%ROWTYPE;
BEGIN
    -- NO KEY UPDATE serializes membership changes without fighting FK KEY SHARE locks.
    SELECT * INTO appointment FROM bookings WHERE id=target FOR NO KEY UPDATE;
    DELETE FROM booking_commitments WHERE booking_id=target;
    IF appointment.id IS NOT NULL AND appointment.status='CONFIRMED' THEN
        INSERT INTO booking_commitments(booking_id,user_id,time_range)
        SELECT target,people.user_id,appointment.time_range FROM (
            SELECT appointment.student_id AS user_id UNION SELECT appointment.lecturer_id
            UNION SELECT p.student_id FROM booking_participants p WHERE p.booking_id=target
        ) people ORDER BY people.user_id::text;
    END IF;
```

### Câu hỏi nối tiếp và đáp án

Owner có luôn nằm trong participants không? → Không cần; owner ở bookings.student_id, queries hợp owner và members.

### Cần tránh khi trả lời

Không chỉ đếm rows participants khi tính group size.

<a id="q027"></a>

## Q027. Primary key và foreign key bảo vệ dữ liệu gì trong dự án?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, primary key định danh duy nhất một record; foreign key bảo đảm record tham chiếu tồn tại. Booking có UUID riêng và tham chiếu slot/user/semester; participants dùng cặp booking_id/student_id làm khóa để tránh cùng người lặp trong cùng nhóm. Nhưng UUID khó đoán không thay quyền truy cập, và foreign key không tự ngăn trùng giờ.

### Giải thích để hiểu

[Source + lý thuyết] ON DELETE RESTRICT/CASCADE có tác động khác nhau: không được suy ra mọi xóa user đều xóa sạch dữ liệu liên quan. Exclusion constraint là một lớp riêng cho thời gian. FK giúp chống orphan records; ownership check giúp chống đọc/ghi dữ liệu người khác.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V5__bookings_and_attendance.sql#L23-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL bookings`; layer: Database migration; dòng 23–32.

  DDL là nguồn kiểm trạng thái, foreign key và ràng buộc booking; đọc toàn migration để thấy trigger.

```sql
CREATE TABLE bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE RESTRICT,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    status          booking_status NOT NULL DEFAULT 'PENDING',
    is_group        boolean NOT NULL DEFAULT false,
    topic           varchar(255),
    time_range      tstzrange NOT NULL,     -- denormalized copy of the slot's [start_at, end_at) for the EXCLUDE constraint
    decline_reason  varchar(255),
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

### Câu hỏi nối tiếp và đáp án

UUID có đủ chống IDOR không? → Không; biết UUID vẫn phải qua backend ownership check.

### Cần tránh khi trả lời

Không nhầm tính duy nhất, tính tham chiếu và quyền truy cập.

<a id="q028"></a>

## Q028. REST API trong OfficeHours được tổ chức ra sao?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, API dùng HTTP và JSON, với resource như bookings, users và semesters; GET đọc, POST tạo hoặc thực hiện một action, PATCH cập nhật. Một số URL như /bookings/{id}/confirm biểu diễn nghiệp vụ nên không nên mô tả REST ở mức thuần lý thuyết tuyệt đối. Context path chung là /api/v1, còn BFF browser có đường dẫn riêng.

### Giải thích để hiểu

[Source] Controller annotations xác định method/path và DTO. `/api/v1` là prefix transport hiện có, không phải version Maven artifact. BFF không pass-through mọi status nguyên xi mà tính status cho nhiều route, nên contract tests cần kiểm cả backend và BFF. Auth errors và validation errors được chuẩn hóa riêng.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/controller/BookingController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/controller/BookingController.java#L22-L27>)

  Lớp/tên khai báo: `BookingController`; method hoặc vị trí khai báo: `create`; layer: Web; dòng 22–27.

  Controller khai báo các dependency phục vụ HTTP booking; cần đi tiếp vào service để thấy nghiệp vụ.

```java
public class BookingController {
    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
```

- [backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java#L34-L45>)

  Lớp/tên khai báo: `BookingController`; method hoặc vị trí khai báo: `confirm`; layer: Web; dòng 34–45.

  HTTP confirm gọi ConfirmBooking, giúp mở đúng luồng đang được route tới.

```java
    @PostMapping("/bookings/{id}/confirm")
    public Map<String, Object> confirm(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) Reason request) {
        Identity identity;
        try {
            Object version = jwt.getClaim("ver");
            if (!(version instanceof Number) || jwt.getExpiresAt() == null)
                throw new AppException(AuthError.UNAUTHENTICATED);
            identity =
                    new Identity(
```

- [frontend/app/api/auth/office-hours/[...path]/route.ts](<../../frontend/app/api/auth/office-hours/[...path]/route.ts#L40-L52>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `forward`; layer: Frontend BFF; dòng 40–52.

  Catch-all áp allowlist/kiểm request trước forward; không phải proxy tùy ý mọi đường dẫn.

```typescript
async function forward(request: Request, context: Context) {
  const { path: segments } = await context.params;
  const path = `/${segments.map(encodeURIComponent).join("/")}`;
  if (!routes[request.method]?.some((pattern) => pattern.test(path))) {
    return NextResponse.json({ status: 404, code: 1002, error: "RESOURCE_NOT_FOUND", message: "Unknown endpoint." }, { status: 404 });
  }
  try {
    const url = new URL(request.url);
    if (request.method !== "GET") {
      if (!isSameOriginRequest(request)) {
        return NextResponse.json({ status: 403, code: 3003, error: "ACCESS_DENIED", message: "Invalid request origin." }, { status: 403 });
      }
    }
```

### Câu hỏi nối tiếp và đáp án

PUT và PATCH khác nhau thế nào? → Lý thuyết PUT thay thế representation, PATCH cập nhật một phần; phải theo endpoint thực tế, không tự suy luận route chưa có.

### Cần tránh khi trả lời

Không gọi mọi POST là tạo resource mới.

<a id="q029"></a>

## Q029. Hệ thống bảo đảm tính toàn vẹn dữ liệu bằng những lớp nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, frontend hỗ trợ nhập liệu, backend validate DTO và rule nghiệp vụ, transaction giữ các bước ghi cùng nhau, còn PostgreSQL áp dụng khóa ngoại, unique/check và exclusion constraint. Ví dụ confirm vừa đổi booking vừa ghi audit/outbox; V19 vẫn chặn overlap nếu kiểm tra phía application bị bỏ qua. Không một lớp đơn lẻ thay thế tất cả lớp còn lại.

### Giải thích để hiểu

[Source] Bean validation xử lý hình dạng/dải giá trị, domain xử lý trạng thái/quyền, storage giữ invariant dưới cạnh tranh. Transaction rollback không đảm bảo một quyết định SELECT trước đó còn đúng nếu thiếu locks/constraints. Cần kiểm error mapping để constraint conflict không thành stack trace cho client.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java#L15-L23>)

  Lớp/tên khai báo: `BookingCreateRequest`; method hoặc vị trí khai báo: `validation fields`; layer: Application; dòng 15–23.

  Bean Validation giới hạn request trước khi service kiểm nghiệp vụ.

```java
public class BookingCreateRequest {
    @NotNull private UUID slotId;

    @Size(max = 255)
    private String topic;

    @Size(max = 0, message = "Group creation is available in P11")
    private List<String> participantEmails;
}
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/UseCaseTransactions.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/UseCaseTransactions.java#L40-L52>)

  Lớp/tên khai báo: `UseCaseTransactions`; method hoặc vị trí khai báo: `attribute`; layer: Infrastructure; dòng 40–52.

  Transaction attributes quyết định rollback và propagation.

```java
    private static TransactionAttribute attribute(UnitOfWork annotation) {
        if (annotation == null) return null;
        RuleBasedTransactionAttribute result = new RuleBasedTransactionAttribute();
        result.setReadOnly(annotation.readOnly());
        result.setPropagationBehaviorName("PROPAGATION_" + annotation.propagation().name());
        result.setIsolationLevelName("ISOLATION_" + annotation.isolation().name());
        result.setRollbackRules(
                Arrays.stream(annotation.noRollbackFor())
                        .map(type -> (RollbackRuleAttribute) new NoRollbackRuleAttribute(type))
                        .toList());
        return result;
    }
}
```

### Câu hỏi nối tiếp và đáp án

Nếu nhập đúng kiểu nhưng trùng giờ thì sao? → DTO có thể hợp lệ; domain/storage vẫn từ chối vì invariant.

### Cần tránh khi trả lời

Không nói @Transactional tự giải quyết race condition.

<a id="q030"></a>

## Q030. Authentication và authorization khác nhau thế nào?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, authentication xác minh người gửi request, ở đây thông qua JWT hợp lệ và tài khoản hiện tại. Authorization quyết định người đó được thực hiện hành động lên tài nguyên nào. Một JWT của student có thể hợp lệ nhưng không đủ quyền truy cập research của admin hoặc confirm booking; lecturer đúng role cũng phải sở hữu cuộc hẹn.

### Giải thích để hiểu

[Source] JwtDecoder kiểm chữ ký/claims; CurrentAccountAuthorities đối chiếu trạng thái user; PreAuthorize và service/domain guards kiểm role/owner. HTTP 401 thường tương ứng chưa xác thực hợp lệ, 403 là không được phép, nhưng phải theo mapping cụ thể. Ẩn nút frontend chỉ phục vụ UX.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/JwtConfiguration.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/JwtConfiguration.java#L36-L45>)

  Lớp/tên khai báo: `JwtConfiguration`; method hoặc vị trí khai báo: `jwtDecoder`; layer: Web; dòng 36–45.

  Decoder cấu hình kiểm JWT; quyền hiện tại còn cần bước kiểm tài khoản.

```java
    public JwtDecoder jwtDecoder(SecretKey key, JwtProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

        // CẦN GIỮ: ngoài chữ ký phải kiểm đúng hệ thống phát hành, ứng dụng nhận và expiry.
        // Lambda ở đây là callback mà Spring gọi cho từng JWT, không phải nghiệp vụ ẩn.
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> validateAudience(jwt, properties);
        JwtClaimValidator<String> subjectValidator =
                new JwtClaimValidator<>(
                        "sub", value -> value != null && UUID_SUBJECT.matcher(value).matches());
```

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java#L29-L38>)

  Lớp/tên khai báo: `CurrentAccountAuthorities`; method hoặc vị trí khai báo: `convert`; layer: Web; dòng 29–38.

  Converter đối chiếu trạng thái user hiện tại khi tạo authorities.

```java
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        User user =
                userRepository
                        .findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
        if (!matches(user, jwt)) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }
```

- [backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java#L22-L29>)

  Lớp/tên khai báo: `ResearchController`; method hoặc vị trí khai báo: `controller authorization`; layer: Web; dòng 22–29.

  ADMIN guard của controller là kiểm quyền backend, không phải chỉ ẩn menu.

```java
@PreAuthorize("hasRole('ADMIN')")
public class ResearchController {
    private final ResearchService service;

    @PostMapping("/synthetic-demand")
    @ResponseStatus(HttpStatus.CREATED)
    public SyntheticDemandResponse generate(
            @AuthenticatedIdentity AccessIdentity jwt,
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

### Câu hỏi nối tiếp và đáp án

Token hợp lệ có đủ vào mọi API không? → Không, đó mới là bước nhận diện, còn quyền được kiểm sau.

### Cần tránh khi trả lời

Không đánh đồng login thành công với quyền admin.

<a id="q031"></a>

## Q031. JWT là gì và OfficeHours kiểm nó như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, JWT là token chứa claims được ký; payload không mặc nhiên được mã hóa. OfficeHours dùng HS256, kiểm issuer, audience, subject UUID, role và expiry. Sau đó hệ thống còn đọc user hiện tại để kiểm active, role và auth_version. Vì có bước này, access token hợp lệ về chữ ký vẫn có thể bị từ chối sau logout hay thay đổi tài khoản.

### Giải thích để hiểu

[Source + lý thuyết] TokenIssuer tạo sub/role/ver/iat/exp; JwtDecoder xác minh các điều kiện transport. AccountIdentity.matches đối chiếu phiên bản và role hiện tại. Secret HS256 cần giữ kín ở server. Không đưa dữ liệu nhạy cảm tùy tiện vào claims vì người giữ token có thể đọc payload.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/JwtConfiguration.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/JwtConfiguration.java#L36-L45>)

  Lớp/tên khai báo: `JwtConfiguration`; method hoặc vị trí khai báo: `jwtDecoder`; layer: Web; dòng 36–45.

  Decoder cấu hình kiểm JWT; quyền hiện tại còn cần bước kiểm tài khoản.

```java
    public JwtDecoder jwtDecoder(SecretKey key, JwtProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

        // CẦN GIỮ: ngoài chữ ký phải kiểm đúng hệ thống phát hành, ứng dụng nhận và expiry.
        // Lambda ở đây là callback mà Spring gọi cho từng JWT, không phải nghiệp vụ ẩn.
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> validateAudience(jwt, properties);
        JwtClaimValidator<String> subjectValidator =
                new JwtClaimValidator<>(
                        "sub", value -> value != null && UUID_SUBJECT.matcher(value).matches());
```

- [backend/version2/application/src/main/java/eiu/officehours/application/port/AccountIdentity.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/port/AccountIdentity.java#L8-L14>)

  Lớp/tên khai báo: `AccountIdentity`; method hoặc vị trí khai báo: `matches`; layer: Application; dòng 8–14.

  So sánh identity/version giải thích vì sao JWT chưa hết hạn vẫn có thể bị từ chối.

```java
    public static boolean matches(User user, AccessIdentity identity) {
        Object version = identity.getClaim("ver");
        return user.isActive()
                && version instanceof Number n
                && n.longValue() == user.getAuthVersion()
                && user.getRole().name().equals(identity.getClaimAsString("role"));
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L208-L218>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `createSession`; layer: Application; dòng 208–218.

  Tạo phiên nối refresh token lưu trữ với JWT phát hành.

```java
    private RefreshResponse createSession(User user) {
        String rawRefreshToken = randomTokenService.generateToken();
        RefreshToken refreshToken =
                RefreshToken.builder()
                        .user(user)
                        .tokenHash(randomTokenService.hashToken(rawRefreshToken))
                        .createdAt(clock.instant())
                        .expiresAt(clock.instant().plus(jwtProperties.getRefreshTtl()))
                        .build();
        refreshTokenRepository.save(refreshToken);

```

### Câu hỏi nối tiếp và đáp án

STATeless có nghĩa không truy vấn DB mỗi request không? → Không; Security không dùng HTTP session nhưng authorities vẫn kiểm user trong DB.

### Cần tránh khi trả lời

Không khẳng định JWT an toàn chỉ vì được Base64 hoặc ký.

<a id="q032"></a>

## Q032. Trình bày quy trình đăng nhập từ giao diện đến token?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, LoginForm gọi cơ chế auth của frontend; Route Handler /api/auth/login gửi payload tới Spring /auth/login. AuthService tìm user, khóa record, kiểm BCrypt và active rồi tạo access token cùng refresh token. BFF nhận tokens, lưu httpOnly cookies và chỉ trả user cho browser JavaScript. Nếu sai credentials, backend dùng thông báo chung.

### Giải thích để hiểu

[Source] Trường hợp email không tồn tại vẫn chạy phép kiểm với dummy hash để giảm khác biệt timing; đây không phải bảo đảm tuyệt đối chống dò tài khoản. Refresh token lưu hash ở DB, raw token trả qua BFF cookie. Controller/service/adapters thực hiện phần backend trong transaction.

### Source Code Evidence

- [frontend/app/(auth)/login/LoginForm.tsx](<../../frontend/app/(auth)/login/LoginForm.tsx#L40-L45>)

  Lớp/tên khai báo: `LoginForm`; method hoặc vị trí khai báo: `component`; layer: Frontend; dòng 40–45.

  Component nhận thao tác nhập liệu; đây chỉ là bước đầu trong trace đăng nhập.

```tsx
export default function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { login } = useAuth();
  const toast = useToast();
  const { t } = useI18n();
```

- [frontend/lib/auth/auth-context.tsx](<../../frontend/lib/auth/auth-context.tsx#L54-L65>)

  Lớp/tên khai báo: `AuthProvider`; method hoặc vị trí khai báo: `login`; layer: Frontend; dòng 54–65.

  AuthProvider nối form đăng nhập với BFF và cập nhật trạng thái UI.

```tsx
  const login = useCallback(async (payload: LoginPayload) => {
    const res = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      throw new Error(await readError(res, "Login failed"));
    }
    const data = await res.json();
    await refreshUser();
    return data.user as AuthUser;
```

- [frontend/app/api/auth/login/route.ts](<../../frontend/app/api/auth/login/route.ts#L6-L13>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `POST`; layer: Frontend BFF; dòng 6–13.

  Route BFF gọi backend và thiết lập phiên browser; cần đọc cả route để kiểm coverage Origin.

```typescript
export async function POST(request: Request) {
  try {
    const body = await request.json() as LoginPayload;
    const data = await apiFetch<LoginResponse>("/auth/login", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    await setSessionCookies(data);
    return NextResponse.json({ user: data.user });
  } catch (error) { return authErrorResponse(error, "Login failed. Please try again."); }
}
```

- [backend/version2/web/src/main/java/eiu/officehours/web/controller/AuthController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/controller/AuthController.java#L32-L35>)

  Lớp/tên khai báo: `AuthController`; method hoặc vị trí khai báo: `login`; layer: Web; dòng 32–35.

  Controller ánh xạ request đăng nhập sang AuthService.

```java
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L83-L92>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `login`; layer: Application; dòng 83–92.

  Đường login lấy/khóa tài khoản và kiểm mật khẩu trước tạo phiên.

```java
    public LoginResponse login(LoginRequest request) {
        Optional<UUID> userId = userRepository.findIdByEmailIgnoreCase(request.getEmail().strip());
        if (userId.isEmpty()) {
            matchesPassword(request.getPassword(), dummyPasswordHash);
            throw new AppException(AuthError.INVALID_CREDENTIALS);
        }

        // Chỉ lấy ID trước; đọc user sau khi khóa để không dùng dữ liệu mật khẩu/role cũ.
        User user =
                userRepository
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L208-L218>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `createSession`; layer: Application; dòng 208–218.

  Tạo phiên nối refresh token lưu trữ với JWT phát hành.

```java
    private RefreshResponse createSession(User user) {
        String rawRefreshToken = randomTokenService.generateToken();
        RefreshToken refreshToken =
                RefreshToken.builder()
                        .user(user)
                        .tokenHash(randomTokenService.hashToken(rawRefreshToken))
                        .createdAt(clock.instant())
                        .expiresAt(clock.instant().plus(jwtProperties.getRefreshTtl()))
                        .build();
        refreshTokenRepository.save(refreshToken);

```

- [frontend/lib/auth/session.ts](<../../frontend/lib/auth/session.ts#L14-L21>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `setSessionCookies`; layer: Frontend BFF; dòng 14–21.

  Cookie options xác nhận httpOnly, secure và SameSite tại BFF.

```typescript
  store.set(ACCESS_TOKEN_COOKIE, params.accessToken, {
    httpOnly: true,
    secure: isProd,
    sameSite: "lax",
    path: "/",
    maxAge: params.expiresIn,
  });

```

### Câu hỏi nối tiếp và đáp án

Tại sao response cho browser không có token? → BFF đã lưu cookie; UI chỉ cần user để hiển thị.

### Cần tránh khi trả lời

Không mở Network rồi chiếu giá trị cookie/token trong buổi bảo vệ.

### Gợi ý demo

Chỉ trình bày cấu trúc request/response đã che token; mở AuthService.login và session.ts.

<a id="q033"></a>

## Q033. Phân quyền theo role và ownership được thực thi ở đâu?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Web có Spring method security và các @PreAuthorize, nhưng quyền nghiệp vụ còn ở service/domain. ResearchController yêu cầu ADMIN; BookingService.requireViewer xác định ai được xem booking; BookingConfirmation yêu cầu đúng lecturer của booking. Do đó gọi trực tiếp backend vẫn phải qua kiểm quyền, không phụ thuộc menu UI.

### Giải thích để hiểu

[Source] Khi kiểm IDOR, phải xét list/detail/mutation/export chứ không chỉ một endpoint. Trả Map hay DTO không tự làm dữ liệu an toàn; query và mapping quyết định field được lộ. Một role hợp lệ không tự cấp quyền xem mọi object cùng loại.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/controller/ResearchController.java#L22-L29>)

  Lớp/tên khai báo: `ResearchController`; method hoặc vị trí khai báo: `controller authorization`; layer: Web; dòng 22–29.

  ADMIN guard của controller là kiểm quyền backend, không phải chỉ ẩn menu.

```java
@PreAuthorize("hasRole('ADMIN')")
public class ResearchController {
    private final ResearchService service;

    @PostMapping("/synthetic-demand")
    @ResponseStatus(HttpStatus.CREATED)
    public SyntheticDemandResponse generate(
            @AuthenticatedIdentity AccessIdentity jwt,
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L980-L988>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `requireViewer`; layer: Application; dòng 980–988.

  Guard kiểm quan hệ actor với booking, là bằng chứng ownership ngoài role.

```java
    private void requireViewer(User actor, Booking booking) {
        if (actor.getRole() == UserRole.ADMIN
                || actor.getId().equals(booking.getStudent().getId())
                || actor.getId().equals(booking.getSlot().getLecturer().getId())
                || participants.existsByBookingIdAndStudentId(booking.getId(), actor.getId()))
            return;
        throw new AppException(BookingError.BOOKING_NOT_FOUND);
    }

```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

### Câu hỏi nối tiếp và đáp án

Student đổi id booking trong URL thì sao? → Guard phải kiểm owner/member hoặc role cho phép; cần chạy negative test để chứng minh từng route.

### Cần tránh khi trả lời

Không nói đã pentest toàn bộ chỉ vì có guard trong source.

<a id="q034"></a>

## Q034. Mật khẩu và refresh token có được lưu plaintext không?

**Độ khó:** Easy · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, password được BCrypt hash qua PasswordHasher adapter. Refresh token là giá trị ngẫu nhiên, repository lưu hash để đối chiếu khi refresh, không lưu raw token như password thông thường. Hai cơ chế khác nhau: password ít entropy cần hash chậm có salt; token ngẫu nhiên đủ mạnh có thể dùng SHA-256 để tìm bản ghi.

### Giải thích để hiểu

[Source + lý thuyết] SecurityConfiguration tạo BCryptPasswordEncoder; AuthService dùng abstraction PasswordHasher. createSession lưu tokenHash, RandomTokenService.hashToken thực hiện hash. Không công bố hash thật hay raw token trong tài liệu ôn tập. Hashing là một chiều, khác encryption có khả năng giải mã.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/SecurityConfiguration.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/SecurityConfiguration.java#L112-L114>)

  Lớp/tên khai báo: `SecurityConfiguration`; method hoặc vị trí khai báo: `passwordEncoder`; layer: Web; dòng 112–114.

  Bean xác nhận BCrypt dùng cho mật khẩu.

```java
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L208-L218>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `createSession`; layer: Application; dòng 208–218.

  Tạo phiên nối refresh token lưu trữ với JWT phát hành.

```java
    private RefreshResponse createSession(User user) {
        String rawRefreshToken = randomTokenService.generateToken();
        RefreshToken refreshToken =
                RefreshToken.builder()
                        .user(user)
                        .tokenHash(randomTokenService.hashToken(rawRefreshToken))
                        .createdAt(clock.instant())
                        .expiresAt(clock.instant().plus(jwtProperties.getRefreshTtl()))
                        .build();
        refreshTokenRepository.save(refreshToken);

```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/RandomTokenService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/RandomTokenService.java#L22-L29>)

  Lớp/tên khai báo: `RandomTokenService`; method hoặc vị trí khai báo: `hashToken`; layer: Application; dòng 22–29.

  Refresh token ngẫu nhiên được hash trước khi lưu; cách này khác hash mật khẩu bằng BCrypt.

```java
    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
```

### Câu hỏi nối tiếp và đáp án

Tại sao không dùng SHA-256 thuần cho mật khẩu? → Nó quá nhanh đối với mật khẩu người dùng; BCrypt tăng chi phí dò offline.

### Cần tránh khi trả lời

Không gọi password hashing là mã hóa có thể giải mã.

<a id="q035"></a>

## Q035. Hệ thống bảo vệ dữ liệu cá nhân như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, nhóm hạn chế token khỏi JavaScript bằng httpOnly cookies, kiểm role/owner ở backend và trả dữ liệu qua response models. Raw PDF timetable được xử lý trong browser trước khi gửi các rows. Tuy vậy database vẫn chứa email, lịch và meeting notes, nên source hiện tại chưa đủ chứng minh có chính sách retention, consent hay tuân thủ đầy đủ yêu cầu bảo vệ dữ liệu.

### Giải thích để hiểu

[Source + rủi ro] Bảo vệ token không thay TLS, giới hạn truy cập database và log hygiene. Export research tổng hợp không đồng nghĩa mọi export/audit đều vô danh. Demo nên dùng dữ liệu tổng hợp và tránh chiếu cookie, .env hoặc thông tin cá nhân thật.

### Source Code Evidence

- [frontend/lib/auth/session.ts](<../../frontend/lib/auth/session.ts#L14-L21>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `setSessionCookies`; layer: Frontend BFF; dòng 14–21.

  Cookie options xác nhận httpOnly, secure và SameSite tại BFF.

```typescript
  store.set(ACCESS_TOKEN_COOKIE, params.accessToken, {
    httpOnly: true,
    secure: isProd,
    sameSite: "lax",
    path: "/",
    maxAge: params.expiresIn,
  });

```

- [frontend/components/dashboard/TimetableImport.tsx](<../../frontend/components/dashboard/TimetableImport.tsx#L76-L81>)

  Lớp/tên khai báo: `TimetableImport`; method hoặc vị trí khai báo: `PDF parsing flow`; layer: Frontend; dòng 76–81.

  Lời gọi parser cho thấy browser chuyển PDF thành rows trước khi gửi import.

```tsx
        const parsed = await parseTimetablePdf(file);
        results.push({
          fileName: file.name,
          rowCount: parsed.rows.length,
          metadata: parsed.metadata,
          rows: parsed.rows,
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L980-L988>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `requireViewer`; layer: Application; dòng 980–988.

  Guard kiểm quan hệ actor với booking, là bằng chứng ownership ngoài role.

```java
    private void requireViewer(User actor, Booking booking) {
        if (actor.getRole() == UserRole.ADMIN
                || actor.getId().equals(booking.getStudent().getId())
                || actor.getId().equals(booking.getSlot().getLecturer().getId())
                || participants.existsByBookingIdAndStudentId(booking.getId(), actor.getId()))
            return;
        throw new AppException(BookingError.BOOKING_NOT_FOUND);
    }

```

### Câu hỏi nối tiếp và đáp án

Có thể nói hệ thống không lưu dữ liệu cá nhân không? → Không; users, bookings và notes rõ ràng có dữ liệu cá nhân.

### Cần tránh khi trả lời

Không đưa ra kết luận pháp lý/compliance khi chưa đánh giá.

### Gợi ý demo

Trong pgAdmin chỉ SELECT tên bảng/cột hoặc dữ liệu demo đã kiểm tra.

<a id="q036"></a>

## Q036. Validation được thực hiện ở những đâu?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, frontend hỗ trợ người dùng nhập đúng; BFF giới hạn route/body; backend dùng DTO validation và rule nghiệp vụ; PostgreSQL kiểm constraints. Ví dụ slotId có đúng UUID không là một lớp, user có được đặt slot đó không là lớp khác, và có overlap lúc commit không lại cần storage. Các lớp bổ sung nhau, không thể chỉ validate ở UI.

### Giải thích để hiểu

[Source] Catch-all BFF giới hạn body 1 MiB; BookingCreateRequest dùng annotations; BookingConfirmation kiểm role/status/capacity; V19 kiểm khoảng thời gian. Với JSON động như policy config, AllocationPolicyValidator whitelist tên field và kiểm weights. Client type không đủ thay validation runtime.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/dto/request/BookingCreateRequest.java#L15-L23>)

  Lớp/tên khai báo: `BookingCreateRequest`; method hoặc vị trí khai báo: `validation fields`; layer: Application; dòng 15–23.

  Bean Validation giới hạn request trước khi service kiểm nghiệp vụ.

```java
public class BookingCreateRequest {
    @NotNull private UUID slotId;

    @Size(max = 255)
    private String topic;

    @Size(max = 0, message = "Group creation is available in P11")
    private List<String> participantEmails;
}
```

- [frontend/app/api/auth/office-hours/[...path]/route.ts](<../../frontend/app/api/auth/office-hours/[...path]/route.ts#L40-L52>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `forward`; layer: Frontend BFF; dòng 40–52.

  Catch-all áp allowlist/kiểm request trước forward; không phải proxy tùy ý mọi đường dẫn.

```typescript
async function forward(request: Request, context: Context) {
  const { path: segments } = await context.params;
  const path = `/${segments.map(encodeURIComponent).join("/")}`;
  if (!routes[request.method]?.some((pattern) => pattern.test(path))) {
    return NextResponse.json({ status: 404, code: 1002, error: "RESOURCE_NOT_FOUND", message: "Unknown endpoint." }, { status: 404 });
  }
  try {
    const url = new URL(request.url);
    if (request.method !== "GET") {
      if (!isSameOriginRequest(request)) {
        return NextResponse.json({ status: 403, code: 3003, error: "ACCESS_DENIED", message: "Invalid request origin." }, { status: 403 });
      }
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java#L17-L30>)

  Lớp/tên khai báo: `AllocationPolicyValidator`; method hoặc vị trí khai báo: `normalize`; layer: Application; dòng 17–30.

  Validator chuẩn hóa policy, weights và giới hạn đầu vào.

```java
    public ObjectNode normalize(String name, JsonNode config) {
        if (name == null
                || !Set.of("FCFS", "NEED", "ROUND_ROBIN", "HYBRID").contains(name)
                || config == null
                || !config.isObject()) throw invalid();
        Set<String> allowed =
                switch (name) {
                    case "NEED" -> Set.of("needWeight", "waitTimeWeight");
                    case "HYBRID" -> Set.of("needWeight", "waitTimeWeight", "fairnessWeight");
                    case "ROUND_ROBIN" -> Set.of("maxPerWindow", "windowDays");
                    default -> Set.of();
                };
        for (String key : config.propertyNames()) if (!allowed.contains(key)) throw invalid();
        ObjectNode result = mapper.createObjectNode();
```

### Câu hỏi nối tiếp và đáp án

Client gửi field policy không biết thì sao? → normalize từ chối field ngoài tập allowed của policy.

### Cần tránh khi trả lời

Không gọi mọi validation failure là lỗi database.

<a id="q037"></a>

## Q037. Lỗi được xử lý và hiển thị như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, backend dùng exception nghiệp vụ và mapping sang HTTP problem response; BFF giữ lỗi có cấu trúc khi backend trả được, còn lỗi kết nối chuyển thành thông báo backend unavailable. Frontend đọc problem để hiển thị, không cần biết stack trace Java. Em phân biệt lỗi người dùng, lỗi quyền, conflict và lỗi hạ tầng để giải thích đúng.

### Giải thích để hiểu

[Source] authErrorResponse xử lý ApiError/SyntaxError/unknown; unknown thành 502. GlobalExceptionHandler chịu trách nhiệm HTTP mapping phía Spring. Cần review rằng response không lộ SQL/credentials. Lỗi 409 có thể vẫn commit trạng thái hết hạn offer nếu use case cố ý noRollbackFor, nên status lỗi không luôn đồng nghĩa không có thay đổi nào.

### Source Code Evidence

- [backend/version2/web/src/main/java/eiu/officehours/web/error/GlobalExceptionHandler.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/error/GlobalExceptionHandler.java#L38-L49>)

  Lớp/tên khai báo: `GlobalExceptionHandler`; method hoặc vị trí khai báo: `exception handlers`; layer: Web; dòng 38–49.

  Handler chuyển lỗi thành response; frontend BFF có thể ánh xạ tiếp.

```java
public class GlobalExceptionHandler {
    private final ProblemFactory problemFactory;

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiProblem> handleAppException(
            AppException exception, HttpServletRequest request) {
        return createResponse(exception.getErrorCode(), request, exception.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiProblem> handleBodyValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
```

- [frontend/lib/auth/bff.ts](<../../frontend/lib/auth/bff.ts#L51-L62>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `authenticatedFetch`; layer: Frontend BFF; dòng 51–62.

  Wrapper xử lý access token, phản hồi 401 và thử refresh theo logic BFF.

```typescript
export async function authenticatedFetch<T>(path: string, options: { method?: string; body?: unknown; headers?: Record<string, string> } = {}): Promise<T> {
  let accessToken = await getAccessToken();
  if (accessToken) {
    try {
      return await apiFetch<T>(path, { ...options, accessToken, signal: AbortSignal.timeout(15_000) });
    } catch (error) {
      if (!(error instanceof ApiError) || error.status !== 401) throw error;
    }
  }
  const refreshed = await rotateSession();
  accessToken = refreshed.accessToken;
  try {
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java#L212-L225>)

  Lớp/tên khai báo: `WaitlistService`; method hoặc vị trí khai báo: `accept`; layer: Application; dòng 212–225.

  Accept kiểm offer và thực hiện nghiệp vụ trong transaction.

```java
    public BookingResponse accept(AccessIdentity jwt, UUID id, WaitlistOfferRequest request) {
        WaitlistEntry entry = lockOwned(jwt, id);
        version(entry, request);
        if (entry.getStatus() == WaitlistStatus.FULFILLED && entry.getFulfilledBookingId() != null)
            return bookingService.detail(jwt, entry.getFulfilledBookingId());
        if (entry.getStatus() == WaitlistStatus.EXPIRED) throw new WaitlistOfferExpiredException();
        requireOffered(entry);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        if (expired(entry, clock.instant())) {
            expire(entry, actor);
            throw new WaitlistOfferExpiredException();
        }
        BookingResponse booking = bookingService.acceptWaitlistOffer(entry, actor);
        entry.setStatus(WaitlistStatus.FULFILLED);
```

### Câu hỏi nối tiếp và đáp án

Tại sao backend unavailable là 502? → BFF đang đóng vai upstream client; không hoàn thành được request tới backend.

### Cần tránh khi trả lời

Không sửa status trên giấy thành 200 chỉ để UI dễ xử lý.

<a id="q038"></a>

## Q038. Nhóm có những loại kiểm thử nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, có unit tests cho allocation, metrics và domain confirmation; boundary tests cho dependency; integration tests với PostgreSQL/HTTP cho booking, auth, waitlist và research. Frontend có typecheck/build và shared allocation vectors. Em không đồng nhất sự tồn tại của tests với việc suite đã PASS; phải đọc kết quả chạy cụ thể.

### Giải thích để hiểu

[Source + historical verification] Domain tests dễ cô lập nhưng không thay kiểm locking/trigger thật. PostgreSQL integration quan trọng vì H2 không có cùng exclusion/JSONB semantics. Bản ghi 19/11 nêu V2 full package còn 201 errors do citext.dll bị policy hệ điều hành chặn; nhiệm vụ hiện tại không chạy lại suite.

### Source Code Evidence

- [backend/version2/web/src/test/java/eiu/officehours/AllocationEngineTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/AllocationEngineTest.java#L16-L23>)

  Lớp/tên khai báo: `AllocationEngineTest`; method hoặc vị trí khai báo: `allocation test class`; layer: Web tests; dòng 16–23.

  Class chứa các trường hợp kiểm engine; cần đọc test method và kết quả chạy để kết luận.

```java
class AllocationEngineTest {
    final ObjectMapper mapper = new ObjectMapper();
    final AllocationEngine engine = new AllocationEngine(new AllocationPolicyValidator(mapper));
    final Instant now = Instant.parse("2026-10-26T00:00:00Z");

    AllocationCandidateInput input(int id, int hours, Double days, int access) {
        UUID uuid = UUID.fromString("00000000-0000-0000-0000-" + String.format("%012d", id));
        return new AllocationCandidateInput(
```

- [backend/version2/web/src/test/java/eiu/officehours/ResearchMetricsTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/ResearchMetricsTest.java#L16-L23>)

  Lớp/tên khai báo: `ResearchMetricsTest`; method hoặc vị trí khai báo: `metrics test class`; layer: Web tests; dòng 16–23.

  Test chứa ví dụ tính metrics; không thay đánh giá trên dữ liệu thực tế.

```java
class ResearchMetricsTest {
    final ResearchMetricsService metrics = new ResearchMetricsService();
    final ObjectMapper mapper = new ObjectMapper();
    final ResearchSimulationService simulation =
            new ResearchSimulationService(
                    new AllocationEngine(new AllocationPolicyValidator(mapper)),
                    new AllocationPolicyValidator(mapper),
                    metrics);
```

- [backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java#L46-L54>)

  Lớp/tên khai báo: `ModuleBoundaryTest`; method hoặc vị trí khai báo: `domainAndApplicationCannotDependOnFrameworksOrOuterModules`; layer: Web tests; dòng 46–54.

  Test kiểm ranh giới dependency bằng bytecode; chỉ có ý nghĩa trong phạm vi rule đã viết.

```java
    void domainAndApplicationCannotDependOnFrameworksOrOuterModules() throws Exception {
        var forbidden =
                Pattern.compile(
                        "org/springframework/|jakarta/persistence/|org/hibernate/|java/sql/|org/postgresql/|eiu/officehours/(?:v2/)?(?:infrastructure|web)/");
        for (Class<?> module : List.of(User.class, BookingService.class)) {
            for (Bytecode file : classes(module)) {
                String bytes = new String(file.bytes(), StandardCharsets.ISO_8859_1);
                assertFalse(
                        forbidden.matcher(bytes).find(),
```

- [backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java#L31-L38>)

  Lớp/tên khai báo: `BookingDatabaseSafetyIntegrationTest`; method hoặc vị trí khai báo: `integration test class`; layer: Web tests; dòng 31–38.

  Class chứa kiểm thử tính toàn vẹn; sự tồn tại test không chứng minh lần chạy gần nhất PASS.

```java
class BookingDatabaseSafetyIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired JwtEncoder encoder;
    @LocalServerPort int port;
    UUID semester, teacher1, teacher2, student1, student2, member;
    List<UUID> users;

```

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

### Câu hỏi nối tiếp và đáp án

Mock repository có chứng minh chống race condition không? → Không; cần integration/concurrency test trên PostgreSQL thực.

### Cần tránh khi trả lời

Không báo coverage % hoặc tất cả tests đạt khi chưa có report tương ứng.

<a id="q039"></a>

## Q039. Làm sao đối chiếu hệ thống với yêu cầu?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, em dùng truy vết từ yêu cầu đến use case, endpoint và test/demo. Chẳng hạn yêu cầu không trùng giờ cần chỉ ra domain checks, database exclusion và concurrency test, chứ không chỉ screenshot lịch. API matrix giúp tìm endpoint; với yêu cầu chưa có kết quả chạy em ghi trạng thái chưa xác minh.

### Giải thích để hiểu

[Phương pháp + source] Acceptance criteria cần observable: actor nào, input gì, trạng thái trước/sau và lỗi mong đợi. Một test domain không chứng minh toàn BFF flow; một screenshot không chứng minh concurrency. Tài liệu cũ chứa dự kiến nên cần đối chiếu source V2 trước khi coi là requirement đã đáp ứng.

### Source Code Evidence

- [document/01-requirements/capstone-officehours-plan.md](<../../document/01-requirements/capstone-officehours-plan.md#L1-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Đề cương`; layer: Documentation; dòng 1–4.

  Đề cương là nguồn cho mục tiêu/phạm vi, không phải bằng chứng chức năng đã chạy đạt.

```text
# OfficeHours — University Office-Hours Scheduling Platform
### Capstone Project Planning Document

| | |
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

- [backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java#L31-L38>)

  Lớp/tên khai báo: `BookingDatabaseSafetyIntegrationTest`; method hoặc vị trí khai báo: `integration test class`; layer: Web tests; dòng 31–38.

  Class chứa kiểm thử tính toàn vẹn; sự tồn tại test không chứng minh lần chạy gần nhất PASS.

```java
class BookingDatabaseSafetyIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired JwtEncoder encoder;
    @LocalServerPort int port;
    UUID semester, teacher1, teacher2, student1, student2, member;
    List<UUID> users;

```

### Câu hỏi nối tiếp và đáp án

Một chức năng chạy demo một lần đã đủ chưa? → Chưa; phải thêm negative/boundary/concurrent cases tùy rủi ro.

### Cần tránh khi trả lời

Không lấy danh sách endpoint làm bằng chứng hoàn tất toàn bộ nghiệp vụ.

<a id="q040"></a>

## Q040. Khó khăn kỹ thuật đáng chú ý của dự án là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, những điểm code cho thấy cần xử lý kỹ là concurrent booking, thu hồi phiên, đồng bộ thông báo và replay chính xác giữa dữ liệu lưu với phép tính. Ví dụ engine chọn bằng raw score thay vì điểm đã làm tròn để không tạo hòa giả. Em trình bày đây là các thách thức được thể hiện trong implementation, không tự bịa lịch sử ai đã gặp lỗi vào lúc nào.

### Giải thích để hiểu

[Source] Ordered locks và constraints phục vụ cạnh tranh; noRollbackFor giúp giữ revocation khi refresh bị tái sử dụng; timestamps chuẩn milliseconds phục vụ replay. Các comment “cần giữ” là chứng cứ lý do kỹ thuật nhưng không tự xác minh tiến độ/quá trình làm việc của từng thành viên.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L94-L103>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `lock`; layer: Infrastructure; dòng 94–103.

  Gateway đọc/khóa dữ liệu trước quyết định, là điểm kiểm cơ chế đồng thời tại storage.

```java
        for (UUID user : locked.stream().sorted(Comparator.comparing(UUID::toString)).toList())
            jdbc.queryForList(
                    "select id from users where id=:id for no key update", Map.of("id", user));
        List<Map<String, Object>> users =
                jdbc.queryForList(
                        "select * from users where id=:id", Map.of("id", identity.getId()));
        Instant now = clock.instant();
        if (users.isEmpty()) throw new AppException(AuthError.UNAUTHENTICATED);
        Map<String, Object> user = users.get(0);
        if (!Boolean.TRUE.equals(user.get("is_active"))
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L91-L104>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 91–104.

  Chọn theo raw score trước làm tròn; tie-break quyết định tính ổn định.

```java
            // CẦN GIỮ: chọn bằng raw score; làm tròn chỉ phục vụ lưu/hiển thị, không tạo tie giả.
            if (eligible
                    && (winner == null
                            || score > winner.getRawScore()
                            || (score == winner.getRawScore()
                                    && row.getWaitlistEntryId()
                                                    .toString()
                                                    .compareTo(
                                                            winner.getWaitlistEntryId().toString())
                                            < 0))) winner = row;
        }
        if (winner != null) {
            winner.setDecision("SELECTED");
            winner.setReason("HIGHEST_RANK");
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L112-L121>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `refresh`; layer: Application; dòng 112–121.

  Refresh có lookup/rotation/reuse handling; exception policy nằm ngay trước declaration.

```java
    public RefreshResponse refresh(RefreshRequest request) {
        String tokenHash = randomTokenService.hashToken(request.getRefreshToken());
        UUID userId =
                refreshTokenRepository
                        .findOwnerByHash(tokenHash)
                        .orElseThrow(
                                () -> new AppException(RefreshTokenError.INVALID_REFRESH_TOKEN));
        User user =
                userRepository
                        .findLockedById(userId)
```

### Câu hỏi nối tiếp và đáp án

Tại sao làm tròn rồi chọn có thể sai? → Hai raw scores khác nhau có thể thành cùng 4 chữ số, làm tie-break thay đổi người thắng.

### Cần tránh khi trả lời

Không gán thành tích hoặc sự cố cụ thể cho thành viên chưa có bằng chứng.

<a id="q041"></a>

## Q041. Những hạn chế hiện tại cần nói thẳng là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, full backend tests còn bị chặn bởi môi trường được ghi nhận; frontend lint còn lỗi. BFF gom refresh trong bộ nhớ một process, SSE giới hạn 64 connections mỗi process; chưa có load test để cam kết tải toàn trường. Nghiên cứu dùng synthetic data, còn báo cáo học thuật cũ chưa đồng bộ với backend hiện tại. Những điểm này cần nêu rõ, không che sau câu “đã hoàn thành chức năng”.

### Giải thích để hiểu

[Source + historical verification] Các giới hạn này khác loại: failure đã ghi nhận, giới hạn cấu hình có thật và tác động dưới tải chưa đo. Không được gọi mọi rủi ro là exploit đã xác nhận. 06-KEY-LIMITATIONS phân loại và gợi ý cải tiến, không sửa code trong nhiệm vụ này.

### Source Code Evidence

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

- [frontend/lib/auth/bff.ts](<../../frontend/lib/auth/bff.ts#L16-L27>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `rotateSession`; layer: Frontend BFF; dòng 16–27.

  Hàm refresh chia sẻ kết quả trong process; Map không phải coordination giữa replicas.

```typescript
export async function rotateSession(): Promise<RefreshResponse> {
  const token = await getRefreshToken();
  if (!token) {
    await clearSessionCookies();
    throw unauthenticated();
  }
  const key = createHash("sha256").update(token).digest("hex");
  let pending = refreshes.get(key);
  if (!pending) {
    const rotation = apiFetch<RefreshResponse>("/auth/refresh", {
      method: "POST", body: { refreshToken: token }, signal: AbortSignal.timeout(10_000),
    });
```

- [backend/version2/web/src/main/java/eiu/officehours/web/stream/NotificationStreamService.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/stream/NotificationStreamService.java#L47-L57>)

  Lớp/tên khai báo: `NotificationStreamService`; method hoặc vị trí khai báo: `open`; layer: Web; dòng 47–57.

  Open kiểm số stream và tạo emitter; giới hạn này ở process đang chạy.

```java
    public synchronized SseEmitter open(AccessIdentity jwt, Long after, String language) {
        long cursor = notifications.streamCursor(jwt, after);
        if (connections.size() >= 64)
            throw new AppException(NotificationError.NOTIFICATION_STREAM_LIMIT);
        SseEmitter emitter = new SseEmitter(45000L);
        UUID id = UUID.randomUUID();
        Connection connection = new Connection(id, jwt, renderer.locale(language), emitter);
        connection.cursor = cursor;
        connections.put(id, connection);
        emitter.onCompletion(() -> connections.remove(id));
        emitter.onError(error -> connections.remove(id));
```

- [document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<../../document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)

  Mục ABSTRACT; Chapter 5 — Future Works (DOCX không có số dòng ổn định).

  Trích nguyên văn abstract để nhận diện claim cần artifact xác minh; không dùng nó như kết quả đã đo.

```text
hybrid allocation schemes that lower the Gini coefficient from 0.25 to 0.10
```

### Câu hỏi nối tiếp và đáp án

Vậy có thể triển khai production ngay không? → Chưa đủ bằng chứng; cần xử lý kiểm chứng, vận hành, bảo mật và pilot.

### Cần tránh khi trả lời

Không dùng nguyên nhân môi trường để tuyên bố ứng dụng chắc chắn không có lỗi.

<a id="q042"></a>

## Q042. Nếu có thêm thời gian, ưu tiên cải tiến gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, em ưu tiên làm cho quá trình kiểm chứng tái lập trên môi trường ổn định, xử lý lỗi lint/dependency findings đã ghi nhận, rồi kiểm tải và luồng bảo mật. Với research, cần nhiều seed, nhiều kịch bản và dữ liệu pilot được phép sử dụng. Sau khi có đo lường mới quyết định tối ưu hay tách thành phần; chưa có căn cứ để chuyển ngay sang microservices.

### Giải thích để hiểu

[Đề xuất, chưa triển khai] Đây là roadmap đề xuất, không phải chức năng đang có. Cần tiêu chí thành công cho từng cải tiến: full test suite chạy được, contract BFF/backend rõ ràng, p95 latency/load error rates đo được, thống kê kết quả policy có uncertainty. Thứ tự nên theo rủi ro thay vì thêm tính năng trình diễn.

### Source Code Evidence

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

- [frontend/lib/auth/bff.ts](<../../frontend/lib/auth/bff.ts#L16-L27>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `rotateSession`; layer: Frontend BFF; dòng 16–27.

  Hàm refresh chia sẻ kết quả trong process; Map không phải coordination giữa replicas.

```typescript
export async function rotateSession(): Promise<RefreshResponse> {
  const token = await getRefreshToken();
  if (!token) {
    await clearSessionCookies();
    throw unauthenticated();
  }
  const key = createHash("sha256").update(token).digest("hex");
  let pending = refreshes.get(key);
  if (!pending) {
    const rotation = apiFetch<RefreshResponse>("/auth/refresh", {
      method: "POST", body: { refreshToken: token }, signal: AbortSignal.timeout(10_000),
    });
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java#L106-L120>)

  Lớp/tên khai báo: `ResearchSimulationService`; method hoặc vị trí khai báo: `simulate`; layer: Application; dòng 106–120.

  Simulation xử lý offer/response trong mô hình; không phải log người dùng thực.

```java
    public ResearchSimulationResult simulate(
            SyntheticDataset dataset, String policy, JsonNode config, int seed) {
        JsonNode normalized = validator.normalize(policy, config);
        int windowDays = normalized.path("windowDays").asInt(30);
        Map<UUID, List<Grant>> history = new HashMap<>();
        for (UUID student : dataset.getStudents()) history.put(student, new ArrayList<>());
        List<ResearchAttempt> attempts = new ArrayList<>();
        List<ResearchEventOutcome> events = new ArrayList<>();
        List<Double> waits = new ArrayList<>(), fillTimes = new ArrayList<>();
        int offers = 0, rejected = 0, filled = 0, work = 0;
        for (SyntheticSlot slot : dataset.getSlots()) {
            List<SyntheticCandidate> waiting = new ArrayList<>(slot.getCandidates());
            Instant now = slot.getFreedAt(), filledAt = null;
            UUID filledStudent = null;
            int attempt = 0;
```

### Câu hỏi nối tiếp và đáp án

Tại sao không thêm AI trước? → Cơ sở dữ liệu/kiểm chứng/vận hành chưa đủ vững; AI không giải quyết các khoảng trống đó.

### Cần tránh khi trả lời

Không biến đề xuất tương lai thành lời hứa đã thực hiện.

<a id="q043"></a>

## Q043. Mỗi thành viên đóng góp gì và làm sao chứng minh?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, em cần đối chiếu bảng phân công với commit/PR và phần demo từng người thực sự hiểu. Báo cáo hiện có mô tả Scrum và tài liệu phân công, nhưng em không dùng tên trong filename hay plan để suy ra ai đã hoàn thành chức năng nào. Khi bảo vệ, từng người nên trình bày phần mình làm và giải thích được luồng liên quan, kèm bằng chứng được nhóm xác nhận.

### Giải thích để hiểu

[Documentation, chưa xác minh đóng góp cá nhân] Báo cáo DOCX có phần Implementation of Scrum và danh sách thành viên, nhưng đây không thay code-review history. Không tự dựng số commit, giờ công hoặc tỷ lệ đóng góp. Template chuẩn bị: phần đảm nhận → artifact → quyết định kỹ thuật → test/demo → phối hợp, điền bằng chứng thật trước bảo vệ.

### Source Code Evidence

- [document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<../../document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)

  Mục ABSTRACT; Chapter 5 — Future Works (DOCX không có số dòng ổn định).

  Trích nguyên văn abstract để nhận diện claim cần artifact xác minh; không dùng nó như kết quả đã đo.

```text
hybrid allocation schemes that lower the Gini coefficient from 0.25 to 0.10
```

- [document/01-requirements/capstone-officehours-plan.md](<../../document/01-requirements/capstone-officehours-plan.md#L1-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Đề cương`; layer: Documentation; dòng 1–4.

  Đề cương là nguồn cho mục tiêu/phạm vi, không phải bằng chứng chức năng đã chạy đạt.

```text
# OfficeHours — University Office-Hours Scheduling Platform
### Capstone Project Planning Document

| | |
```

### Câu hỏi nối tiếp và đáp án

Nếu thành viên chỉ làm UI có cần hiểu backend không? → Cần hiểu contract và flow liên quan, không cần nhận mình viết phần của người khác.

### Cần tránh khi trả lời

Không điền tên/MSSV/phần trăm đóng góp bằng suy đoán.

<a id="q044"></a>

## Q044. Cách chạy toàn bộ dự án chỉ với Backend V2?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, từ root em tạo cấu hình bằng setup.ps1 rồi dùng docker compose -f compose.yaml -f compose.version2.yaml --profile demo up -d --build. Override thay build context của cùng service backend bằng V2; PostgreSQL, Mailpit, frontend và seed theo dependency chain. Em chờ backend readiness và seed hoàn tất trước demo. Đây là lệnh theo cấu hình, còn trạng thái thực chạy phải kiểm trên máy bảo vệ.

### Giải thích để hiểu

[Configuration] Chỉ chạy `docker compose up` sẽ dùng build context mặc định khác, nên không phù hợp phạm vi V2-only. Native: build từ backend/version2 với `mvn package` sau khi chuẩn bị DB test riêng; chạy `java -jar web/target/officehours-v2.jar` từ root phiên bản để nạp .env. Không cần đọc/chạy source backend khác. Root DB Docker host port 5434, application 8080, frontend 3000.

### Source Code Evidence

- [compose.version2.yaml](<../../compose.version2.yaml#L2-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `backend.build`; layer: Deployment; dòng 2–4.

  Override chọn build context của backend V2 khi chạy Compose.

```yaml
services:
  backend:
    build: ./backend/version2
```

- [compose.yaml](<../../compose.yaml#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `services / volumes`; layer: Deployment; dòng 3–10.

  Cấu hình PostgreSQL/volume là cơ sở đọc môi trường demo; không phải chứng nhận backup.

```yaml
  postgres:
    image: postgres:18
    environment:
      POSTGRES_DB: officehours_demo
      POSTGRES_USER: officehours
      POSTGRES_PASSWORD: ${COMPOSE_DB_PASSWORD:?Run scripts/setup.ps1 or create the root .env}
    ports:
      - "127.0.0.1:5434:5432"
```

- [backend/version2/Dockerfile](<../../backend/version2/Dockerfile#L1-L8>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `multi-stage build`; layer: Deployment; dòng 1–8.

  Các stage cho thấy tách build artifact và runtime image.

```text
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn -B -ntp -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system officehours && useradd --system --gid officehours officehours
COPY --from=build --chown=officehours:officehours /workspace/web/target/officehours-v2.jar app.jar
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/LocalEnvironmentPostProcessor.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/LocalEnvironmentPostProcessor.java#L30-L37>)

  Lớp/tên khai báo: `LocalEnvironmentPostProcessor`; method hoặc vị trí khai báo: `postProcessEnvironment`; layer: Infrastructure; dòng 30–37.

  PostProcessor đọc .env tương đối với working directory khi chạy native.

```java
        Path file = Path.of(".env");
        if (!Files.isRegularFile(file)) return;
        try {
            SystemEnvironmentPropertySource source =
                    new SystemEnvironmentPropertySource(
                            "localDotenv", parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
            if (environment
                    .getPropertySources()
```

### Câu hỏi nối tiếp và đáp án

Làm sao biết đang chạy V2? → Kiểm compose config build context và image/JAR web/target/officehours-v2.jar; đừng chỉ nhìn UI giống nhau.

### Cần tránh khi trả lời

Không mở .env lên màn chiếu; không hứa Docker đã PASS khi chưa thử.

### Gợi ý demo

Dùng `docker compose -f compose.yaml -f compose.version2.yaml config --services` và `ps`; không in resolved secrets.

<a id="q045"></a>

## Q045. Nên demo gì để chứng minh hiểu hệ thống trong ít phút?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, em chọn một câu chuyện ngắn: xem lịch giảng viên, student tạo PENDING, lecturer confirm, student thấy kết quả và thông báo. Sau đó em giải thích một trường hợp bị từ chối vì conflict, và dùng experiment có snapshot để giải thích replay. Nếu môi trường không chạy được em nói rõ và chuyển sang trace source, không gọi source walkthrough là demo runtime thành công.

### Giải thích để hiểu

[Demo plan] Dùng dữ liệu tổng hợp, không thao tác DB thật của nhóm. Chỉ thay đổi dữ liệu qua UI ở database demo riêng; pgAdmin dùng truy vấn chỉ đọc. Chuẩn bị mở sẵn BookSlotModal, ConfirmBooking, BookingConfirmation và V19 để trả lời follow-up. Mỗi thao tác phải nêu trạng thái trước/sau, không chỉ nhấn nút.

### Source Code Evidence

- [frontend/components/dashboard/BookSlotModal.tsx](<../../frontend/components/dashboard/BookSlotModal.tsx#L27-L36>)

  Lớp/tên khai báo: `BookSlotModal`; method hoặc vị trí khai báo: `submit`; layer: Frontend; dòng 27–36.

  Submit lấy dữ liệu UI và gọi API booking; không thực hiện transaction database trong browser.

```tsx
  async function submit(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    const emails = participantEmails.split(/[\n,;]/).map((email) => email.trim()).filter(Boolean);
    const body = { slotId: slot.id, topic: topic.trim() || null, ...(emails.length ? { participantEmails: emails } : {}) };
    retry.current = submissionKey(retry.current, body);
    try {
      const booking = await officeHoursFetch<LiveBooking>(emails.length ? "/bookings/group" : "/bookings", { method: "POST", body, idempotencyKey: retry.current.key });
      setSubmitted(booking); onBooked(booking);
    } catch (failure) {
```

- [backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java#L20-L28>)

  Lớp/tên khai báo: `ConfirmBooking`; method hoặc vị trí khai báo: `execute`; layer: Application; dòng 20–28.

  Use case điều phối identity, transaction và gateway cho luồng xác nhận thực tế.

```java
    public Map<String, Object> execute(Identity identity, UUID id, String reason) {
        return transactions.required(
                () -> {
                    ConfirmationContext context = gateway.lock(identity, id, clock.instant());
                    Instant now = clock.instant();
                    BookingConfirmation booking = context.getBooking();
                    booking.confirm(context.getActor(), context.getFacts(), now);
                    gateway.save(booking, context.getActor(), "CONFIRMED", reason, now);
                    for (BookingConfirmation competitor : context.getCompetitors()) {
```

- [backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L18-L27>)

  Lớp/tên khai báo: `BookingConfirmation`; method hoặc vị trí khai báo: `confirm`; layer: Domain; dòng 18–27.

  Method chứa điều kiện actor và chuyển trạng thái; đây là hành vi domain, không chỉ dữ liệu.

```java
    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
```

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

```sql
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L327-L342>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 327–342.

  Replay so kết quả với snapshot gốc để kiểm tính tái lập.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Nếu xác nhận thành công thì chứng minh fairness chưa? → Chưa; direct confirmation và waitlist allocation là hai cơ chế khác nhau.

### Cần tránh khi trả lời

Không chứng minh kết quả chưa chạy bằng ảnh hoặc số liệu tự dựng.

### Gợi ý demo

Trong DB demo: SELECT status, count(*) FROM bookings GROUP BY status; không SELECT tokens/password_hash.
