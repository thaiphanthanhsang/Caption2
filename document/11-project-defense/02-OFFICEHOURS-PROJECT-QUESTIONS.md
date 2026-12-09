# Câu hỏi riêng của OfficeHours

Backend V2 · Tài liệu ôn tập nội bộ · Đối chiếu source ngày 20/11/2026.

[Hướng dẫn đọc](README.md) · [Tra cứu source](05-SOURCE-CODE-QUICK-REFERENCE.md) · [Hạn chế](06-KEY-LIMITATIONS.md)

## Mục lục

- [Q046 — Dependency direction của V2 được kiểm chứng cụ thể bằng gì?](#q046)
- [Q047 — Repository port, adapter và DI nối với nhau ra sao?](#q047)
- [Q048 — V2 có tách Domain Entity và Persistence Entity thành hai bộ không?](#q048)
- [Q049 — DTO và Mapper giúp gì ở boundary và giới hạn của chúng là gì?](#q049)
- [Q050 — Nhấn nút đặt lịch sẽ chạy những file/method nào?](#q050)
- [Q051 — Luồng xác nhận booking thực sự đi qua đâu trong V2?](#q051)
- [Q052 — Booking có những trạng thái và điều kiện chuyển nào?](#q052)
- [Q053 — Hệ thống sinh slots từ availability như thế nào?](#q053)
- [Q054 — ADD, BLOCK và lịch bận được ưu tiên như thế nào?](#q054)
- [Q055 — Kiểm tra trùng lịch và múi giờ có gì cần chú ý?](#q055)
- [Q056 — Học kỳ và lịch bận ảnh hưởng đến booking thế nào?](#q056)
- [Q057 — Import timetable PDF được xử lý ở frontend hay backend?](#q057)
- [Q058 — Group booking kiểm capacity và quyền thành viên ra sao?](#q058)
- [Q059 — Recurring booking có tự sinh mọi cuộc hẹn đều thành công không?](#q059)
- [Q060 — Hủy hoặc đổi lịch tác động đến slot và lịch sử thế nào?](#q060)
- [Q061 — Waitlist có vòng đời nào và khi nào được tham gia?](#q061)
- [Q062 — Offer version và expiry giải quyết lỗi gì?](#q062)
- [Q063 — Thông báo và email có được gửi ngay trong transaction booking không?](#q063)
- [Q064 — Thông báo thời gian gần thực dùng SSE như thế nào?](#q064)
- [Q065 — App Router, client components và role navigation phối hợp ra sao?](#q065)
- [Q066 — Khi access token hết hạn, frontend refresh và retry ra sao?](#q066)
- [Q067 — Idempotency-Key tránh tạo booking trùng khi mạng lỗi bằng cách nào?](#q067)
- [Q068 — FCFS và ROUND_ROBIN trong engine thực sự hoạt động thế nào?](#q068)
- [Q069 — NEED tính mức ưu tiên như thế nào?](#q069)
- [Q070 — HYBRID kết hợp các thành phần ra sao? Minh họa bằng số?](#q070)
- [Q071 — Nếu các ứng viên bằng điểm thì chọn ai? Vì sao không dùng điểm đã làm tròn?](#q071)
- [Q072 — Độ phức tạp engine phân bổ là bao nhiêu và có bao gồm database không?](#q072)
- [Q073 — Gini và Lorenz được tính thế nào? Có ví dụ đơn giản không?](#q073)
- [Q074 — Ngoài Gini, nghiên cứu đo những metrics gì và mẫu số là gì?](#q074)
- [Q075 — Dataset nghiên cứu được sinh như thế nào và có phải dữ liệu EIU không?](#q075)
- [Q076 — Một research experiment được chạy, lưu và replay như thế nào?](#q076)
- [Q077 — Audit allocation và admin override có ý nghĩa gì?](#q077)
- [Q078 — Analytics vận hành khác Research mô phỏng ở đâu?](#q078)
- [Q079 — Flyway, Hibernate validate và seed khác nhau thế nào?](#q079)
- [Q080 — Docker lưu database ở đâu và kết nối pgAdmin thế nào?](#q080)

<a id="q046"></a>

## Q046. Dependency direction của V2 được kiểm chứng cụ thể bằng gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Domain không khai báo Spring/JPA; Application phụ thuộc Domain và một số thư viện dữ liệu/validation. Infrastructure thực hiện ports, Web ghép các thành phần. ModuleBoundaryTest đọc bytecode và từ chối các dependency như Spring, JPA, JDBC hoặc outer modules trong Domain/Application. Đây là bằng chứng tốt hơn chỉ nhìn tên bốn thư mục, nhưng chưa chứng minh mọi abstraction đều lý tưởng.

### Giải thích để hiểu

[Source] Test kiểm classes từ directory hoặc JAR, dùng pattern forbidden và xác nhận tập class không rỗng. Application vẫn dùng Jackson, Jakarta Validation, MapStruct và SLF4J; vì vậy “framework independent” phải nói rõ phạm vi. Pseudocode kiểm boundary: đọc class bytes → tìm dependency bị cấm → fail nếu có.

### Source Code Evidence

- [backend/version2/domain/pom.xml](<../../backend/version2/domain/pom.xml#L10-L17>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dependencies`; layer: Domain configuration; dòng 10–17.

  Dependencies giúp kiểm mức độc lập framework của Domain.

```xml
    <dependencies>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
```

- [backend/version2/application/pom.xml](<../../backend/version2/application/pom.xml#L10-L18>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dependencies`; layer: Application configuration; dòng 10–18.

  Dependencies cho thấy Application vẫn sử dụng thư viện hỗ trợ; độc lập Spring không có nghĩa không dependency.

```xml
    <dependencies>
        <dependency><groupId>tools.jackson.core</groupId><artifactId>jackson-databind</artifactId></dependency>
        <dependency><groupId>com.fasterxml.jackson.core</groupId><artifactId>jackson-annotations</artifactId></dependency>
        <dependency><groupId>jakarta.validation</groupId><artifactId>jakarta.validation-api</artifactId></dependency>
        <dependency><groupId>org.slf4j</groupId><artifactId>slf4j-api</artifactId></dependency>
        <dependency><groupId>org.mapstruct</groupId><artifactId>mapstruct</artifactId><version>1.6.3</version></dependency>
        <dependency>
            <groupId>eiu.officehours.v2</groupId>
            <artifactId>officehours-domain</artifactId>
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

Application dùng Jackson có trái lời tuyên bố thuần Java không? → Có nếu nói tuyệt đối; chính xác hơn là không phụ thuộc Spring/JPA/JDBC theo rule đang kiểm.

### Cần tránh khi trả lời

Không dùng kết quả test lịch sử để tuyên bố suite hiện tại vừa PASS.

<a id="q047"></a>

## Q047. Repository port, adapter và DI nối với nhau ra sao?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, BookingRepository nằm ở Application, BookingRepositoryAdapter ở Infrastructure implements interface và delegate cho JpaBookingRepository. Với confirm, ConfirmBooking nhận BookingGateway qua constructor, Web.Wiring cung cấp JdbcBookingGateway và Transactions. Như vậy use case không tự new database client; nhưng adapter thay thế phải giữ semantics của port, đặc biệt lock và transaction.

### Giải thích để hiểu

[Source] Interface không nên được hiểu chỉ như tập chữ ký; lock() phải trả facts nhất quán trong giao dịch. Java compile kiểm types, còn race behavior cần tests. Không nhầm BookingRepository là Spring Data interface: JpaBookingRepository mới gắn Spring Data.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/port/repository/BookingRepository.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/port/repository/BookingRepository.java#L10-L17>)

  Lớp/tên khai báo: `BookingRepository`; method hoặc vị trí khai báo: `port declarations`; layer: Application; dòng 10–17.

  Repository port giữ hợp đồng truy cập dữ liệu phía trong.

```java
public interface BookingRepository extends EntityStore<Booking, UUID> {

    List<Object[]> findStudentBatchState(
            List<UUID> ids,
            List<eiu.officehours.domain.enums.BookingStatus> statuses,
            Instant from,
            Instant to);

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

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JpaBookingRepository.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JpaBookingRepository.java#L15-L22>)

  Lớp/tên khai báo: `JpaBookingRepository`; method hoặc vị trí khai báo: `repository declaration`; layer: Infrastructure; dòng 15–22.

  Interface JpaRepository xác nhận dự án dùng JPA bên cạnh JDBC.

```java
public interface JpaBookingRepository extends JpaRepository<Booking, UUID> {
    @Query(
            """
            select booking.student.id,booking.slot,booking.status from Booking booking
            where booking.student.id in :ids and booking.status in :statuses
             and booking.slot.startAt<:to and booking.slot.endAt>:from
            """)
    List<Object[]> findStudentBatchState(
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

Có thể mock gateway trả gì cũng được không? → Về kỹ thuật có, nhưng test double phải phản ánh invariant mong đợi; không thay integration tests.

### Cần tránh khi trả lời

Không nói Application truy cập JpaBookingRepository trực tiếp.

<a id="q048"></a>

## Q048. V2 có tách Domain Entity và Persistence Entity thành hai bộ không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, ở phần model hiện tại V2 dùng POJO domain và ánh xạ JPA bằng officehours-orm.xml, không nên mô tả là hai bộ entity luôn được chuyển đổi qua lại. Điểm tách là metadata persistence không gắn annotation vào domain model. Vì vậy domain ít phụ thuộc framework hơn, nhưng việc thêm field cần đồng bộ model, XML và migration.

### Giải thích để hiểu

[Source] Hibernate đọc mapping-resources trong application.yaml. XML chứa entity mappings và quan hệ cho domain.model. ORM validation kiểm schema lúc startup, không thay review migration. Lợi ích là giữ domain sạch annotation; chi phí là metadata ở chỗ khác dễ bị lệch và persistence vẫn áp dụng trên chính object model.

### Source Code Evidence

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

- [backend/version2/web/src/main/resources/application.yaml](<../../backend/version2/web/src/main/resources/application.yaml#L8-L20>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Flyway / JPA`; layer: Configuration; dòng 8–20.

  Flyway/JPA configuration phân biệt migration schema với validation mapping.

```yaml
  flyway:
    enabled: true
    baseline-on-migrate: false
    clean-disabled: true
  jpa:
    mapping-resources: META-INF/officehours-orm.xml
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate.jdbc.time_zone: UTC
  jackson:
    time-zone: UTC
```

- [backend/version2/domain/pom.xml](<../../backend/version2/domain/pom.xml#L10-L17>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dependencies`; layer: Domain configuration; dòng 10–17.

  Dependencies giúp kiểm mức độc lập framework của Domain.

```xml
    <dependencies>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
```

### Câu hỏi nối tiếp và đáp án

Nếu thêm field vào POJO mà quên XML thì sao? → Có thể không persist đúng ý hoặc startup/queries lỗi tùy mapping; cần kiểm cả ba nơi.

### Cần tránh khi trả lời

Không bịa PersistenceEntity class nếu repository không có.

<a id="q049"></a>

## Q049. DTO và Mapper giúp gì ở boundary và giới hạn của chúng là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, DTO diễn đạt request/response cho API, tách khỏi toàn bộ model nội bộ. UserMapper dùng MapStruct compile-time để tạo response không chứa passwordHash vì target DTO không có field đó. BookingCreateRequest có validation input. Tuy nhiên DTO không tự enforce ownership, và confirm hiện trả Map nên contract của endpoint đó còn cần kiểm riêng.

### Giải thích để hiểu

[Source] ReportingPolicy.ERROR giúp phát hiện target chưa được map lúc compile, không kiểm mọi vấn đề bảo mật. MapStruct không phải JSON serializer; Jackson thực hiện serialization. Với typed DTO, field thay đổi dễ truy vết hơn Map<String,Object>; trade-off của Map là linh hoạt nhưng ít compiler protection.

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

- [backend/version2/application/src/main/java/eiu/officehours/application/mapper/UserMapper.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/mapper/UserMapper.java#L16-L22>)

  Lớp/tên khai báo: `UserMapper`; method hoặc vị trí khai báo: `toAuthUserResponse`; layer: Application; dòng 16–22.

  MapStruct chuyển model sang response; hợp đồng DTO quyết định dữ liệu được xuất.

```java
public interface UserMapper {
    AuthUserResponse toAuthUserResponse(User user);

    UserProfileResponse toUserProfileResponse(User user);

    AdminUserResponse toAdminUserResponse(User user);
}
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

### Câu hỏi nối tiếp và đáp án

Nếu DTO không có passwordHash thì mọi dữ liệu đều an toàn chưa? → Chưa; các field khác như email/notes vẫn phải có quyền đọc phù hợp.

### Cần tránh khi trả lời

Không nói tất cả endpoint đều trả DTO hoặc mapper tự kiểm quyền.

<a id="q050"></a>

## Q050. Nhấn nút đặt lịch sẽ chạy những file/method nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, BookSlotModal.submit tạo body và giữ Idempotency-Key cho payload đó, gọi officeHoursFetch. BFF forward gọi authenticatedFetch rồi Spring Security và BookingController.create. BookingService.create gọi createRequest để khóa user/slot, kiểm student, duplicate, capacity/conflict, lưu booking PENDING, participants nếu có, event và notification trong một transaction.

### Giải thích để hiểu

[Source] Input là slotId/topic và optional group data; output là BookingResponse. createRequest không xác nhận lịch ngay. Repositories chuyển qua adapters/JPA và PostgreSQL; database mặc định status PENDING. Replay idempotency được kiểm lại sau lock để xử lý retry cạnh tranh. Nếu rule hoặc ghi DB lỗi, transaction rollback; không để lại nửa nhóm.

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

- [frontend/lib/office-hours/bookings.ts](<../../frontend/lib/office-hours/bookings.ts#L19-L22>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `submissionKey`; layer: Frontend; dòng 19–22.

  submissionKey tạo khóa gửi lại; semantics idempotency do backend quyết định.

```typescript
export function submissionKey(previous: { body: string; key: string } | null, body: unknown) {
  const encoded = JSON.stringify(body);
  return previous?.body === encoded ? previous : { body: encoded, key: crypto.randomUUID() };
}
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

### Câu hỏi nối tiếp và đáp án

Nếu bỏ bước kiểm duplicate trước save thì sao? → Có thể tạo request trùng hoặc phải dựa vào constraint/error mapping; source có rule rõ ràng hơn cho client.

### Cần tránh khi trả lời

Đừng nói POST /bookings tự chạy allocation policy.

### Gợi ý demo

Theo source từ BookSlotModal.submit đến createRequest, rồi xem status PENDING trong DB demo.

<a id="q051"></a>

## Q051. Luồng xác nhận booking thực sự đi qua đâu trong V2?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, POST /bookings/{id}/confirm được xử lý bởi web.BookingController riêng. Nó dựng Identity rồi gọi ConfirmBooking.execute; Transactions mở giao dịch, gateway.lock lấy facts có khóa, BookingConfirmation.confirm kiểm rule. Use case lưu booking, tự decline các pending cạnh tranh, đánh dấu slot FULL, đọc response và ghi notifications/outbox. Lỗi ở bất kỳ bước ghi nào phải làm transaction không hoàn tất.

### Giải thích để hiểu

[Source] Không nhầm với web.controller.BookingController của các endpoint khác hoặc nhánh confirm vẫn tồn tại trong BookingService.transition. Gateway.lock kiểm active/role/version/expiry và ownership được domain kiểm tiếp. Input reason tùy chọn; response Map do gateway.view tạo. SpringTransactions chuyển SQLSTATE conflict thành lỗi nghiệp vụ.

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

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/SpringTransactions.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/SpringTransactions.java#L16-L23>)

  Lớp/tên khai báo: `SpringTransactions`; method hoặc vị trí khai báo: `required`; layer: Infrastructure; dòng 16–23.

  TransactionTemplate bao quanh confirm và dịch lỗi database.

```java
    public <T> T required(Supplier<T> work) {
        try {
            return transaction.execute(status -> work.get());
        } catch (RuntimeException failure) {
            throw new PostgresErrors().translate(failure);
        }
    }
}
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

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L274-L282>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `publish`; layer: Infrastructure; dòng 274–282.

  Gateway ghi sự kiện/thông báo trong đường xác nhận; SMTP thuộc worker riêng.

```java
    public void publish(BookingConfirmation b, Actor actor, Instant now) {
        Map<String, Object> r = row(b.getId());
        Set<UUID> recipients = students(b.getId());
        recipients.add(b.getLecturerId());
        recipients.remove(actor.getId());
        String type = "CONFIRMED".equals(b.getStatus()) ? "booking.confirmed" : "booking.declined";
        jdbc.getJdbcTemplate().execute("select pg_advisory_xact_lock(704002030)");
        for (UUID recipient : recipients) {
            if (!exists(
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/PostgresErrors.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/PostgresErrors.java#L13-L28>)

  Lớp/tên khai báo: `PostgresErrors`; method hoặc vị trí khai báo: `translate`; layer: Infrastructure; dòng 13–28.

  SQLSTATE/constraint được dịch sang lỗi domain có nghĩa nghiệp vụ.

```java
    public RuntimeException translate(RuntimeException failure) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> queue = new ArrayDeque<>();
        queue.add(failure);
        while (!queue.isEmpty()) {
            Throwable error = queue.removeFirst();
            if (!visited.add(error)) continue;
            if (error instanceof SQLException sql) {
                if ("23P01".equals(sql.getSQLState())) {
                    String name =
                            sql instanceof PSQLException pg && pg.getServerErrorMessage() != null
                                    ? pg.getServerErrorMessage().getConstraint()
                                    : null;
                    eiu.officehours.domain.error.ErrorCode code =
                            "excl_bookings_no_double_booking".equals(name)
                                    ? BookingError.SLOT_ALREADY_CONFIRMED
```

### Câu hỏi nối tiếp và đáp án

Nếu thấy nhánh confirm trong BookingService có nên trình bày nó là endpoint flow không? → Không; phải theo handler mapping và call graph thực tế.

### Cần tránh khi trả lời

Không tuyên bố mọi nhánh tồn tại đều reachable từ endpoint.

### Gợi ý demo

Mở đồng thời hai BookingController khác package và chỉ annotation mapping confirm thuộc lớp nào.

<a id="q052"></a>

## Q052. Booking có những trạng thái và điều kiện chuyển nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, schema có PENDING, CONFIRMED, DECLINED, CANCELLED, COMPLETED và NO_SHOW. Request tạo PENDING; đúng lecturer có thể confirm/decline; cancel cần quyền và notice rule. Complete hoặc no-show chỉ từ CONFIRMED và sau khi buổi hẹn kết thúc. Enum chỉ liệt kê giá trị; service/domain mới quy định cạnh chuyển hợp lệ.

### Giải thích để hiểu

[Source] Domain confirm từ chối status khác PENDING và kiểm slot/time/facts. transition xử lý các action còn lại, ghi booking events. Không có phép đổi status tùy ý từ client chỉ vì field là enum. Meeting record có endpoint riêng và ownership validation, không đồng nhất với trạng thái buổi hẹn.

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L429-L442>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `transition`; layer: Application; dòng 429–442.

  Các hành động trạng thái được kiểm trong service; endpoint confirm hiện đi use case riêng.

```java
    public BookingResponse transition(
            AccessIdentity jwt, UUID id, String action, BookingReasonRequest request) {
        Identity identity = identity(id);
        Map<UUID, User> locked = lockUsers(jwt, affectedUsers(jwt, id, identity));
        User actor = locked.get(actorId(jwt));
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(id)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        requireViewer(actor, booking);
        String reason = text(request == null ? null : request.getReason());
        Instant now = clock.instant();
        BookingStatus before = booking.getStatus();
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L619-L630>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `updateMeetingRecord`; layer: Application; dòng 619–630.

  Cập nhật meeting record có kiểm quyền và dữ liệu nghiệp vụ.

```java
    public BookingMeetingRecordResponse updateMeetingRecord(
            AccessIdentity jwt, UUID id, BookingMeetingRecordRequest request) {
        Booking booking = lockForEdit(jwt, id);
        User actor = users.findById(actorId(jwt)).orElseThrow();
        requireLecturerOwner(actor, booking);
        if ((booking.getStatus() != BookingStatus.COMPLETED
                        && booking.getStatus() != BookingStatus.NO_SHOW)
                || clock.instant().isBefore(booking.getSlot().getEndAt()))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        if (request.getAttended() != (booking.getStatus() == BookingStatus.COMPLETED))
            throw new AppException(BookingError.BOOKING_ATTENDANCE_MISMATCH);
        MeetingRecord record = records.findByBookingId(id).orElse(null);
```

### Câu hỏi nối tiếp và đáp án

Tại sao không cho completed trước giờ kết thúc? → Tránh ghi nhận một buổi chưa diễn ra theo rule current source.

### Cần tránh khi trả lời

Không tự vẽ mọi cặp trạng thái đều nối được.

### Gợi ý demo

SELECT status, count(*) FROM bookings GROUP BY status; đối chiếu guard trong transition.

<a id="q053"></a>

## Q053. Hệ thống sinh slots từ availability như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, SlotGenerationService.buildPlan duyệt các ngày đúng weekday trong khoảng hiệu lực của rule, chia time window theo slotMinutes, bỏ giờ đã qua, bị BLOCK hoặc trùng lịch bận. ADD exception có thể thêm một khoảng riêng. Sau khi sắp xếp, code kiểm overlap giữa candidate kế tiếp. regenerate đối chiếu kế hoạch với slots cũ, giữ lịch sử thay vì xóa mọi slot rồi tạo lại.

### Giải thích để hiểu

[Source + phân tích] Pseudocode: mỗi rule → mỗi tuần hợp lệ → mỗi đoạn đủ slotMinutes → kiểm busy/blocked → thêm candidate → sort → kiểm chồng → reconcile. Giới hạn MAXIMUM_CANDIDATES=20000 bảo vệ lượng công việc. Nếu C candidates, sort O(C log C); kiểm busy/exceptions còn phụ thuộc số entries, không khẳng định tổng chỉ O(C).

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java#L120-L131>)

  Lớp/tên khai báo: `SlotGenerationService`; method hoặc vị trí khai báo: `buildPlan`; layer: Application; dòng 120–131.

  BuildPlan là điểm đọc thuật toán sinh slot từ rules và exceptions.

```java
    private List<Slot> buildPlan(
            User lecturer, Instant now, UUID excludedRuleId, UUID excludedExceptionId) {
        List<AvailabilityException> exceptions = new ArrayList<>();
        for (AvailabilityException exception :
                exceptionRepository.findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
                        lecturer.getId())) {
            if (!exception.getId().equals(excludedExceptionId)) exceptions.add(exception);
        }
        List<ScheduleEntry> schedule = scheduleEntryRepository.findByUserId(lecturer.getId());
        List<Slot> candidates = new ArrayList<>();
        int attempts = 0;
        LocalDate today = now.atZone(institutionZone).toLocalDate();
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java#L34-L47>)

  Lớp/tên khai báo: `SlotGenerationService`; method hoặc vị trí khai báo: `regenerate`; layer: Application; dòng 34–47.

  Regenerate điều phối xây kế hoạch slot và bảo toàn dữ liệu đang được tham chiếu.

```java
    public SlotRegenerationResponse regenerate(User lecturer) {
        return regenerate(lecturer, null, null);
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public SlotRegenerationResponse regenerate(
            User lecturer, UUID excludedRuleId, UUID excludedExceptionId) {
        Instant now = clock.instant();
        List<Slot> desired = buildPlan(lecturer, now, excludedRuleId, excludedExceptionId);
        Map<List<Instant>, Slot> remaining = new LinkedHashMap<>();
        for (Slot candidate : desired) remaining.put(key(candidate), candidate);
        List<Slot> existing = slotRepository.findFutureForUpdate(lecturer.getId(), now);
        Set<UUID> referenced = new HashSet<>(slotRepository.findReferencedIds(lecturer.getId()));
        List<Slot> deleted = new ArrayList<>();
```

### Câu hỏi nối tiếp và đáp án

Tại sao dùng LocalDateTime khi tăng phút? → Tránh LocalTime vòng về 00:00 khiến điều kiện lặp sai.

### Cần tránh khi trả lời

Không nói regenerate xóa booking cũ hoặc tự tối ưu lịch toàn trường.

### Gợi ý demo

Ví dụ window 09:00–10:00, slotMinutes=30 tạo hai đoạn trước khi lọc lịch bận.

<a id="q054"></a>

## Q054. ADD, BLOCK và lịch bận được ưu tiên như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, rule tạo lịch định kỳ; BLOCK loại khoảng bị chặn khỏi slots theo rule, ADD tạo khung bổ sung và có thể mở trong khoảng BLOCK. Tuy nhiên ADD vẫn không vượt qua lịch bận giảng viên. Hệ thống còn giữ slots có lịch sử khi thay rule, nên không được hiểu xóa rule là xóa mọi buổi hẹn đã tham chiếu.

### Giải thích để hiểu

[Source] buildPlan kiểm busy cho cả rule và ADD; regenerate phân biệt referenced/history, managed/published và slot đang diễn ra. Khi confirm pending, domain có điều kiện blocked && !added, nhưng cũng kiểm busy và lịch học sinh viên. Nghiệp vụ mỗi bước khác nhau; published không được suy ra giống nhau cho discovery và existing pending.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java#L120-L131>)

  Lớp/tên khai báo: `SlotGenerationService`; method hoặc vị trí khai báo: `buildPlan`; layer: Application; dòng 120–131.

  BuildPlan là điểm đọc thuật toán sinh slot từ rules và exceptions.

```java
    private List<Slot> buildPlan(
            User lecturer, Instant now, UUID excludedRuleId, UUID excludedExceptionId) {
        List<AvailabilityException> exceptions = new ArrayList<>();
        for (AvailabilityException exception :
                exceptionRepository.findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
                        lecturer.getId())) {
            if (!exception.getId().equals(excludedExceptionId)) exceptions.add(exception);
        }
        List<ScheduleEntry> schedule = scheduleEntryRepository.findByUserId(lecturer.getId());
        List<Slot> candidates = new ArrayList<>();
        int attempts = 0;
        LocalDate today = now.atZone(institutionZone).toLocalDate();
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SlotGenerationService.java#L34-L47>)

  Lớp/tên khai báo: `SlotGenerationService`; method hoặc vị trí khai báo: `regenerate`; layer: Application; dòng 34–47.

  Regenerate điều phối xây kế hoạch slot và bảo toàn dữ liệu đang được tham chiếu.

```java
    public SlotRegenerationResponse regenerate(User lecturer) {
        return regenerate(lecturer, null, null);
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public SlotRegenerationResponse regenerate(
            User lecturer, UUID excludedRuleId, UUID excludedExceptionId) {
        Instant now = clock.instant();
        List<Slot> desired = buildPlan(lecturer, now, excludedRuleId, excludedExceptionId);
        Map<List<Instant>, Slot> remaining = new LinkedHashMap<>();
        for (Slot candidate : desired) remaining.put(key(candidate), candidate);
        List<Slot> existing = slotRepository.findFutureForUpdate(lecturer.getId(), now);
        Set<UUID> referenced = new HashSet<>(slotRepository.findReferencedIds(lecturer.getId()));
        List<Slot> deleted = new ArrayList<>();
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

### Câu hỏi nối tiếp và đáp án

ADD có ghi đè giờ dạy không? → Không, source vẫn loại khi busy.

### Cần tránh khi trả lời

Không gọi exception là bỏ qua tất cả validation.

### Gợi ý demo

Mở buildPlan phần ADD, rồi facts trong BookingConfirmation để đối chiếu hai thời điểm xử lý.

<a id="q055"></a>

## Q055. Kiểm tra trùng lịch và múi giờ có gì cần chú ý?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, thời điểm lưu/xử lý dùng Instant và PostgreSQL timestamptz; giờ lịch theo tuần được diễn giải trong institutionZone Asia/Ho_Chi_Minh. Hai khoảng trùng khi start1 < end2 và end1 > start2; vì dùng khoảng nửa mở [start,end), một buổi kết thúc đúng lúc buổi khác bắt đầu được phép. Phải xét cả giảng viên, owner và thành viên nhóm.

### Giải thích để hiểu

[Source + ví dụ] [09:00,09:30) và [09:30,10:00) không overlap; [09:20,09:40) overlap cả hai. Timetable cần kết hợp weekday với ngày thuộc học kỳ; so LocalTime đơn thuần sẽ thiếu ngữ cảnh. DB commitments bảo vệ CONFIRMED, không khóa mọi pending request như cuộc hẹn thực.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ConflictService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ConflictService.java#L348-L351>)

  Lớp/tên khai báo: `ConflictService`; method hoặc vị trí khai báo: `overlap`; layer: Application; dòng 348–351.

  Predicate xác định khoảng nửa mở: hai khoảng chỉ chạm đầu/cuối không overlap.

```java
    private boolean overlap(Slot first, Slot second) {
        return overlap(
                first.getStartAt(), first.getEndAt(), second.getStartAt(), second.getEndAt());
    }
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

Timestamptz có lưu nguyên tên múi giờ người nhập không? → Nó biểu diễn thời điểm; institution zone vẫn cần để dựng lịch tuần theo ngày/giờ địa phương.

### Cần tránh khi trả lời

Không đổi đồng hồ máy để demo JWT/expiry; dùng dữ liệu và Clock test phù hợp.

<a id="q056"></a>

## Q056. Học kỳ và lịch bận ảnh hưởng đến booking thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, availability và timetable gắn học kỳ, nên xác định ngày hợp lệ không chỉ dựa vào active semester trên UI. Các thao tác scheduling lấy catalog lock để nhất quán với thay đổi học kỳ; khi confirm, gateway kiểm thời gian trong học kỳ của booking và lịch bận trên những học kỳ áp dụng. Điều đó tránh bỏ sót conflict khi có nhiều lịch có hiệu lực.

### Giải thích để hiểu

[Source] SemesterService.lockForScheduling là port tới advisory lock. JdbcBookingGateway lấy schedule entries kết hợp semesters và generate_series theo khoảng ngày. Rule về đổi/xóa semester phải đọc SemesterService, không suy diễn rằng active semester là bộ lọc duy nhất ở mọi use case.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SemesterService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SemesterService.java#L73-L78>)

  Lớp/tên khai báo: `SemesterService`; method hoặc vị trí khai báo: `lockForScheduling`; layer: Application; dòng 73–78.

  Scheduling có khóa catalog/học kỳ để phối hợp các thay đổi liên quan.

```java
    public void lockForScheduling() {
        jdbcTemplate.execute("SemesterService.lockForScheduling.1");
    }

    @UnitOfWork
    public SemesterResponse createSemester(AccessIdentity jwt, SemesterCreateRequest request) {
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

### Câu hỏi nối tiếp và đáp án

Chỉ query học kỳ active có luôn đủ không? → Không; confirm source xét các schedule thuộc học kỳ áp dụng theo ngày.

### Cần tránh khi trả lời

Không nói học kỳ chỉ là nhãn hiển thị không ảnh hưởng integrity.

<a id="q057"></a>

## Q057. Import timetable PDF được xử lý ở frontend hay backend?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, frontend dùng PDF parser để trích rows trong browser; người dùng xác nhận rồi gửi dữ liệu cấu trúc. Backend validate batch, khóa owner và kiểm conflict trước khi ghi. MERGE giữ dữ liệu và bỏ trùng; REPLACE chỉ thay entries nguồn AAO_IMPORT trong phạm vi xử lý, không mặc nhiên xóa lịch nhập tay. Sau ghi có regenerate slots nếu cần.

### Giải thích để hiểu

[Source] ScheduleImportService.importBatch tính removed/inserted trước, validateBookingConflicts trước delete, flush delete để tránh unique key khi insert lại. Nếu row lỗi nghiệp vụ, cả batch rollback. Parser đặc thù định dạng AAO là giới hạn, không phải OCR tổng quát cho mọi PDF/ảnh.

### Source Code Evidence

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

### Câu hỏi nối tiếp và đáp án

Nếu một row mới trùng confirmed booking thì sao? → Validation trước xóa sẽ từ chối batch, không giữ một nửa import.

### Cần tránh khi trả lời

Không nói backend lưu raw PDF nếu source flow chỉ gửi rows.

### Gợi ý demo

Dùng PDF tổng hợp hợp lệ; xem preview rows trước Confirm. SQL demo chỉ SELECT source,count(*) FROM schedule_entries GROUP BY source.

<a id="q058"></a>

## Q058. Group booking kiểm capacity và quyền thành viên ra sao?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, owner tạo group với email các student khác. Service chuẩn hóa và giải quyết email, kiểm active/role, không trùng owner, rồi khóa các người liên quan và slot. Group cần ít nhất hai người, tổng owner cộng members không vượt capacity. Thêm/xóa member có rule riêng; member có quyền xem nhưng không được tự hủy cả cuộc hẹn của owner.

### Giải thích để hiểu

[Source] createGroup chuyển sang createRequest với group=true; participants dùng bảng nối. addParticipant kiểm slot bắt đầu, active state và conflict cả nhóm. V19 đồng bộ commitments khi membership đổi, nên thêm người vào confirmed group phải qua invariant thời gian ở DB. Capacity không phải số booking độc lập.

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L193-L205>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `addParticipant`; layer: Application; dòng 193–205.

  Thêm participant có kiểm quyền/trạng thái và ảnh hưởng kiểm lịch/capacity.

```java
    public BookingResponse addParticipant(
            AccessIdentity jwt, UUID bookingId, BookingParticipantAddRequest request) {
        Identity identity = identity(bookingId);
        Map<String, UUID> resolved = resolveEmails(List.of(request.getEmail()), identity.studentId);
        List<UUID> ids = affectedUsers(jwt, bookingId, identity);
        ids.addAll(resolved.values());
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        requireRole(actor, UserRole.STUDENT);
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(bookingId)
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

Số thành viên là participants.count thôi đúng không? → Sai, cần cộng owner hoặc dùng UNION owner+members theo source.

### Cần tránh khi trả lời

Không khẳng định group hỗ trợ invitation/consent workflow nếu không có code đó.

<a id="q059"></a>

## Q059. Recurring booking có tự sinh mọi cuộc hẹn đều thành công không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, service tìm slots tương lai khớp weekday/start/end trong học kỳ, không tự bịa slot nếu thiếu. Ngày không có slot hoặc lecturer unavailable được ghi skipped; nếu có conflict của sinh viên, source có thể từ chối toàn request. Các occurrences được tạo theo transaction và liên kết parent series, chưa tự động đồng nghĩa confirmed.

### Giải thích để hiểu

[Source] Map byStart giúp tìm exact match; vòng lặp tuần dùng institutionZone. Nếu selected rỗng thì lỗi RECURRING_NO_OCCURRENCES. Có request hash/idempotency cho series. Chính sách skip và fail khác nhau theo nguyên nhân; đừng trả lời chung “lỗi ngày nào bỏ ngày đó”.

### Source Code Evidence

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

Recurring có chiếm chỗ ngay cả trước lecturer confirm không? → Các requests tạo theo booking flow; không coi pending là confirmed commitment.

### Cần tránh khi trả lời

Không gọi recurring là cron job tự chạy mỗi tuần nếu source tạo occurrences ngay.

### Gợi ý demo

Mở create đoạn NO_MATCHING_SLOT, LECTURER_UNAVAILABLE và SCHEDULE_CONFLICT để phân biệt.

<a id="q060"></a>

## Q060. Hủy hoặc đổi lịch tác động đến slot và lịch sử thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, cancel kiểm actor, trạng thái đang hoạt động và notice period; student/member không có cùng quyền hủy. Service đổi status, ghi thời điểm/người hủy, mở lại slot khi không còn confirmed booking và ghi event/notification. Reschedule là nghiệp vụ có locks, validation và audit riêng, không phải tùy tiện UPDATE slot_id của booking cũ.

### Giải thích để hiểu

[Source] notice chặn slot đã bắt đầu, yêu cầu thời gian báo trước; admin ngoại lệ gần giờ phải có reason. V19 trigger cập nhật commitments khi status đổi. Hàng chờ được xử lý bởi worker/issue path sau khi slot đủ điều kiện, không nên hứa email hoặc offer mới xuất hiện đồng bộ ngay trong response cancel.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L429-L442>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `transition`; layer: Application; dòng 429–442.

  Các hành động trạng thái được kiểm trong service; endpoint confirm hiện đi use case riêng.

```java
    public BookingResponse transition(
            AccessIdentity jwt, UUID id, String action, BookingReasonRequest request) {
        Identity identity = identity(id);
        Map<UUID, User> locked = lockUsers(jwt, affectedUsers(jwt, id, identity));
        User actor = locked.get(actorId(jwt));
        semesterService.lockForScheduling();
        Slot slot = lockSlots(List.of(identity.slotId)).get(identity.slotId);
        Booking booking =
                bookings.findLockedById(id)
                        .orElseThrow(() -> new AppException(BookingError.BOOKING_NOT_FOUND));
        requireViewer(actor, booking);
        String reason = text(request == null ? null : request.getReason());
        Instant now = clock.instant();
        BookingStatus before = booking.getStatus();
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L938-L950>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `notice`; layer: Application; dòng 938–950.

  Guard thời gian giới hạn hành động theo chính sách notice.

```java
    private void notice(Slot slot, User actor, String reason, Instant now) {
        if (!slot.getStartAt().isAfter(now))
            throw new AppException(BookingError.BOOKING_NOTICE_PERIOD);
        if (Duration.between(now, slot.getStartAt()).compareTo(properties.getNoticePeriod()) < 0) {
            if (actor.getRole() != UserRole.ADMIN || reason == null)
                throw new AppException(
                        BookingError.BOOKING_NOTICE_PERIOD,
                        Map.of(
                                "noticePeriod",
                                properties.getNoticePeriod().toString(),
                                "adminReasonRequired",
                                actor.getRole() == UserRole.ADMIN));
        }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L519-L530>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `reschedule`; layer: Application; dòng 519–530.

  Dời lịch là thao tác có kiểm điều kiện, không đơn thuần sửa giờ ở frontend.

```java
    public BookingResponse reschedule(
            AccessIdentity jwt, UUID id, BookingRescheduleRequest request, String key) {
        String hash = requestHash("RESCHEDULE:" + id, request);
        BookingResponse replay = replay(jwt, key, hash, false);
        if (replay != null) return replay;
        Identity identity = identity(id);
        if (!slotLecturer(request.getNewSlotId()).equals(identity.lecturerId))
            throw new AppException(SlotError.SLOT_UNAVAILABLE);
        Map<UUID, User> locked = lockUsers(jwt, affectedUsers(jwt, id, identity));
        User actor = locked.get(actorId(jwt));
        requireRole(actor, UserRole.STUDENT);
        replay = replay(jwt, key, hash, true);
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

Member của group có thể hủy cả group không? → Không; xem cancel guard, member chỉ có thao tác membership theo quyền.

### Cần tránh khi trả lời

Không nói DELETE booking là cách hủy chuẩn vì sẽ mất audit/history.

<a id="q061"></a>

## Q061. Waitlist có vòng đời nào và khi nào được tham gia?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, waitlist không phải danh sách đăng ký tùy ý cho mọi slot. join kiểm student, active request trùng, tính khả dụng, conflict và slot có tranh chấp theo canJoinWaitlist. Entry chuyển WAITING, khi engine chọn thì OFFERED, accept hợp lệ tạo booking và thành FULFILLED; hết hạn thành EXPIRED, rời hoặc decline thành CANCELLED. Rejoin có rule riêng và không reset offerVersion.

### Giải thích để hiểu

[Source] join giữ user/lecturer/catalog/slot locks và có giới hạn queue. Accept không chỉ đổi nhãn: gọi BookingService.acceptWaitlistOffer để tạo cuộc hẹn theo điều kiện hiện tại. Vì eligibility có thể thay đổi từ lúc join, issue và accept vẫn phải kiểm lại. Đọc enum không đủ mô tả toàn bộ guards.

### Source Code Evidence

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

Student đã có pending cùng slot có join thêm không? → join từ chối duplicate active booking request.

### Cần tránh khi trả lời

Không nói mọi WAITING đều chắc chắn được offer.

### Gợi ý demo

Theo join → issue → accept; chỉ dùng database demo riêng để thao tác.

<a id="q062"></a>

## Q062. Offer version và expiry giải quyết lỗi gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, cùng entry có thể trải qua nhiều lần offer. Request accept/decline phải gửi đúng offerVersion, nên nút cũ từ tab/browser không được nhận nhầm offer mới. Deadline bằng thời điểm offer cộng TTL nhưng không vượt slot start. Nếu đã hết hạn, use case cập nhật EXPIRED và trả lỗi; noRollbackFor giữ thay đổi hết hạn dù response là lỗi.

### Giải thích để hiểu

[Source] version() so expected với giá trị hiện tại; accept kiểm version trước replay trạng thái fulfilled. issue tăng version bằng Math.addExact và không tái sử dụng phiên offer cũ. Cơ chế bảo vệ vòng đời khác với Idempotency-Key của POST booking: một cái kiểm đời offer, một cái kiểm retry payload.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java#L630-L634>)

  Lớp/tên khai báo: `WaitlistService`; method hoặc vị trí khai báo: `version`; layer: Application; dòng 630–634.

  Version kiểm request offer cũ, khác authVersion của phiên đăng nhập.

```java
    private void version(WaitlistEntry entry, WaitlistOfferRequest request) {
        if (entry.getOfferVersion() != request.getOfferVersion())
            throw new AppException(WaitlistEntryError.WAITLIST_OFFER_CHANGED);
    }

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

Lỗi 409 có nghĩa transaction chắc chắn rollback hết không? → Không với exception expiry được cấu hình noRollbackFor có chủ ý.

### Cần tránh khi trả lời

Không đồng nhất offerVersion với auth_version của user.

<a id="q063"></a>

## Q063. Thông báo và email có được gửi ngay trong transaction booking không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, business transaction ghi notification và delivery/outbox; worker gửi SMTP sau bằng các bước claim, prepare, send, finish/fail. Việc gửi email không giữ nguyên transaction booking trong lúc chờ mạng. Claim dùng lease và claimToken để worker cũ không ghi đè khi job đã được nhận lại. Đây là cơ chế retry, không phải cam kết exactly-once email.

### Giải thích để hiểu

[Source] JdbcBookingGateway.publish ghi hai bảng trong confirm transaction. NotificationDeliveryWorker gọi SMTP ngoài các transaction state ngắn; fail áp dụng exponential backoff có trần và DEAD khi vượt attempts. Nếu SMTP đã nhận mail nhưng process chết trước finish, retry có thể gửi trùng; dedup DB không xác nhận atomic với SMTP.

### Source Code Evidence

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L274-L282>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `publish`; layer: Infrastructure; dòng 274–282.

  Gateway ghi sự kiện/thông báo trong đường xác nhận; SMTP thuộc worker riêng.

```java
    public void publish(BookingConfirmation b, Actor actor, Instant now) {
        Map<String, Object> r = row(b.getId());
        Set<UUID> recipients = students(b.getId());
        recipients.add(b.getLecturerId());
        recipients.remove(actor.getId());
        String type = "CONFIRMED".equals(b.getStatus()) ? "booking.confirmed" : "booking.declined";
        jdbc.getJdbcTemplate().execute("select pg_advisory_xact_lock(704002030)");
        for (UUID recipient : recipients) {
            if (!exists(
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java#L22-L36>)

  Lớp/tên khai báo: `NotificationDeliveryStateService`; method hoặc vị trí khai báo: `claim`; layer: Application; dòng 22–36.

  Claim cấp lease/token cho worker xử lý delivery.

```java
    public NotificationDelivery claim() {
        Instant now = clock.instant();
        jdbc.update("NotificationDeliveryStateService.claim.1", now, properties.getMaxAttempts());
        List<UUID> ids =
                jdbc.query(
                        "NotificationDeliveryStateService.claim.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        properties.getMaxAttempts(),
                        now,
                        now);
        if (ids.isEmpty()) return null;
        NotificationDelivery delivery = deliveries.findById(ids.get(0)).orElseThrow();
        delivery.setAttempts(delivery.getAttempts() + 1);
        delivery.setStatus("PROCESSING");
        delivery.setClaimToken(UUID.randomUUID());
```

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/integration/NotificationDeliveryWorker.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/integration/NotificationDeliveryWorker.java#L19-L36>)

  Lớp/tên khai báo: `NotificationDeliveryWorker`; method hoặc vị trí khai báo: `processBatch`; layer: Infrastructure; dòng 19–36.

  Worker gửi ra bên ngoài rồi ghi kết quả; tồn tại khoảng lỗi giữa hai bước.

```java
    public int processBatch() {
        int count = 0;
        for (int index = 0; index < properties.getBatchSize(); index++) {
            // Claim từng mail ngay trước xử lý để mail cuối batch không hết lease khi SMTP chậm.
            NotificationDelivery claimed = state.claim();
            if (claimed == null) break;
            count++;
            try {
                NotificationDeliveryPreparationService.PreparedMail message =
                        preparation.prepare(claimed);
                if (message.getSkipReason() != null)
                    state.finish(claimed, "SKIPPED", message.getSkipReason());
                else {
                    mail.send(message.getRecipient(), message.getSubject(), message.getText());
                    state.finish(claimed, "SENT", null);
                }
            } catch (RuntimeException failure) {
                // Không log getMessage(): exception SMTP có thể chứa email, credential hoặc body.
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java#L56-L69>)

  Lớp/tên khai báo: `NotificationDeliveryStateService`; method hoặc vị trí khai báo: `fail`; layer: Application; dòng 56–69.

  Fail chuyển trạng thái và lên lịch thử lại; không bảo đảm gửi đúng một lần.

```java
    public void fail(NotificationDelivery claimed, String failure) {
        Instant now = clock.instant();
        long seconds =
                Math.min(
                        3600,
                        properties.getRetryDelay().toSeconds()
                                * (1L << Math.min(claimed.getAttempts() - 1, 16)));
        String status = claimed.getAttempts() >= properties.getMaxAttempts() ? "DEAD" : "RETRY";
        jdbc.update(
                "NotificationDeliveryStateService.fail.1",
                status,
                failure,
                now.plusSeconds(seconds),
                claimed.getId(),
```

### Câu hỏi nối tiếp và đáp án

Nếu SMTP hỏng thì booking đã lưu có bị mất không? → Không do worker lỗi riêng; delivery chuyển retry/dead theo cấu hình.

### Cần tránh khi trả lời

Không nói outbox bảo đảm người nhận luôn thấy mail đúng một lần.

<a id="q064"></a>

## Q064. Thông báo thời gian gần thực dùng SSE như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, browser kết nối route stream BFF; BFF gắn bearer token ở server rồi chuyển luồng event từ Spring. NotificationStreamService dùng SseEmitter, cursor và poll database để phát sự kiện. Source giới hạn 64 connections mỗi process, emitter 45 giây, có reconnect/heartbeat; đây không phải WebSocket hoặc vô hạn kết nối.

### Giải thích để hiểu

[Source] Registry connections là ConcurrentHashMap local, mỗi connection có busy flag tránh hai batch đảo thứ tự. poll theo delay mặc định 2 giây; dữ liệu/cursor nằm trong DB nên disconnect không tự xóa notification. BFF timeout dài hơn emitter giúp reconnect. Quyền/expiry được kiểm lại khi đọc batch.

### Source Code Evidence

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

### Câu hỏi nối tiếp và đáp án

SSE có nghĩa message push từ DB ngay khi commit không? → Không; source hiện poll DB rồi gửi qua SSE.

### Cần tránh khi trả lời

Không hứa độ trễ bằng 0 hoặc 1.000 stream đồng thời trên một process.

### Gợi ý demo

Xem Network text/event-stream sau khi môi trường runtime đạt; chỉ trình bày cấu trúc event, không token.

<a id="q065"></a>

## Q065. App Router, client components và role navigation phối hợp ra sao?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, App Router tổ chức routes/layouts, còn các tương tác như modal đặt lịch dùng client components và hooks. AuthProvider giữ user profile cho UI; DashboardShell.getNavItems chọn menu theo role. Khi người dùng nhập URL trực tiếp, menu không phải hàng rào bảo mật; backend vẫn kiểm token và ownership.

### Giải thích để hiểu

[Source] React state điều khiển loading/error và refresh dữ liệu. Server routes/BFF có thể đọc httpOnly cookies mà client JavaScript không đọc được. Không nên gọi toàn frontend là SSR hoặc toàn CSR; từng boundary có trách nhiệm khác nhau. Kiểm lỗi lint hooks là chất lượng code khác với contract API.

### Source Code Evidence

- [frontend/app/(dashboard)/layout.tsx](<../../frontend/app/(dashboard)/layout.tsx#L10-L19>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dashboard layout`; layer: Frontend; dòng 10–19.

  Layout là điểm ghép UI dashboard và dữ liệu phiên.

```tsx
export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  const { user, isLoading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!isLoading && !user) {
      router.replace("/login?redirectTo=/dashboard");
    }
  }, [isLoading, user, router]);

```

- [frontend/components/dashboard/DashboardShell.tsx](<../../frontend/components/dashboard/DashboardShell.tsx#L58-L69>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `getNavItems`; layer: Frontend; dòng 58–69.

  Menu theo role phục vụ trải nghiệm, không phải rào chắn authorization.

```tsx
function getNavItems(role: UserRole, t: (key: MessageKey) => string): NavItem[] {
  switch (role) {
    case "STUDENT":
      return [
        { label: t("nav.dashboard"), href: "/dashboard", icon: LayoutDashboard },
        { label: t("nav.findLecturer"), href: "/dashboard/lecturers", icon: Search },
        { label: t("nav.myBookings"), href: "/dashboard/bookings", icon: CalendarDays },
        { label: t("nav.myWaitlist"), href: "/dashboard/waitlist", icon: Clock },
        { label: t("nav.mySchedule"), href: "/dashboard/schedule", icon: BookOpen },
      ];
    case "LECTURER":
      return [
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

### Câu hỏi nối tiếp và đáp án

Ẩn link Admin có đủ phân quyền không? → Không; thử trực tiếp API vẫn phải bị backend từ chối.

### Cần tránh khi trả lời

Không dùng một screenshot menu làm bằng chứng authorization.

<a id="q066"></a>

## Q066. Khi access token hết hạn, frontend refresh và retry ra sao?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, authenticatedFetch thử access token hiện có. Nếu backend trả 401 hoặc chưa có access token, BFF gọi rotateSession rồi retry một lần. rotateSession nhóm các lời gọi có cùng refresh token bằng hash trong Map, giữ kết quả thêm khoảng ba giây để các request đang bay dùng chung. Mỗi caller tự cập nhật cookie của response mình.

### Giải thích để hiểu

[Source] Không refresh vô hạn cho mọi lỗi: 403 nghiệp vụ không được coi là access expiry; lỗi non-401 ở lần đầu được ném ra. Backend refresh khóa user, revoke token cũ và tạo token mới. Process-local coalescing giảm double rotation trong một Node process, chưa phải giải pháp đa replica.

### Source Code Evidence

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

Tại sao không chia sẻ cookies() trong Promise chung? → Cookie/request context thuộc từng request; source chỉ chia sẻ upstream result rồi mỗi caller set cookie.

### Cần tránh khi trả lời

Không nói refresh token luôn là JWT; source dùng random opaque token.

<a id="q067"></a>

## Q067. Idempotency-Key tránh tạo booking trùng khi mạng lỗi bằng cách nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, frontend giữ cùng key nếu body không đổi, BFF forward header cho các nghiệp vụ được cho phép. Backend gắn key với actor và request hash, kiểm lại sau lock, lưu response snapshot. Retry cùng key/body trả snapshot; dùng key cũ cho payload khác phải bị từ chối. Nó không thay validation, authorization hoặc constraint chống overlap.

### Giải thích để hiểu

[Source] submissionKey so JSON.stringify(body) với lần gửi trước. createRequest gọi replay trước và sau lock rồi remember. Đây là idempotency của một submission có scope, không phải mọi POST trong hệ thống đều idempotent. Nếu client tạo key mới mỗi lần retry thì cơ chế không nhận ra cùng submission.

### Source Code Evidence

- [frontend/lib/office-hours/bookings.ts](<../../frontend/lib/office-hours/bookings.ts#L19-L22>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `submissionKey`; layer: Frontend; dòng 19–22.

  submissionKey tạo khóa gửi lại; semantics idempotency do backend quyết định.

```typescript
export function submissionKey(previous: { body: string; key: string } | null, body: unknown) {
  const encoded = JSON.stringify(body);
  return previous?.body === encoded ? previous : { body: encoded, key: crypto.randomUUID() };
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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/BookingService.java#L1146-L1158>)

  Lớp/tên khai báo: `BookingService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 1146–1158.

  Backend kiểm dữ liệu của request lặp trước trả kết quả lưu lại.

```java
    private BookingResponse replay(
            AccessIdentity jwt, String key, String hash, boolean alreadyLocked) {
        if (key == null) return null;
        if (!key.matches("[\\x21-\\x7E]{1,128}"))
            throw new AppException(BookingError.INVALID_IDEMPOTENCY_KEY);
        BookingIdempotency existing =
                idempotency.findByActorIdAndIdempotencyKey(actorId(jwt), key).orElse(null);
        if (existing == null) return null;
        if (!alreadyLocked) lockUsers(jwt, List.of(actorId(jwt)));
        if (!hash.equals(existing.getRequestHash()))
            throw new AppException(BookingError.IDEMPOTENCY_KEY_REUSED);
        return mapper.readValue(existing.getResponseBody(), BookingResponse.class);
    }
```

### Câu hỏi nối tiếp và đáp án

Retry sau timeout có chắc booking chưa được tạo không? → Không; server có thể đã commit rồi response thất lạc, nên cần key cũ.

### Cần tránh khi trả lời

Không dùng Idempotency-Key làm token xác thực.

### Gợi ý demo

Đọc submissionKey và replay; demo chỉ trên DB tách biệt với cùng payload/key đã được che.

<a id="q068"></a>

## Q068. FCFS và ROUND_ROBIN trong engine thực sự hoạt động thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, FCFS xếp các candidate eligible theo requestedAt milliseconds rồi UUID chuỗi. Điểm là 1−i/(n−1), với n≤1 thì bằng 1; người đứng đầu được chọn. ROUND_ROBIN ở đây giữ cách ưu tiên hàng chờ đó nhưng loại người có recentAccessCount đạt maxPerWindow. Nó là cơ chế cap trong cửa sổ, không phải con trỏ vòng tròn luân phiên truyền thống.

### Giải thích để hiểu

[Source + ví dụ tính tay] Với ba người A,B,C theo thứ tự chờ, điểm FCFS là 1; 0,5; 0. Nếu maxPerWindow=1, A có count=1 còn B,C=0 thì A bị ROUND_ROBIN_CAP và B thắng. Validator mặc định windowDays=30, maxPerWindow=1. History live còn tính các quyền truy cập/offer giữ chỗ theo query; không chỉ nhìn số booking đã completed.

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationAuditService.java#L36-L50>)

  Lớp/tên khai báo: `AllocationAuditService`; method hoặc vị trí khai báo: `inputs`; layer: Application; dòng 36–50.

  Inputs chụp thông tin lịch sử và ứng viên dùng để tính điểm.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Tên ROUND_ROBIN có chứng minh chia vòng công bằng tuyệt đối không? → Không, phải giải thích đúng cap và FIFO trong source.

### Cần tránh khi trả lời

Không dùng pseudocode round-robin textbook thay evaluate thực tế.

<a id="q069"></a>

## Q069. NEED tính mức ưu tiên như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, NEED lấy số ngày từ lần gặp cùng giảng viên; nếu chưa có thì dùng lần gặp bất kỳ giảng viên, và nếu vẫn chưa có thì coi là 90 ngày. need được clamp(days/90,0,1); wait được clamp(số giờ chờ/168,0,1). Điểm NEED là trung bình có trọng số của need và wait, mặc định needWeight=1 và waitTimeWeight=0. Đây là proxy mức tiếp cận, không phải đo nhu cầu học tập trực tiếp.

### Giải thích để hiểu

[Source + công thức] score=clamp((a·need+b·wait)/max(a+b,10^-9),0,1). Ví dụ A đã 45 ngày chưa gặp → need=0,5; B 18 ngày → 0,2; với defaults A hơn B dù B chờ lâu. Thêm b>0 sẽ đổi trade-off. Clamp khiến người chờ quá 7 ngày và người chưa gặp quá 90 ngày bão hòa theo thành phần tương ứng.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L49-L60>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 49–60.

  Công thức need/waiting là proxy từ lịch sử, không đo nhu cầu học thuật trực tiếp.

```java
                Double days = input.getDaysSinceLastMeetingThisLecturer();
                if (days == null) days = input.getDaysSinceLastMeetingAnyLecturer();
                double need = clamp((days == null ? 90 : days) / 90);
                double wait =
                        clamp(
                                (now.toEpochMilli() - input.getRequestedAt().toEpochMilli())
                                        / 3600000d
                                        / 168);
                if (name.equals("NEED") || name.equals("HYBRID")) {
                    double needWeight = normalized.path("needWeight").asDouble(),
                            waitWeight = normalized.path("waitTimeWeight").asDouble();
                    double fairness =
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

Sinh viên thật sự cần hỗ trợ gấp có chắc điểm cao hơn không? → Không; model hiện dùng lịch sử gặp và thời gian chờ, không đo mức khẩn cấp.

### Cần tránh khi trả lời

Không gọi NEED là thang đánh giá học lực/hoàn cảnh đã được xác thực.

<a id="q070"></a>

## Q070. HYBRID kết hợp các thành phần ra sao? Minh họa bằng số?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, HYBRID kết hợp need, wait và giá trị pseudo-random xác định bởi seed cùng entry ID. Defaults là 0,5; 0,3; 0,2. Ví dụ A có need=0,5, wait=0,5, random=0,25 thì điểm 0,45; B có 0,2, 1 và 0,5 thì điểm 0,50 nên B thắng. Các random values ở ví dụ là giả định minh họa phép tính, không phải kết quả chạy nghiên cứu.

### Giải thích để hiểu

[Source + ví dụ lý thuyết] score=clamp((a·need+b·wait+c·r)/max(a+b+c,10^-9),0,1). r=random(seed, UUID string) nằm [0,1). Tên fairnessWeight trong config thực hiện trọng số randomness, không phải trực tiếp tối ưu Gini. Validator cấm weights âm/không finite, tổng zero và field không hợp lệ.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L60-L76>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 60–76.

  Điểm HYBRID ghép fairness, waiting và seeded random bằng weights.

```java
                    double fairness =
                            name.equals("HYBRID")
                                    ? normalized.path("fairnessWeight").asDouble()
                                    : 0;
                    score =
                            clamp(
                                    (needWeight * need
                                                    + waitWeight * wait
                                                    + fairness
                                                            * random(
                                                                    seed,
                                                                    input.getWaitlistEntryId()
                                                                            .toString()))
                                            / Math.max(needWeight + waitWeight + fairness, 1e-9));
                }
                if (name.equals("ROUND_ROBIN")
                        && input.getRecentAccessCount()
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

Tăng fairnessWeight có chắc giảm Gini không? → Không; phải đo trên nhiều seeds/scenarios, randomness không tự là fairness.

### Cần tránh khi trả lời

Không trình bày ví dụ tính tay như benchmark hoặc số liệu EIU.

<a id="q071"></a>

## Q071. Nếu các ứng viên bằng điểm thì chọn ai? Vì sao không dùng điểm đã làm tròn?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, engine chọn theo rawScore; nếu bằng nhau thì so UUID dạng chuỗi từ điển. Điểm lưu/hiển thị làm tròn bốn chữ số, nhưng không dùng giá trị đó để chọn. RequestedAt được so ở milliseconds để nhất quán với JavaScript Date. Những chi tiết này giúp cùng snapshot và seed có kết quả tái lập giữa môi trường.

### Giải thích để hiểu

[Source] FCFS ranking đã dùng requestedAt và UUID để break ties; NEED/HYBRID có thể cùng raw score rồi dùng UUID. Pseudocode: nếu eligible và (score>winner.score hoặc score==winner.score và id nhỏ hơn) thì thay winner. UUID ordering là quy tắc xác định, không phải bằng chứng bốc thăm công bằng.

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

Hai điểm 0,50001 và 0,50002 đều hiện 0,5000 thì sao? → Raw thứ hai vẫn cao hơn; không dùng UUID để tạo hòa giả.

### Cần tránh khi trả lời

Không nhầm seed cố định với tính ngẫu nhiên mật mã cho quyền truy cập.

<a id="q072"></a>

## Q072. Độ phức tạp engine phân bổ là bao nhiêu và có bao gồm database không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, xét riêng evaluate với n inputs và UUID độ dài cố định, sort eligible tốn O(n log n), các lượt tạo map/chấm điểm/chọn winner tốn O(n), bộ nhớ O(n). Đó là phân tích lý thuyết của hàm thuần, không phải thời gian toàn endpoint. Query history, locks, serialization và số lần retry offer trong mô phỏng có chi phí khác.

### Giải thích để hiểu

[Phân tích source] Pseudocode: normalize config → filter eligible → sort time/id → map rank → score mỗi input → giữ best → đánh dấu SELECTED. Nếu xét salt length L biến đổi, PRNG tốn O(L) mỗi candidate. Simulation lặp nhiều lần sau decline/timeout và quét lịch sử grants; không được gán O(n log n) cho cả thí nghiệm.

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

Một triệu booking có làm evaluate chậm tuyến tính theo triệu không? → Không trực tiếp; engine nhận candidate list, nhưng query lấy history có thể phụ thuộc dữ liệu DB.

### Cần tránh khi trả lời

Không biến Big-O thành cam kết latency hoặc throughput.

<a id="q073"></a>

## Q073. Gini và Lorenz được tính thế nào? Có ví dụ đơn giản không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, metrics sắp xếp số lượt tiếp cận x theo tăng dần rồi tính Gini bằng tổng (2i−n−1)·x_i chia n·tổng x_i, với i từ 1. Ví dụ [0,1,3] cho Gini=6/12=0,5. Lorenz biểu diễn tỷ lệ tích lũy dân số và lượt tiếp cận. Chỉ số càng thấp nghĩa phân bố đều hơn theo biến đã chọn, không chứng minh mọi khía cạnh công bằng.

### Giải thích để hiểu

[Source + tính tay] Với [0,1,3], Lorenz có (0,0), (33,33%;0%), (66,67%;25%), (100%;100%). gini kiểm counts finite và không âm, clone trước sort nên không sửa input. Total=0 trả 0; lorenz trả danh sách rỗng. Sort khiến thời gian O(n log n), bộ nhớ clone/result O(n). Không có Jain metric được dùng trong lớp này.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L10-L22>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `gini`; layer: Application; dòng 10–22.

  Công thức và nhánh tổng bằng 0 xác định cách diễn giải Gini.

```java
    public double gini(double[] values) {
        if (values.length == 0) return 0;
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double total = 0, weighted = 0;
        for (int i = 0; i < sorted.length; i++) {
            if (!Double.isFinite(sorted[i]) || sorted[i] < 0)
                throw new IllegalArgumentException("Nonnegative finite counts required");
            total += sorted[i];
            weighted += (2d * (i + 1) - sorted.length - 1) * sorted[i];
        }
        return total == 0 ? 0 : Math.max(0, Math.min(1, weighted / (sorted.length * total)));
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L55-L66>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `lorenz`; layer: Application; dòng 55–66.

  Lorenz tạo điểm tích lũy để biểu diễn phân phối tiếp cận.

```java
    public List<LorenzPointResponse> lorenz(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double total = 0;
        for (double value : sorted) total += value;
        if (total == 0 || sorted.length == 0) return List.of();
        List<LorenzPointResponse> result = new ArrayList<>();
        result.add(new LorenzPointResponse(0, 0));
        double accumulated = 0;
        for (int i = 0; i < sorted.length; i++) {
            accumulated += sorted[i];
            result.add(
```

### Câu hỏi nối tiếp và đáp án

Nếu ai cũng không được slot thì Gini=0 có tốt không? → Không; cần đọc utilization và coverage cùng lúc.

### Cần tránh khi trả lời

Không bỏ những sinh viên zero-access khỏi population để có Gini đẹp hơn.

<a id="q074"></a>

## Q074. Ngoài Gini, nghiên cứu đo những metrics gì và mẫu số là gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, có tỷ lệ sinh viên được slot, utilization, time-to-fill, offer rejection rate, wait time trung bình/phương sai và max/min dương. Coverage là số sinh viên có lượt được nhận chia toàn population; utilization là số event đã fill chia số slot event. Rejection là offer decline hoặc expired chia toàn offers, không phải tỷ lệ booking bị lecturer decline.

### Giải thích để hiểu

[Source + tính tay] 3/4 events filled → utilization 75%; 2/5 offers rejected → 40%. Wait chỉ đo accepted responseAt−requestedAt, time-to-fill là accepted responseAt−freedAt. Với waits [10,30] giây: mean=20, population variance=100 giây² (chia n, không chia n−1). positiveRatio bỏ zeros và all-zero trả 1, nên phải giải thích riêng.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L173-L190>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 173–190.

  Metadata ghi rõ population và định nghĩa metric của experiment.

```java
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
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L30-L35>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `variance`; layer: Application; dòng 30–35.

  Variance dùng mẫu số population theo implementation, không tự là sample variance.

```java
    public double variance(List<Double> values) {
        double mean = mean(values), sum = 0;
        for (double value : values) sum += (value - mean) * (value - mean);
        return values.isEmpty() ? 0 : sum / values.size();
    }

```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L36-L45>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `positiveRatio`; layer: Application; dòng 36–45.

  Chỉ giá trị dương tham gia max/min; người zero-access bị loại khỏi tỷ lệ này.

```java
    public double positiveRatio(double[] values) {
        double min = Double.POSITIVE_INFINITY, max = 0;
        for (double value : values)
            if (value > 0) {
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
        return max == 0 ? 1 : max / min;
    }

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

Wait trung bình có tính người không bao giờ nhận được không? → Không trong metric này; đó là selection bias cần đọc cùng coverage và trace.

### Cần tránh khi trả lời

Không gọi variance là độ lệch chuẩn hoặc bỏ đơn vị giây².

<a id="q075"></a>

## Q075. Dataset nghiên cứu được sinh như thế nào và có phải dữ liệu EIU không?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, generate tạo UUID xác định theo seed, population sinh viên tổng hợp và các slot events qua tám tuần. Xác suất tham gia phụ thuộc affinity và lecturer popularity, arrival pattern chọn UNIFORM, POISSON hoặc BURST_BEFORE_DEADLINE; response outcome cũng được sinh có seed. Đây là simulator do nhóm thiết kế, chưa phải mẫu quan sát hành vi sinh viên EIU.

### Giải thích để hiểu

[Source] Hàm tên POISSON dùng biến đổi -log(1-u) cho thời gian chờ có giới hạn, không nên suy ra một quá trình đến Poisson đã được kiểm định. Có ràng buộc students×lecturers×8≤100000 và giới hạn work trong simulation. Các giả định fixed base time/response probabilities làm thí nghiệm tái lập nhưng giới hạn external validity.

### Source Code Evidence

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

Seed giống nhau có tạo cùng sinh viên thật không? → Không; tạo cùng ID/dataset synthetic, không sinh tài khoản người dùng thật.

### Cần tránh khi trả lời

Không gọi dataset ảo là khảo sát hoặc dữ liệu đã ẩn danh từ trường.

<a id="q076"></a>

## Q076. Một research experiment được chạy, lưu và replay như thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Admin chọn demand dataset, các policy và seed. ResearchService.create snapshot từng policy/config, chạy simulate trên cùng dataset, lưu metricsDefinition, engineVersion và resultSnapshot gồm attempts/events. replay đọc lại dataset và policy snapshots đã lưu, chạy lại rồi so toàn cấu trúc kết quả, không chỉ so vài số metrics. Export JSON giữ context/dataset/raw results; CSV tập trung trace từng attempt.

### Giải thích để hiểu

[Source] sameJson so numeric theo giá trị decimal để tránh 1 và 1.0000 khác representation, nhưng vẫn kiểm IDs, outcomes, seeds và thứ tự arrays. Dataset hash/version được kiểm; unsupported version bị từ chối thay vì lặng lẽ tính bằng semantics mới. Replay xác định không tự đánh giá scientific validity.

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L381-L397>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `export`; layer: Application; dòng 381–397.

  Export tạo artifact để truy vết dataset, cấu hình và kết quả.

```java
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
```

### Câu hỏi nối tiếp và đáp án

Sửa config policy hiện tại rồi replay có phải dùng config mới không? → Không; dùng snapshot trong experiment, nếu không sẽ không phải tái lập cùng thí nghiệm.

### Cần tránh khi trả lời

Không nói CSV và JSON chứa hoàn toàn cùng mức chi tiết.

### Gợi ý demo

Mở snapshot metadata trước, sau đó chạy replay trên dataset demo; chỉ báo matches khi response thật có giá trị đó.

<a id="q077"></a>

## Q077. Audit allocation và admin override có ý nghĩa gì?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, allocation live lưu run với policy, config, seed, thời điểm tính và candidate snapshot để giải thích tại sao người này được chọn. Replay tính từ snapshot, không lấy lại điều kiện hiện tại đã thay đổi. Admin override là quyết định thủ công có actor/reason và audit riêng; không được trộn nó vào kết luận engine tự chọn công bằng.

### Giải thích để hiểu

[Source] AllocationAuditService.record/recordOverride phân biệt loại quyết định; WaitlistService.override có quyền và kiểm nghiệp vụ, không phải bỏ toàn bộ constraints. Replay version mismatch/unsupported phải được báo. Việc lưu cả candidate không thắng giúp phân biệt ineligible với eligible nhưng lower-rank.

### Source Code Evidence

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/WaitlistService.java#L363-L376>)

  Lớp/tên khai báo: `WaitlistService`; method hoặc vị trí khai báo: `override`; layer: Application; dòng 363–376.

  Override được lưu với lý do/audit; cần phân biệt với kết quả engine tự chọn.

```java
    public BookingResponse override(
            AccessIdentity jwt,
            UUID slotId,
            eiu.officehours.application.dto.request.AllocationOverrideRequest request) {
        UUID lecturerId = slotLecturer(slotId);
        List<UUID> ids = new ArrayList<>(List.of(actorId(jwt), lecturerId, request.getStudentId()));
        ids.addAll(
                jdbc.query(
                        "WaitlistService.override.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        slotId));
        Map<UUID, User> locked = lockUsers(jwt, ids);
        User actor = locked.get(actorId(jwt));
        if (actor.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
```

### Câu hỏi nối tiếp và đáp án

Nếu admin chọn người khác thì thuật toán có sai không? → Không thể suy ra; đó là can thiệp ngoài policy, cần report tách biệt.

### Cần tránh khi trả lời

Không dùng tên “audit” để khẳng định log bất biến chống sửa bởi DBA.

<a id="q078"></a>

## Q078. Analytics vận hành khác Research mô phỏng ở đâu?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Analytics đọc dữ liệu nghiệp vụ trong khoảng thời gian/bộ lọc; Research chạy dữ liệu tổng hợp theo các giả định kiểm soát. Cùng tên Gini không bảo đảm cùng population hay cách tính access. Em phải nêu denominator, lọc override và thời điểm trước khi so hai biểu đồ. Một correlation trong analytics không chứng minh policy gây ra cải thiện.

### Giải thích để hiểu

[Source] AnalyticsService.equity tạo mảng cho population và đếm từ query catalog; Research metricsDefinition ghi rõ accepted synthetic appointments và toàn configured students. Live policy comparison còn chịu thay đổi demand/availability, nên không phải randomized controlled experiment. Tách descriptive analytics khỏi policy evaluation có đối chứng.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AnalyticsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AnalyticsService.java#L132-L144>)

  Lớp/tên khai báo: `AnalyticsService`; method hoặc vị trí khai báo: `equity`; layer: Application; dòng 132–144.

  Analytics tổng hợp dữ liệu đang lưu, cần tách với dữ liệu mô phỏng.

```java
    public EquityReportResponse equity(AnalyticsQuery query) {
        Map<String, Object> params = period(query);
        List<UUID> students = population(params);
        Map<UUID, Integer> indexes = new HashMap<>();
        for (int i = 0; i < students.size(); i++) indexes.put(students.get(i), i);
        double[] wins = new double[students.size()], lecturerAccess = new double[students.size()];
        Map<UUID, Set<UUID>> access = new HashMap<>();
        named().query(
                        "AnalyticsService.equity.1",
                        params,
                        (DataAccess.Consumer)
                                row -> {
                                    UUID student = row.getObject("student_id", UUID.class);
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L173-L190>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 173–190.

  Metadata ghi rõ population và định nghĩa metric của experiment.

```java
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

Hai dashboard Gini khác nhau có phải bug không? → Có thể do population/time window/definition khác; đối chiếu query và snapshot trước kết luận.

### Cần tránh khi trả lời

Không ghép số liệu live và synthetic vào một bảng rồi suy ra causal effect.

<a id="q079"></a>

## Q079. Flyway, Hibernate validate và seed khác nhau thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, Flyway áp dụng migrations versioned và theo dõi lịch sử; Hibernate validate kiểm mapping tương thích schema, không tự thiết kế lại schema. Seed thêm dữ liệu demo sau khi migration thành công. V2 giữ V1–V19 trong infrastructure resources; đây là số phiên bản migration, không phải số phiên bản backend. Không sửa file migration đã chạy để ép checksum qua.

### Giải thích để hiểu

[Configuration/source] application.yaml bật Flyway, baseline-on-migrate=false, clean-disabled=true, ddl-auto=validate. Seed SQL có guard/transaction để tránh trộn tùy tiện vào DB khác. create-local.sql bootstrap database/user/extensions, không thay quá trình Flyway. Không chạy DROP/TRUNCATE để demo cài đặt.

### Source Code Evidence

- [backend/version2/web/src/main/resources/application.yaml](<../../backend/version2/web/src/main/resources/application.yaml#L8-L20>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Flyway / JPA`; layer: Configuration; dòng 8–20.

  Flyway/JPA configuration phân biệt migration schema với validation mapping.

```yaml
  flyway:
    enabled: true
    baseline-on-migrate: false
    clean-disabled: true
  jpa:
    mapping-resources: META-INF/officehours-orm.xml
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate.jdbc.time_zone: UTC
  jackson:
    time-zone: UTC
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

- [database/demo-data.sql](<../../database/demo-data.sql#L2-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `psql seed transaction`; layer: Database demo; dòng 2–10.

  Script seed có điều khiển lỗi/transaction; dùng dữ liệu demo không chứng minh dữ liệu thật.

```sql
-- psql -v ON_ERROR_STOP=1 -d officehours_demo -f database/demo-data.sql
-- All ten accounts use OfficeHours@2026 (BCrypt cost10, no pgcrypto needed).
-- Atomic, repeatable without resetting passwords or changes made in the UI.
BEGIN;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
SELECT pg_advisory_xact_lock(704002040);
CREATE TABLE IF NOT EXISTS officehours_demo_seed (
    version varchar(40) PRIMARY KEY,
    anchor_date date NOT NULL,
```

### Câu hỏi nối tiếp và đáp án

Schema mismatch có nên bật ddl-auto=update không? → Không trong quy trình này; cần hiểu migration/mapping và dùng database phù hợp.

### Cần tránh khi trả lời

Không nói copy SQL seed là đủ tạo schema hoàn chỉnh.

### Gợi ý demo

SELECT version,success FROM flyway_schema_history ORDER BY installed_rank; là truy vấn chỉ đọc.

<a id="q080"></a>

## Q080. Docker lưu database ở đâu và kết nối pgAdmin thế nào?

**Độ khó:** Medium · **Ưu tiên:** Cao

### Trả lời khi bảo vệ

Dạ, root Compose dùng PostgreSQL 18 với named volume mount vào /var/lib/postgresql; host map 127.0.0.1:5434 tới container 5432. pgAdmin chạy trên máy host dùng localhost:5434, database/user theo cấu hình Compose và password nhập riêng, không chiếu lên màn hình. Backend trong Compose dùng hostname postgres:5432, không dùng localhost của host.

### Giải thích để hiểu

[Configuration] Volume sống độc lập với container; backup logical cần kiểm restore, volume không tự là backup. Đổi password trong .env không thay password cluster đã khởi tạo. Với bản V2, nhớ override backend build nhưng không thay hostname service backend mà frontend BFF dùng. Mailpit là SMTP sandbox, không phải dịch vụ email production.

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

- [compose.version2.yaml](<../../compose.version2.yaml#L2-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `backend.build`; layer: Deployment; dòng 2–4.

  Override chọn build context của backend V2 khi chạy Compose.

```yaml
services:
  backend:
    build: ./backend/version2
```

### Câu hỏi nối tiếp và đáp án

pgAdmin trong container có dùng localhost:5434 không? → Không mặc nhiên; phải dùng địa chỉ network phù hợp, thường service postgres:5432 trong cùng network.

### Cần tránh khi trả lời

Không dùng docker compose down -v trong buổi demo nếu cần giữ dữ liệu.

### Gợi ý demo

Trong pgAdmin xem constraints/indexes của booking_commitments; chỉ SELECT thông tin schema và dữ liệu tổng hợp.
