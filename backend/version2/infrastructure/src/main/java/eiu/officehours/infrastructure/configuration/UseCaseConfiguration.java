package eiu.officehours.infrastructure.configuration;

import eiu.officehours.application.mapper.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.service.*;
import eiu.officehours.application.settings.*;
import eiu.officehours.application.validation.*;
import eiu.officehours.infrastructure.persistence.JdbcDataAccess;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.validation.annotation.Validated;

import tools.jackson.databind.ObjectMapper;

import java.time.*;

@Configuration(proxyBeanMethods = false)
public class UseCaseConfiguration {
    @Bean
    DataAccess dataAccess(JdbcTemplate jdbc) {
        return new JdbcDataAccess(jdbc);
    }

    @Bean
    PasswordHasher passwordHasher(PasswordEncoder encoder) {
        return new PasswordHasher() {
            public String encode(CharSequence value) {
                return encoder.encode(value);
            }

            public boolean matches(CharSequence value, String hash) {
                return encoder.matches(value, hash);
            }
        };
    }

    @Bean
    TokenIssuer tokenIssuer(JwtEncoder encoder, JwtProperties config) {
        return (id, role, version, issuedAt, expiresAt) -> {
            JwtClaimsSet claims =
                    JwtClaimsSet.builder()
                            .subject(id.toString())
                            .issuer(config.getIssuer())
                            .audience(java.util.List.of(config.getAudience()))
                            .issuedAt(issuedAt)
                            .expiresAt(expiresAt)
                            .claim("role", role)
                            .claim("ver", version)
                            .build();
            return encoder.encode(
                            JwtEncoderParameters.from(
                                    JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                    .getTokenValue();
        };
    }

    @Bean
    @Validated
    @ConfigurationProperties("app.waitlist")
    WaitlistProperties waitlistProperties() {
        return new WaitlistProperties();
    }

    @Bean
    @Validated
    @ConfigurationProperties("app.jwt")
    JwtProperties jwtProperties() {
        return new JwtProperties();
    }

    @Bean
    @Validated
    @ConfigurationProperties("app.booking")
    BookingProperties bookingProperties() {
        return new BookingProperties();
    }

    @Bean
    @Validated
    @ConfigurationProperties("app.notifications")
    NotificationProperties notificationProperties() {
        return new NotificationProperties();
    }

    @Bean
    UserMapper userMapper() {
        return org.mapstruct.factory.Mappers.getMapper(UserMapper.class);
    }

    @Bean
    AvailabilityMapper availabilityMapper() {
        return org.mapstruct.factory.Mappers.getMapper(AvailabilityMapper.class);
    }

    @Bean
    ScheduleMapper scheduleMapper() {
        return org.mapstruct.factory.Mappers.getMapper(ScheduleMapper.class);
    }

    @Bean
    AvailabilityValidator availabilityValidator() {
        return new AvailabilityValidator();
    }

    @Bean
    AllocationPolicyValidator allocationPolicyValidator(ObjectMapper mapper) {
        return new AllocationPolicyValidator(mapper);
    }

    @Bean
    ScheduleImportValidator scheduleImportValidator() {
        return new ScheduleImportValidator();
    }

    @Bean
    AllocationAuditService allocationAuditService(
            DataAccess jdbc,
            ObjectMapper mapper,
            AllocationEngine engine,
            AllocationEventRepository events,
            eiu.officehours.application.validation.AllocationPolicyValidator validator) {
        return new AllocationAuditService(jdbc, mapper, engine, events, validator);
    }

    @Bean
    AllocationEngine allocationEngine(AllocationPolicyValidator validator) {
        return new AllocationEngine(validator);
    }

    @Bean
    AllocationPolicyService allocationPolicyService(
            AllocationPolicyRepository policies,
            CurrentUserService currentUsers,
            AllocationPolicyValidator validator,
            ObjectMapper mapper,
            DataAccess jdbc) {
        return new AllocationPolicyService(policies, currentUsers, validator, mapper, jdbc);
    }

    @Bean
    AnalyticsService analyticsService(
            DataAccess jdbc,
            UserRepository users,
            SemesterRepository terms,
            SemesterService semesters,
            ResearchMetricsService metrics,
            Clock clock,
            ZoneId institutionZone) {
        return new AnalyticsService(jdbc, users, terms, semesters, metrics, clock, institutionZone);
    }

    @Bean(initMethod = "initializeDummyPasswordHash")
    AuthService authService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordHasher passwordEncoder,
            RandomTokenService randomTokenService,
            TokenIssuer tokenIssuer,
            JwtProperties jwtProperties,
            Clock clock,
            SessionRevocationService sessionRevocationService,
            LecturerProfileService lecturerProfileService,
            CurrentUserService currentUserService,
            NotificationQueueService notificationQueueService,
            UserMapper userMapper) {
        return new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordResetTokenRepository,
                passwordEncoder,
                randomTokenService,
                tokenIssuer,
                jwtProperties,
                clock,
                sessionRevocationService,
                lecturerProfileService,
                currentUserService,
                notificationQueueService,
                userMapper);
    }

