# Câu hỏi nâng cao và phản biện

Backend V2 · Tài liệu ôn tập nội bộ · Đối chiếu source ngày 20/11/2026.

[Hướng dẫn đọc](README.md) · [Tra cứu source](05-SOURCE-CODE-QUICK-REFERENCE.md) · [Hạn chế](06-KEY-LIMITATIONS.md)

## Mục lục

- [Q081 — V2 thực sự có Clean Architecture hay chỉ đổi thư mục?](#q081)
- [Q082 — Nếu đổi PostgreSQL sang MySQL, chỉ thay adapter là đủ không?](#q082)
- [Q083 — Hai request cùng thấy slot trống thì ngăn double booking thế nào?](#q083)
- [Q084 — Thứ tự khóa nhằm tránh vấn đề gì và có hết deadlock không?](#q084)
- [Q085 — Database trigger bảo vệ gì khi ứng dụng hoặc SQL khác ghi dữ liệu?](#q085)
- [Q086 — Transaction, outbox và noRollbackFor có mâu thuẫn không?](#q086)
- [Q087 — Nếu student gọi trực tiếp admin API hoặc đổi object ID thì sao?](#q087)
- [Q088 — httpOnly, CORS và prepared queries có nghĩa đã chống hết XSS/CSRF/SQL injection không?](#q088)
- [Q089 — Logout, refresh token bị đánh cắp và JWT secret lộ được xử lý thế nào?](#q089)
- [Q090 — BFF chạy nhiều replicas có thể làm hỏng refresh rotation không?](#q090)
- [Q091 — NEED và HYBRID có bảo đảm không ai bị bỏ đói hoặc thao túng điểm không?](#q091)
- [Q092 — Tối ưu fairness có luôn làm utilization tăng không?](#q092)
- [Q093 — Vì sao Gini bằng 0 hoặc max/min bằng 1 vẫn có thể gây hiểu nhầm?](#q093)
- [Q094 — Làm sao chứng minh kết quả mô phỏng có giá trị nghiên cứu?](#q094)
- [Q095 — Nếu báo cáo ghi Gini giảm 0,25 xuống 0,10 thì em chứng minh thế nào?](#q095)
- [Q096 — Hệ thống chịu được 1.000 người dùng đồng thời không?](#q096)
- [Q097 — Khi có hàng triệu booking, cần tối ưu ở đâu trước?](#q097)
- [Q098 — Nếu DB hoặc SMTP hỏng giữa demo thì bảo vệ tính đúng như thế nào?](#q098)
- [Q099 — Điều gì còn phải làm trước khi dùng thật trong trường?](#q099)
- [Q100 — Đóng góp thực sự của đồ án là gì nếu dùng framework và thuật toán quen thuộc?](#q100)

<a id="q081"></a>

## Q081. V2 thực sự có Clean Architecture hay chỉ đổi thư mục?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, có bằng chứng ranh giới thật: Maven modules, ports, adapters và boundary test chặn dependency Spring/JPA/JDBC từ Domain/Application. Luồng confirm còn tách quyết định domain khỏi đọc/ghi DB. Nhưng em không tuyên bố “clean tuyệt đối”: Application phụ thuộc JSON/validation libraries, nhiều rule nằm trong services và DataAccess dùng operation strings/Row. Đây là mức tách thực tế cần đánh giá bằng thay đổi và tests.

### Giải thích để hiểu

[Phản biện source] Một kiến trúc không được chứng minh chỉ bằng test forbidden imports: semantic coupling qua tên operation và schema vẫn tồn tại. Xem module pom, ConfirmBooking và QueryCatalog để phân biệt compile-time dependency với knowledge coupling. Cải tiến typed ports có thể giảm string coupling nhưng tăng boilerplate; đây là đề xuất, chưa làm.

### Source Code Evidence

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

- [backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java#L61-L69>)

  Lớp/tên khai báo: `ModuleBoundaryTest`; method hoặc vị trí khai báo: `everyApplicationDataOperationIsResolvedByTheInfrastructureCatalog`; layer: Web tests; dòng 61–69.

  Test đối chiếu operation key với SQL catalog, không tự chứng minh query đúng nghiệp vụ.

```java
    void everyApplicationDataOperationIsResolvedByTheInfrastructureCatalog() throws Exception {
        var operation = Pattern.compile("[A-Za-z]+Service\\.[A-Za-z]+\\.[0-9]+");
        Set<String> operations = new HashSet<>();
        for (Bytecode file : classes(BookingService.class)) {
            var matcher = operation.matcher(new String(file.bytes(), StandardCharsets.ISO_8859_1));
            while (matcher.find()) operations.add(matcher.group());
        }
        assertTrue(operations.size() >= 70, "Query boundary must cover all migrated operations");
        for (String name : operations) assertFalse(QueryCatalog.sql(name).isBlank(), name);
```

### Câu hỏi nối tiếp và đáp án

Nếu đổi tên operation mà quên catalog thì sao? → Có thể lỗi runtime; boundary catalog test giảm rủi ro theo pattern nó kiểm, không thay mọi type safety.

### Cần tránh khi trả lời

Không đáp rằng giảng viên sai chỉ vì sơ đồ có bốn tầng.

<a id="q082"></a>

## Q082. Nếu đổi PostgreSQL sang MySQL, chỉ thay adapter là đủ không?

**Độ khó:** Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, không đủ. Ports giảm phụ thuộc Java vào JDBC, nhưng persistence đang dùng PostgreSQL range/exclusion constraints, enum, JSONB, advisory locks, SQL catalog và ORM metadata. Phải thiết kế lại cách giữ invariant cạnh tranh, migrations/queries và chạy lại tests. Việc thay adapter có thể giữ use-case API, không chứng minh semantics database thay thế tương đương.

### Giải thích để hiểu

[Source + trade-off] booking_commitments dùng GiST EXCLUDE với &&; gateway dùng pg_advisory_xact_lock_shared và tstzrange. Đây là lựa chọn chuyên biệt đổi lấy integrity. Trong hệ thống hiện tại, modular monolith phù hợp transaction chung hơn tách microservices vội vàng; tách sẽ thêm consistency/network concerns.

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

### Câu hỏi nối tiếp và đáp án

Vậy DIP có vô ích không? → Không; nó cô lập chỗ thay đổi code, nhưng không xóa chi phí chuyển semantics hoặc dữ liệu.

### Cần tránh khi trả lời

Không gọi database-agnostic chỉ vì dùng interface/JPA.

<a id="q083"></a>

## Q083. Hai request cùng thấy slot trống thì ngăn double booking thế nào?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, kiểm tra trước trên UI không đủ. Với confirmation, gateway khóa các users liên quan theo thứ tự, khóa catalog/slot/bookings rồi đọc lại facts; domain kiểm rule trong transaction. PostgreSQL còn có exclusion constraint cho giảng viên và từng người trong booking_commitments. Hai pending có thể cùng tồn tại, nhưng không được suy ra cả hai có quyền cùng confirmed.

### Giải thích để hiểu

[Source] Race điển hình: T1/T2 đều đọc trống trước write. Transaction chỉ atomic không tự serialize predicate đó; ordered locks và storage invariant mới xử lý cạnh tranh. Khi constraint từ chối, PostgresErrors đọc SQLSTATE 23P01 và constraint name để trả lỗi phù hợp. Không xử lý bằng sleep hoặc kiểm một lần ngoài transaction.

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

Nếu bỏ mọi application checks rồi ghi SQL trực tiếp thì sao? → Constraint vẫn bảo vệ invariant đã encode, không bảo vệ mọi rule như ownership hay notice.

### Cần tránh khi trả lời

Không trả lời chỉ “dùng @Transactional nên không trùng”.

### Gợi ý demo

Mở BookingDatabaseSafetyIntegrationTest làm bằng chứng test design; không tuyên bố test vừa chạy đạt.

<a id="q084"></a>

## Q084. Thứ tự khóa nhằm tránh vấn đề gì và có hết deadlock không?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, source cố gắng khóa users theo UUID chuỗi rồi catalog, slot và bookings. Cùng một thứ tự giúp giảm khả năng hai transaction giữ chéo tài nguyên và chờ nhau. Gateway còn kiểm tập affected users sau khi khóa để phát hiện dữ liệu thay đổi. Nhưng không thể kết luận deadlock không bao giờ xảy ra: cần xét mọi luồng ghi, triggers và workload.

### Giải thích để hiểu

[Source + lý thuyết] Nếu T1 khóa A rồi B còn T2 khóa B rồi A, vòng chờ có thể hình thành. Chuẩn hóa order giải quyết một lớp rủi ro, không thay timeout/retry policy và quan sát lock waits. Khi gặp database transaction bị abort, không tiếp tục query trong cùng transaction như chưa có lỗi.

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

Tại sao không retry vô hạn? → Có thể khuếch đại tải và che lỗi; retry cần giới hạn, backoff và tính idempotent.

### Cần tránh khi trả lời

Không chứng minh absence of deadlock chỉ bằng việc có ORDER BY.

<a id="q085"></a>

## Q085. Database trigger bảo vệ gì khi ứng dụng hoặc SQL khác ghi dữ liệu?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, V19 tạo commitments cho lecturer, owner và members của booking CONFIRMED, và đồng bộ khi status/membership thay đổi. Exclusion theo user và time_range chặn overlap, kể cả luồng JDBC không đi qua domain method. V5 còn denormalize lecturer/time range từ slot. Tuy vậy trigger chỉ bảo vệ invariants đã viết, không thay kiểm quyền ở API.

### Giải thích để hiểu

[Source] sync_booking_commitments khóa booking FOR NO KEY UPDATE, xóa tập cũ rồi dựng lại trong transaction; insert bị conflict khiến transaction không hoàn thành. Migration backfill có chủ ý fail nếu dữ liệu lịch sử đã xung đột, không âm thầm xóa dữ liệu. ON UPDATE/DELETE triggers có scope cụ thể, phải đọc event list thay vì nói mọi thay đổi bất kỳ đều được bảo vệ.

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

Tại sao migration có thể fail trên DB cũ? → Nó phát hiện confirmed overlaps đã tồn tại; cần xử lý dữ liệu theo quyết định nghiệp vụ, không bỏ constraint.

### Cần tránh khi trả lời

Không gọi database user có toàn quyền là bị domain authorization hạn chế.

<a id="q086"></a>

## Q086. Transaction, outbox và noRollbackFor có mâu thuẫn không?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, thông thường lỗi làm rollback các ghi booking/audit/outbox cùng nhau. Nhưng có exception có chủ ý phải giữ thay đổi: refresh-token reuse cần commit revocation trước khi trả 401; offer hết hạn cần giữ EXPIRED trước khi trả lỗi. UnitOfWork được adapter chuyển thành Spring transaction attributes, còn SMTP được worker gửi ngoài transaction nghiệp vụ. Đây là semantics được thiết kế riêng, không phải tắt rollback toàn cục.

### Giải thích để hiểu

[Source] UseCaseTransactions chuyển readOnly/propagation/isolation/noRollbackFor sang Spring; confirm dùng TransactionTemplate qua Transactions port. Nếu SMTP đã gửi nhưng finish chưa commit, job có thể gửi lại: outbox giải quyết mất ý định gửi, không tạo transaction nguyên tử với mail server. Cần audit/metrics để nhận biết retry và DEAD.

### Source Code Evidence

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

### Câu hỏi nối tiếp và đáp án

Nếu bỏ noRollbackFor của reuse thì nguy hiểm gì? → Việc revoke có thể rollback theo exception, làm mất tác dụng phản ứng phát hiện reuse.

### Cần tránh khi trả lời

Không nói mọi exception đều phải rollback hoặc mọi response lỗi đều không đổi dữ liệu.

<a id="q087"></a>

## Q087. Nếu student gọi trực tiếp admin API hoặc đổi object ID thì sao?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, API không tin frontend. ResearchController có @PreAuthorize ADMIN; Security kiểm JWT và user state; booking đọc/sửa còn kiểm owner/member/lecturer. Tuy nhiên em không khẳng định đã loại hết IDOR chỉ vì một endpoint an toàn. Cần kiểm theo actor × resource × action, gồm list, detail, export và cập nhật.

### Giải thích để hiểu

[Source + kiểm chứng đề xuất] Role sai và object không thuộc quyền là hai negative cases khác nhau. UUID chỉ giảm đoán ID, không phải authorization. DTO trả email/meeting notes có thể nhạy cảm dù token không lộ. Demo nên dùng hai tài khoản tổng hợp khác owner, không thử vào dữ liệu thật.

### Source Code Evidence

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

Có role lecturer là được confirm mọi booking không? → Không; domain so actor.id với lecturerId.

### Cần tránh khi trả lời

Không gọi thử endpoint trái quyền ngoài môi trường được phép.

### Gợi ý demo

Chuẩn bị expected 401/403/404 theo handler và test; chỉ ghi PASS khi quan sát response thật.

<a id="q088"></a>

## Q088. httpOnly, CORS và prepared queries có nghĩa đã chống hết XSS/CSRF/SQL injection không?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, không. httpOnly cản JavaScript đọc token nhưng script độc hại cùng origin vẫn có thể gửi request. Backend dùng bearer nên tắt CSRF cho boundary đó; BFF dùng cookies có SameSite và kiểm Origin ở một số route ghi. JdbcDataAccess bind parameters và lấy SQL từ catalog, giảm injection, nhưng cần review mọi dynamic SQL/route chứ không khẳng định an toàn tuyệt đối.

### Giải thích để hiểu

[Source + rủi ro] isSameOriginRequest chấp nhận thiếu Origin; login route không gọi helper này, nên coverage các route và login-CSRF cần kiểm riêng. CORS là chính sách browser, không chặn non-browser client. Kiểm attack surface bao gồm endpoint export, URL inputs và rendering nội dung; chưa có pentest toàn diện trong bằng chứng hiện tại.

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

- [frontend/lib/auth/request-origin.ts](<../../frontend/lib/auth/request-origin.ts#L2-L11>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `isSameOriginRequest`; layer: Frontend BFF; dòng 2–11.

  Helper xác định request cùng origin; trường hợp thiếu Origin cần được đánh giá riêng.

```typescript
export function isSameOriginRequest(request: Request): boolean {
  const origin = request.headers.get("origin");
  if (!origin) return true; // Non-browser API clients may omit Origin.
  try {
    const target = new URL(request.url);
    const configured = process.env.APP_ORIGIN;
    // Host is the actual request destination. Do not trust forwarded host headers.
    if (!configured && request.headers.get("host")) target.host = request.headers.get("host")!;
    const expected = configured ? new URL(configured).origin : target.origin;
    return new URL(origin).origin === expected;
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

### Câu hỏi nối tiếp và đáp án

HttpOnly có ngăn XSS thao tác tài khoản không? → Không; nó giảm token theft qua đọc cookie, không vô hiệu hóa mọi hành động same-origin.

### Cần tránh khi trả lời

Đây là khoảng trống cần kiểm, không tự kết luận exploit đã tái hiện.

<a id="q089"></a>

## Q089. Logout, refresh token bị đánh cắp và JWT secret lộ được xử lý thế nào?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, logout phía backend revoke sessions và tăng version user để access JWT cũ bị từ chối khi kiểm tài khoản. Refresh token được rotation; phát hiện token cũ bị dùng lại sẽ revoke mọi phiên theo logic hiện tại. Nếu JWT signing secret lộ thì rủi ro nghiêm trọng hơn, cần đổi secret và thu hồi/review phiên, không chỉ xóa cookie browser. Các cơ chế này có giới hạn và phải kiểm runtime.

### Giải thích để hiểu

[Source] AccountIdentity kiểm ver và role hiện tại; token hợp lệ về chữ ký chưa đủ. Attacker dùng refresh token mới trước người thật vẫn có thể gây thiệt hại trước khi reuse được phát hiện. Policy logout hiện thu hồi toàn bộ sessions của user, không chỉ một thiết bị. Không công khai secret hay token trong minh chứng.

### Source Code Evidence

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L145-L148>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `logout`; layer: Application; dòng 145–148.

  Logout gọi thu hồi phiên ở server, không chỉ xóa cookie.

```java
    public void logout(AccessIdentity jwt) {
        User user = currentUserService.lock(jwt);
        sessionRevocationService.revokeAllSessions(user, false);
    }
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java#L21-L30>)

  Lớp/tên khai báo: `SessionRevocationService`; method hoặc vị trí khai báo: `revokeAllSessions`; layer: Application; dòng 21–30.

  authVersion tăng và refresh tokens bị revoke giúp vô hiệu hóa phiên cũ.

```java
    public void revokeAllSessions(User user, boolean invalidateResetTokens) {
        // authVersion là phiên bản đăng nhập, không phải @Version chống ghi đè entity.
        // JWT cũ giữ version cũ nên bị từ chối dù exp của nó chưa hết hạn.
        user.setAuthVersion(Math.addExact(user.getAuthVersion(), 1));
        user.setUpdatedAt(clock.instant());
        refreshTokenRepository.revokeAll(user.getId(), clock.instant());
        if (invalidateResetTokens) {
            passwordResetTokenRepository.invalidateAll(user.getId(), clock.instant());
        }
        userRepository.save(user);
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

Chỉ xóa cookie frontend có revoke token đã bị copy không? → Không; server phải có cơ chế vô hiệu hóa hoặc chờ expiry.

### Cần tránh khi trả lời

Không nói refresh rotation ngăn được mọi hình thức đánh cắp token.

<a id="q090"></a>

## Q090. BFF chạy nhiều replicas có thể làm hỏng refresh rotation không?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, có rủi ro. Map coalescing ở globalThis chỉ được chia sẻ trong một Node process. Nếu hai replica nhận cùng refresh token cũ, cả hai có thể gọi refresh; một lần rotation thành công, lần sau bị xem là reuse và revoke phiên. Bộ nhớ cục bộ không giải quyết đồng bộ phân tán. Cần đo và thiết kế phối hợp khi scale, không chỉ tăng replica count.

### Giải thích để hiểu

[Source + rủi ro chưa tái hiện trong nhiệm vụ này] Cửa sổ handover 3 giây giúp request đồng thời trong cùng process, không cross-process. Cải tiến có thể là thiết kế refresh protocol/idempotency phối hợp phía server hoặc cơ chế shared coordination; phải đánh giá security trade-off trước triển khai. Sticky routing chỉ giảm một số tình huống, không chứng minh đúng.

### Source Code Evidence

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

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java#L21-L30>)

  Lớp/tên khai báo: `SessionRevocationService`; method hoặc vị trí khai báo: `revokeAllSessions`; layer: Application; dòng 21–30.

  authVersion tăng và refresh tokens bị revoke giúp vô hiệu hóa phiên cũ.

```java
    public void revokeAllSessions(User user, boolean invalidateResetTokens) {
        // authVersion là phiên bản đăng nhập, không phải @Version chống ghi đè entity.
        // JWT cũ giữ version cũ nên bị từ chối dù exp của nó chưa hết hạn.
        user.setAuthVersion(Math.addExact(user.getAuthVersion(), 1));
        user.setUpdatedAt(clock.instant());
        refreshTokenRepository.revokeAll(user.getId(), clock.instant());
        if (invalidateResetTokens) {
            passwordResetTokenRepository.invalidateAll(user.getId(), clock.instant());
        }
        userRepository.save(user);
```

### Câu hỏi nối tiếp và đáp án

Một container frontend có loại hết race không? → Không hết mọi race; chỉ phù hợp assumption một process mà source comment nêu.

### Cần tránh khi trả lời

Không mô tả Redis/distributed lock như thành phần đã có.

<a id="q091"></a>

## Q091. NEED và HYBRID có bảo đảm không ai bị bỏ đói hoặc thao túng điểm không?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, chưa có bảo đảm đó. NEED dùng lịch sử tiếp cận và thời gian chờ làm đại diện cho nhu cầu; HYBRID cộng thêm điểm ngẫu nhiên có seed. Chúng không xác minh mức độ khó khăn học tập thật của sinh viên và source không đưa ra chứng minh giới hạn chờ tối đa. Cần kiểm phân bố người không được phục vụ, không chỉ điểm trung bình.

### Giải thích để hiểu

[Source + phản biện] Starvation là một người chờ rất lâu nhưng liên tục không được chọn. Cap, trạng thái eligible và lịch sử làm thay đổi tập cạnh tranh; tăng trọng số waiting có thể giúp nhưng chưa chứng minh loại bỏ starvation dưới mọi arrival pattern. Nếu tự khai nhu cầu trong tương lai, cần cơ chế xác minh; hiện score không phải mô hình nhận dạng nhu cầu học thuật.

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

Seed cố định có chống thao túng không? → Nó hỗ trợ tái lập; không tự tạo tính công bằng hay bảo mật.

### Cần tránh khi trả lời

Không khẳng định thuật toán hiện tại có starvation freedom hoặc strategy-proofness.

<a id="q092"></a>

## Q092. Tối ưu fairness có luôn làm utilization tăng không?

**Độ khó:** Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, không nhất thiết. Phân phối cơ hội đều và sử dụng nhiều slot là hai mục tiêu khác nhau. Một chính sách có thể chọn người ít được tư vấn nhưng người đó từ chối offer, làm giảm utilization. Khi so sánh cần xem cả Gini, utilization, tỷ lệ từ chối và thời gian chờ trong cùng điều kiện dữ liệu; em không chọn một chỉ số đẹp để kết luận thắng toàn diện.

### Giải thích để hiểu

[Ví dụ minh họa, không phải kết quả chạy] Với hai sinh viên, số lượt [2,0] có tổng hai và Gini 0,5; [1,1] có cùng tổng nhưng Gini 0. Ngược lại [0,0] có Gini 0 theo quy ước code nhưng không phục vụ ai. Do đó không thể suy ra throughput từ Gini. Trọng số cần phản ánh mục tiêu được các bên chấp nhận và được kiểm bằng sensitivity analysis.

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

### Câu hỏi nối tiếp và đáp án

Chọn bộ trọng số tốt nhất bằng cách nào? → Định nghĩa mục tiêu trước, thử nhiều kịch bản/seed và báo cáo trade-off; chưa có bộ tối ưu phổ quát.

### Cần tránh khi trả lời

Các vector ở đây là ví dụ tính tay, không phải dữ liệu pilot.

<a id="q093"></a>

## Q093. Vì sao Gini bằng 0 hoặc max/min bằng 1 vẫn có thể gây hiểu nhầm?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, Gini bằng 0 chỉ nói phân phối được đo là đều, kể cả khi tất cả đều không được phục vụ. positiveRatio loại các giá trị bằng 0 trước khi tính max/min, nên [0,1,1] cho ratio 1 dù có một người chưa được tiếp cận. Vì vậy phải công bố population, số người zero-access và tổng số lượt cùng với metric.

### Giải thích để hiểu

[Source + tính tay] ResearchMetricsService trả Gini 0 khi tổng bằng 0; positiveRatio trả 1 nếu không có giá trị dương. Với [0,1,1], Gini bằng 1/3 nhưng positiveRatio bằng 1. Đây là khác biệt định nghĩa chứ không phải bằng chứng hàm tính sai. Nếu đổi định nghĩa metric phải version metadata để không so kết quả khác định nghĩa như cùng một phép đo.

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

### Câu hỏi nối tiếp và đáp án

Có nên bỏ sinh viên zero-access để Gini đẹp hơn? → Không nếu mục tiêu là toàn bộ population; thay population phải giải thích và báo cáo rõ.

### Cần tránh khi trả lời

Không gọi positiveRatio là tỷ lệ max/min trên tất cả sinh viên.

<a id="q094"></a>

## Q094. Làm sao chứng minh kết quả mô phỏng có giá trị nghiên cứu?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, replay xác nhận cùng snapshot cho kết quả nhất quán, nhưng chưa chứng minh mô hình giống đời thật hoặc chính sách tốt hơn có ý nghĩa thống kê. Em cần nhiều seed, nhiều mức tải và phân bố, dùng cùng dataset giữa các policy để so sánh có kiểm soát, rồi công bố độ biến động. Bước pilot thực tế vẫn cần thiết để kiểm giá trị ngoài mô phỏng.

### Giải thích để hiểu

[Source + phương pháp đề xuất] Generator hiện có affinity, popularity và hành vi accept/decline/timeout giả lập. Các giả định này ảnh hưởng thứ hạng policy. Có thể so chênh lệch metrics theo từng seed ghép cặp, báo cáo khoảng tin cậy và sensitivity theo weights/cap. Đó là kế hoạch đánh giá bổ sung, không phải kết quả thống kê đã có. Không coi hàng nghìn candidate trong một run là hàng nghìn thí nghiệm độc lập.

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

Replay PASS có xác nhận mô hình đúng không? → Không; tái lập và external validity là hai tiêu chí khác nhau.

### Cần tránh khi trả lời

Không tự đưa p-value, confidence interval hay số người tham gia chưa được đo.

<a id="q095"></a>

## Q095. Nếu báo cáo ghi Gini giảm 0,25 xuống 0,10 thì em chứng minh thế nào?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, bản DOCX có câu đó ở ABSTRACT, nhưng em chưa tìm thấy artifact thí nghiệm xác nhận con số trong lần đối chiếu này. Em không dùng nó như kết quả đã được kiểm chứng. Để bảo vệ, cần dataset hoặc snapshot, seed, policy parameters, phiên bản engine, định nghĩa metrics và file kết quả tương ứng. Nếu thiếu, phải sửa cách diễn đạt trong báo cáo trước khi nộp chính thức.

### Giải thích để hiểu

[Tài liệu so với source] DOCX còn mô tả backend ở phần hướng phát triển trong khi repository hiện có backend V2 Spring Boot. Điều này cho thấy tài liệu chưa đồng bộ với trạng thái code. Chưa có bằng chứng không đồng nghĩa đã chứng minh con số sai, nhưng không đủ để tuyên bố hiệu quả. Nhiệm vụ này ghi nhận sai lệch, không tự sửa DOCX hay chạy lại để tìm một seed khớp số đẹp.

### Source Code Evidence

- [document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<../../document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)

  Mục ABSTRACT; Chapter 5 — Future Works (DOCX không có số dòng ổn định).

  Trích nguyên văn abstract để nhận diện claim cần artifact xác minh; không dùng nó như kết quả đã đo.

```text
hybrid allocation schemes that lower the Gini coefficient from 0.25 to 0.10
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

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

### Câu hỏi nối tiếp và đáp án

Nếu hội đồng yêu cầu xem kết quả gốc ngay? → Mở artifact nếu có; nếu chưa có thì nói rõ chưa xác minh và không dùng con số làm kết luận.

### Cần tránh khi trả lời

Không biến số trong abstract thành kết quả chạy mới; không chọn seed sau khi biết kết quả.

<a id="q096"></a>

## Q096. Hệ thống chịu được 1.000 người dùng đồng thời không?

**Độ khó:** Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, em chưa có load test để xác nhận. SSE giới hạn 64 kết nối trong mỗi process, mỗi kết nối có thời hạn và polling; số người dùng cũng không bằng số request hoặc số stream đồng thời. Xác thực đọc trạng thái user từ DB và thao tác booking dùng khóa, nên phải đo workload thực tế trước khi nêu capacity.

### Giải thích để hiểu

[Source + kế hoạch đo] Xác định tỷ lệ đọc lịch, tạo booking, confirm, refresh và stream; đo throughput, p95/p99 latency, error rate, connection pool và lock waits. Kiểm riêng burst vào cùng một slot vì tải đều trên nhiều slot có thể che contention. Tăng replica còn gặp giới hạn refresh coordination và SSE process-local. Không quy đổi 64 stream thành giới hạn 64 tài khoản toàn hệ thống.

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

### Câu hỏi nối tiếp và đáp án

CPU thấp có chứng minh hệ thống đủ nhanh không? → Không; request có thể chờ DB locks hoặc I/O.

### Cần tránh khi trả lời

1.000 là giả thiết phản biện, không phải benchmark đã đạt.

<a id="q097"></a>

## Q097. Khi có hàng triệu booking, cần tối ưu ở đâu trước?

**Độ khó:** Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, cần đo query chậm và execution plan trước. Em xem các truy vấn theo user, semester, thời gian và trạng thái; kiểm index có được dùng, pagination và số round-trip. Thêm index có chi phí ghi, đặc biệt hệ thống còn commitments và triggers. Em không khẳng định đã hỗ trợ hàng triệu bản ghi chỉ vì có PostgreSQL và repository.

### Giải thích để hiểu

[Source + đề xuất] QueryCatalog chứa SQL theo operation; JDBC và JPA cùng tồn tại nên phải theo dõi cả hai đường. Với EXPLAIN ANALYZE, câu lệnh thực sự chạy nên chỉ thử trên môi trường phù hợp. Đánh giá tăng dữ liệu lịch sử, phân bố lệch và transaction contention. Partitioning, cache hay archive chỉ là lựa chọn sau khi xác định bottleneck; cache không thay kiểm cuối khi confirm.

### Source Code Evidence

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

Có nên cache kết quả slot available không? → Có thể cho đọc với chiến lược invalidation, nhưng khi ghi vẫn phải kiểm lại và dùng constraints.

### Cần tránh khi trả lời

Không tuyên bố có N+1 cụ thể, index thiếu cụ thể hoặc tốc độ cải thiện khi chưa đo.

<a id="q098"></a>

## Q098. Nếu DB hoặc SMTP hỏng giữa demo thì bảo vệ tính đúng như thế nào?

**Độ khó:** Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, nếu DB không commit thì không coi booking thành công. Ý định gửi thông báo được lưu trong outbox cùng nghiệp vụ; SMTP lỗi sẽ retry theo trạng thái delivery và có thể tới DEAD. Nếu SMTP đã nhận mail nhưng worker chưa ghi finish rồi bị dừng, lần retry có thể gửi trùng. Vì vậy không cam kết exactly-once email.

### Giải thích để hiểu

[Source + vận hành đề xuất] Theo dõi queue age, attempts và DEAD; khôi phục SMTP rồi kiểm retry bằng dữ liệu demo. Named volume giúp dữ liệu tồn tại qua việc tạo lại container, nhưng không thay backup hay restore drill. RPO là mức mất dữ liệu chấp nhận được; RTO là thời gian khôi phục mục tiêu, cả hai chưa có số đo được xác nhận trong tài liệu kiểm chứng.

### Source Code Evidence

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

### Câu hỏi nối tiếp và đáp án

Docker volume có phải bản sao lưu không? → Không; mất volume/host vẫn có thể mất dữ liệu.

### Cần tránh khi trả lời

Không hứa zero data loss, thời gian khôi phục hay email exactly-once chưa kiểm chứng.

<a id="q099"></a>

## Q099. Điều gì còn phải làm trước khi dùng thật trong trường?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, ngoài kiểm thử và vận hành, cần xác minh danh tính và quyền người đăng ký. RegisterRequest hiện cho chọn STUDENT hoặc LECTURER, và AuthService gán role từ request rồi tạo lecturer profile; không cho đăng ký ADMIN nhưng điều đó chưa chứng minh người chọn LECTURER là giảng viên thật. Đây là chính sách cần chốt trước khi dùng dữ liệu thật.

### Giải thích để hiểu

[Source + khoảng trống triển khai] Cần cơ chế phê duyệt hoặc tích hợp danh tính nhà trường, rồi kiểm các endpoint theo role. Các việc khác gồm TLS/secret management tại môi trường triển khai, backup-restore, giám sát, kiểm bảo mật và hoàn tất test baseline. Không suy ra cấu hình reverse proxy bên ngoài từ việc chưa thấy trong repo. Hiện đây là sản phẩm có implementation và giới hạn cần kiểm, chưa đủ bằng chứng production readiness.

### Source Code Evidence

- [backend/version2/domain/src/main/java/eiu/officehours/domain/enums/RegistrationRole.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/enums/RegistrationRole.java#L4-L7>)

  Lớp/tên khai báo: `RegistrationRole`; method hoặc vị trí khai báo: `enum declaration`; layer: Domain; dòng 4–7.

  Enum chỉ cho STUDENT/LECTURER ở registration, không cho ADMIN.

```java
public enum RegistrationRole {
    STUDENT,
    LECTURER
}
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L61-L65>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `register`; layer: Application; dòng 61–65.

  Role được lấy từ request; chưa thể coi đó là xác minh danh tính giảng viên.

```java
                        .role(UserRole.valueOf(request.getRole().name()))
                        .department(normalizeDepartment(request.getDepartment()))
                        .passwordHash(passwordEncoder.encode(request.getPassword()))
                        .createdAt(clock.instant())
                        .updatedAt(clock.instant())
```

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L51-L62>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `register`; layer: Application; dòng 51–62.

  Đăng ký tạo user và profile theo role request; xem toàn method để kiểm policy.

```java
    public AuthUserResponse register(RegisterRequest request) {
        String email = request.getEmail().strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new AppException(UserError.EMAIL_ALREADY_EXISTS);
        }

        User user =
                User.builder()
                        .email(email)
                        .fullName(request.getFullName().strip())
                        .role(UserRole.valueOf(request.getRole().name()))
                        .department(normalizeDepartment(request.getDepartment()))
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

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

```text
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
```

### Câu hỏi nối tiếp và đáp án

Người đăng ký có tự chọn ADMIN được không? → Enum request hiện chỉ có STUDENT và LECTURER; vẫn phải kiểm các đường quản trị riêng.

### Cần tránh khi trả lời

Không nói đã tích hợp SSO hoặc đã xác minh danh tính giảng viên; không gọi lựa chọn role hợp lệ là exploit đã tái hiện.

<a id="q100"></a>

## Q100. Đóng góp thực sự của đồ án là gì nếu dùng framework và thuật toán quen thuộc?

**Độ khó:** Very Hard · **Ưu tiên:** Rất cao

### Trả lời khi bảo vệ

Dạ, đóng góp có thể bảo vệ là tích hợp bài toán tư vấn thành luồng có kiểm quyền, kiểm lịch và toàn vẹn dữ liệu, cùng cơ chế phân bổ có audit, snapshot và replay để giải thích quyết định. Em không nhận FCFS, Gini hay JWT là phát minh của nhóm. Giá trị nằm ở thiết kế, triển khai và kiểm chứng trong phạm vi cụ thể; hiệu quả với người dùng thật còn cần đánh giá.

### Giải thích để hiểu

[Source + giới hạn kết luận] Có thể chứng minh đóng góp kỹ thuật bằng một trace confirm, một tình huống conflict và một allocation replay có dữ liệu gốc. Muốn tuyên bố đóng góp khoa học mạnh hơn cần giả thuyết, baseline, protocol thí nghiệm và kết quả có thể tái lập. Đóng góp cá nhân phải dựa trên công việc/commit đã xác minh, không lấy toàn bộ repository làm thành tích của một người.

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

Điểm mới có bắt buộc là thuật toán hoàn toàn mới không? → Không với đóng góp kỹ thuật ứng dụng, nhưng phải mô tả đúng phạm vi và không nhận kết quả nghiên cứu chưa có.

### Cần tránh khi trả lời

Kết thúc bằng điều đã chứng minh và giới hạn còn lại, không khẳng định hệ thống tối ưu hay tốt nhất.