    @Bean
    AvailabilityService availabilityService(
            AvailabilityRuleRepository ruleRepository,
            AvailabilityExceptionRepository exceptionRepository,
            ScheduleEntryRepository scheduleEntryRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService,
            SemesterService semesterService,
            SlotGenerationService slotGenerationService,
            AvailabilityValidator availabilityValidator,
            AvailabilityMapper availabilityMapper,
            DataAccess jdbcTemplate,
            Clock clock,
            ZoneId institutionZone) {
        return new AvailabilityService(
                ruleRepository,
                exceptionRepository,
                scheduleEntryRepository,
                userRepository,
                bookingRepository,
                currentUserService,
                semesterService,
                slotGenerationService,
                availabilityValidator,
                availabilityMapper,
                jdbcTemplate,
                clock,
                institutionZone);
    }

    @Bean
    BookingService bookingService(
            BookingRepository bookings,
            BookingParticipantRepository participants,
            BookingEventRepository events,
            BookingIdempotencyRepository idempotency,
            MeetingRecordRepository records,
            NotificationService notificationService,
            UserRepository users,
            SlotRepository slots,
            SemesterRepository semesters,
            SemesterService semesterService,
            ConflictService conflicts,
            BookingProperties properties,
            DataAccess jdbc,
            ObjectMapper mapper,
            Clock clock,
            ZoneId institutionZone) {
        return new BookingService(
                bookings,
                participants,
                events,
                idempotency,
                records,
                notificationService,
                users,
                slots,
                semesters,
                semesterService,
                conflicts,
                properties,
                jdbc,
                mapper,
                clock,
                institutionZone);
    }

    @Bean
    ConflictService conflictService(
            ScheduleEntryRepository scheduleEntryRepository,
            BookingRepository bookingRepository,
            AvailabilityExceptionRepository exceptionRepository,
            WaitlistEntryRepository waitlistEntryRepository,
            BookingParticipantRepository participantRepository,
            ZoneId institutionZone) {
        return new ConflictService(
                scheduleEntryRepository,
                bookingRepository,
                exceptionRepository,
                waitlistEntryRepository,
                participantRepository,
                institutionZone);
    }

    @Bean
    CurrentUserService currentUserService(UserRepository userRepository) {
        return new CurrentUserService(userRepository);
    }

    @Bean
    DiscoveryService discoveryService(
            UserRepository users,
            LecturerProfileRepository profiles,
            SlotRepository slots,
            SemesterRepository semesters,
            SemesterService semesterService,
            WaitlistEntryRepository waitlists,
            ConflictService conflicts,
            Clock clock,
            ZoneId institutionZone) {
        return new DiscoveryService(
                users,
                profiles,
                slots,
                semesters,
                semesterService,
                waitlists,
                conflicts,
                clock,
                institutionZone);
    }

    @Bean
    LecturerProfileService lecturerProfileService(
            LecturerProfileRepository lecturerProfileRepository) {
        return new LecturerProfileService(lecturerProfileRepository);
    }

    @Bean
    NotificationDeliveryPreparationService notificationDeliveryPreparationService(
            UserRepository users,
            PasswordResetTokenRepository resetTokens,
            NotificationRepository notifications,
            BookingRepository bookings,
            BookingParticipantRepository participants,
            WaitlistEntryRepository waitlists,
            NotificationRenderer renderer,
            ResetTokenDerivationService derivation,
            RandomTokenService randomTokens,
            MailLinks mail,
            Clock clock) {
        return new NotificationDeliveryPreparationService(
                users,
                resetTokens,
                notifications,
                bookings,
                participants,
                waitlists,
                renderer,
                derivation,
                randomTokens,
                mail,
                clock);
    }

    @Bean
    NotificationDeliveryStateService notificationDeliveryStateService(
            DataAccess jdbc,
            NotificationDeliveryRepository deliveries,
            NotificationProperties properties,
            Clock clock) {
        return new NotificationDeliveryStateService(jdbc, deliveries, properties, clock);
    }

    @Bean
    NotificationQueueService notificationQueueService(
            NotificationDeliveryRepository deliveries,
            ResetTokenDerivationService resetTokens,
            RandomTokenService randomTokens,
            NotificationProperties properties,
            DataAccess jdbc,
            Clock clock) {
        return new NotificationQueueService(
                deliveries, resetTokens, randomTokens, properties, jdbc, clock);
    }

    @Bean
    NotificationReminderService notificationReminderService(
            DataAccess jdbc,
            NotificationProperties properties,
            UserRepository users,
            SlotRepository slots,
            BookingRepository bookings,
            BookingParticipantRepository participants,
            SemesterService semesters,
            NotificationService notifications,
            ObjectMapper mapper,
            Clock clock) {
        return new NotificationReminderService(
                jdbc,
                properties,
                users,
                slots,
                bookings,
                participants,
                semesters,
                notifications,
                mapper,
                clock);
    }

    @Bean
    NotificationRenderer notificationRenderer(ObjectMapper mapper, ZoneId institutionZone) {
        return new NotificationRenderer(mapper, institutionZone);
    }

    @Bean
    NotificationService notificationService(
            NotificationRepository notifications,
            UserRepository users,
            CurrentUserService currentUserService,
            NotificationQueueService queue,
            NotificationRenderer renderer,
            DataAccess jdbc,
            Clock clock) {
        return new NotificationService(
                notifications, users, currentUserService, queue, renderer, jdbc, clock);
    }

    @Bean
    RandomTokenService randomTokenService() {
        return new RandomTokenService();
    }

    @Bean
    RecurringBookingService recurringBookingService(
            RecurringBookingRepository series,
            UserRepository users,
            SlotRepository slots,
            BookingRepository bookings,
            BookingService bookingService,
            SemesterService semesters,
            ConflictService conflicts,
            DataAccess jdbc,
            ObjectMapper mapper,
            Clock clock,
            ZoneId institutionZone) {
        return new RecurringBookingService(
                series,
                users,
                slots,
                bookings,
                bookingService,
                semesters,
                conflicts,
                jdbc,
                mapper,
                clock,
                institutionZone);
    }

    @Bean
    ResearchMetricsService researchMetricsService() {
        return new ResearchMetricsService();
    }

    @Bean
    ResearchService researchService(
            ResearchSimulationService simulation,
            AllocationPolicyValidator validator,
            SyntheticDemandRunRepository demandRuns,
            ExperimentGroupRepository groups,
            ExperimentRepository experiments,
            AllocationPolicyRepository policies,
            CurrentUserService currentUsers,
            DataAccess jdbc,
            ObjectMapper mapper,
            Clock clock) {
        return new ResearchService(
                simulation,
                validator,
                demandRuns,
                groups,
                experiments,
                policies,
                currentUsers,
                jdbc,
                mapper,
                clock);
    }

    @Bean
    ResearchSimulationService researchSimulationService(
            AllocationEngine engine,
            AllocationPolicyValidator validator,
            ResearchMetricsService metrics) {
        return new ResearchSimulationService(engine, validator, metrics);
    }

    @Bean
    ResetTokenDerivationService resetTokenDerivationService(JwtProperties properties) {
        return new ResetTokenDerivationService(properties);
    }

    @Bean
    ScheduleImportService scheduleImportService(
            ScheduleImportValidator scheduleImportValidator,
            ScheduleService scheduleService,
            SemesterService semesterService,
            ScheduleEntryRepository scheduleEntryRepository,
            ScheduleImportRepository scheduleImportRepository,
            UserRepository userRepository,
            Clock clock) {
        return new ScheduleImportService(
                scheduleImportValidator,
                scheduleService,
                semesterService,
                scheduleEntryRepository,
                scheduleImportRepository,
                userRepository,
                clock);
    }

    @Bean
    ScheduleService scheduleService(
            ScheduleEntryRepository scheduleEntryRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService,
            SemesterService semesterService,
            ScheduleMapper scheduleMapper,
            ZoneId institutionZone,
            DataAccess jdbcTemplate,
            SlotGenerationService slotGenerationService) {
        return new ScheduleService(
                scheduleEntryRepository,
                userRepository,
                bookingRepository,
                currentUserService,
                semesterService,
                scheduleMapper,
                institutionZone,
                jdbcTemplate,
                slotGenerationService);
    }

    @Bean
    SemesterService semesterService(
            SemesterRepository semesterRepository,
            CurrentUserService currentUserService,
            ScheduleMapper scheduleMapper,
            DataAccess jdbcTemplate,
            java.time.ZoneId institutionZone) {
        return new SemesterService(
                semesterRepository,
                currentUserService,
                scheduleMapper,
                jdbcTemplate,
                institutionZone);
    }

    @Bean
    SessionRevocationService sessionRevocationService(
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            UserRepository userRepository,
            Clock clock) {
        return new SessionRevocationService(
                refreshTokenRepository, passwordResetTokenRepository, userRepository, clock);
    }

    @Bean
    SlotGenerationService slotGenerationService(
            AvailabilityRuleRepository ruleRepository,
            AvailabilityExceptionRepository exceptionRepository,
            ScheduleEntryRepository scheduleEntryRepository,
            SlotRepository slotRepository,
            AvailabilityValidator availabilityValidator,
            Clock clock,
            ZoneId institutionZone) {
        return new SlotGenerationService(
                ruleRepository,
                exceptionRepository,
                scheduleEntryRepository,
                slotRepository,
                availabilityValidator,
                clock,
                institutionZone);
    }

    @Bean
    UserService userService(
            UserRepository userRepository,
            CurrentUserService currentUserService,
            SessionRevocationService sessionRevocationService,
            LecturerProfileService lecturerProfileService,
            DataAccess jdbcTemplate,
            Clock clock,
            UserMapper userMapper) {
        return new UserService(
                userRepository,
                currentUserService,
                sessionRevocationService,
                lecturerProfileService,
                jdbcTemplate,
                clock,
                userMapper);
    }

    @Bean
    WaitlistService waitlistService(
            WaitlistEntryRepository entries,
            WaitlistEventRepository events,
            UserRepository users,
            SlotRepository slots,
            SemesterService semesters,
            BookingRepository bookings,
            BookingService bookingService,
            ConflictService conflicts,
            NotificationService notifications,
            WaitlistProperties properties,
            DataAccess jdbc,
            ObjectMapper mapper,
            Clock clock,
            ZoneId institutionZone,
            AllocationPolicyService allocationPolicies,
            AllocationAuditService allocationAudit,
            AllocationEngine allocationEngine) {
        return new WaitlistService(
                entries,
                events,
                users,
                slots,
                semesters,
                bookings,
                bookingService,
                conflicts,
                notifications,
                properties,
                jdbc,
                mapper,
                clock,
                institutionZone,
                allocationPolicies,
                allocationAudit,
                allocationEngine);
    }
}
