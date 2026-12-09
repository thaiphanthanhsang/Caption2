# Error catalog

Mã wire cố định từ đợt nền tảng 25/10/2026. Enum nằm trong `backend/src/main/java/eiu/officehours/exception/categories/`.

| Category | Code | Error | HTTP |
|---|---:|---|---:|
| CommonError | 1001 | INTERNAL_ERROR | 500 |
| CommonError | 1002 | RESOURCE_NOT_FOUND | 404 |
| CommonError | 1003 | METHOD_NOT_ALLOWED | 405 |
| CommonError | 1004 | DATABASE_CONFLICT | 409 |
| CommonError | 1005 | UNSUPPORTED_MEDIA_TYPE | 415 |
| CommonError | 1006 | NOT_ACCEPTABLE | 406 |
| ValidationError | 1101 | VALIDATION_FAILED | 400 |
| ValidationError | 1102 | MULTIPLE_ERRORS | 400 |
| ValidationError | 1103 | FIELD_REQUIRED | 400 |
| ValidationError | 1104 | FIELD_INVALID | 400 |
| ValidationError | 1105 | MALFORMED_REQUEST | 400 |
| BFF (frontend) | 2001 | BACKEND_UNAVAILABLE | 502 |
| BFF (frontend) | 2002 | UPSTREAM_ERROR | HTTP status từ upstream |
| AuthError | 3001 | UNAUTHENTICATED | 401 |
| AuthError | 3002 | INVALID_CREDENTIALS | 401 |
| AuthError | 3003 | ACCESS_DENIED | 403 |
| RefreshTokenError | 3101 | INVALID_REFRESH_TOKEN | 401 |
| RefreshTokenError | 3102 | REFRESH_TOKEN_REUSED | 401 |
| PasswordResetError | 3201 | INVALID_RESET_TOKEN | 400 |
| PasswordResetError | 3202 | INVALID_OLD_PASSWORD | 400 |
| UserError | 4001 | USER_NOT_FOUND | 404 |
| UserError | 4002 | EMAIL_ALREADY_EXISTS | 409 |
| UserError | 4003 | USER_INACTIVE | 403 |
| UserError | 4004 | LAST_ACTIVE_ADMIN | 409 |
| UserError | 4005 | ROLE_HAS_DEPENDENCIES | 409 |
| LecturerProfileError | 4101 | LECTURER_NOT_FOUND | 404 |
| SemesterError | 5001 | SEMESTER_NOT_FOUND | 404 |
| SemesterError | 5002 | INVALID_SEMESTER_RANGE | 422 |
| SemesterError | 5003 | ACTIVE_SEMESTER_NOT_FOUND | 404 |
| SemesterError | 5004 | SEMESTER_HAS_DEPENDENCIES | 409 |
| ScheduleEntryError | 6001 | SCHEDULE_ENTRY_NOT_FOUND | 404 |
| ScheduleEntryError | 6002 | SCHEDULE_CONFLICT | 422 |
| ScheduleEntryError | 6003 | INVALID_SCHEDULE_OWNER | 422 |
| ScheduleEntryError | 6004 | DUPLICATE_SCHEDULE_ENTRY | 409 |
| ScheduleEntryError | 6005 | INVALID_SCHEDULE_RANGE | 422 |
| ScheduleImportError | 6101 | INVALID_TIMETABLE_ROW | 422 |
| ScheduleImportError | 6102 | IMPORT_TOO_LARGE | 413 |
| AvailabilityRuleError | 7001 | AVAILABILITY_RULE_NOT_FOUND | 404 |
| AvailabilityRuleError | 7002 | RULE_OUTSIDE_SEMESTER | 422 |
| AvailabilityRuleError | 7003 | AVAILABILITY_OVERLAP | 409 |
| AvailabilityRuleError | 7004 | INVALID_AVAILABILITY_RANGE | 422 |
| AvailabilityRuleError | 7005 | INVALID_SLOT_LENGTH | 422 |
| AvailabilityRuleError | 7006 | AVAILABILITY_HAS_BOOKINGS | 422 |
| AvailabilityRuleError | 7007 | INVALID_MEETING_URL | 422 |
| AvailabilityRuleError | 7008 | AVAILABILITY_LIMIT_EXCEEDED | 422 |
| AvailabilityExceptionError | 7101 | AVAILABILITY_EXCEPTION_NOT_FOUND | 404 |
| AvailabilityExceptionError | 7102 | EXCEPTION_OUTSIDE_SEMESTER | 422 |
| AvailabilityExceptionError | 7103 | BLOCK_MEETING_URL_NOT_ALLOWED | 422 |
| SlotError | 8001 | SLOT_NOT_FOUND | 404 |
| SlotError | 8002 | SLOT_UNAVAILABLE | 409 |
| SlotError | 8003 | INVALID_SLOT_QUERY | 400 |
| SlotError | 8004 | DISCOVERY_LIMIT_EXCEEDED | 422 |
| BookingError | 9001 | SLOT_ALREADY_CONFIRMED | 409 |
| BookingError | 9002 | BOOKING_NOT_FOUND | 404 |
| BookingError | 9003 | INVALID_BOOKING_TRANSITION | 409 |
| BookingError | 9004 | BOOKING_NOTICE_PERIOD | 422 |
| BookingError | 9005 | IDEMPOTENCY_KEY_REUSED | 409 |
| BookingError | 9006 | DUPLICATE_BOOKING_REQUEST | 409 |
| BookingError | 9007 | INVALID_BOOKING_QUERY | 400 |
| BookingError | 9008 | INVALID_BOOKING_MEETING_URL | 422 |
| BookingError | 9009 | BOOKING_ATTENDANCE_MISMATCH | 422 |
| BookingError | 9010 | INVALID_IDEMPOTENCY_KEY | 400 |
| BookingError | 9011 | INVALID_BOOKING_PARTICIPANT | 422 |
| MeetingRecordError | 9101 | MEETING_RECORD_NOT_FOUND | 404 |
| BookingParticipantError | 10001 | UNRESOLVED_PARTICIPANTS | 422 |
| BookingParticipantError | 10002 | GROUP_CAPACITY_EXCEEDED | 409 |
| RecurringBookingError | 11001 | RECURRING_SERIES_NOT_FOUND | 404 |
| WaitlistEntryError | 12001 | WAITLIST_ENTRY_NOT_FOUND | 404 |
| WaitlistEntryError | 12002 | OFFER_EXPIRED | 409 |
| WaitlistEntryError | 12003 | ALREADY_WAITLISTED | 409 |
| WaitlistEntryError | 12004 | INVALID_WAITLIST_TRANSITION | 409 |
| WaitlistEntryError | 12005 | WAITLIST_OFFER_CHANGED | 409 |
| WaitlistEntryError | 12006 | WAITLIST_SLOT_NOT_CONTENDED | 409 |
| WaitlistEntryError | 12007 | WAITLIST_QUEUE_LIMIT | 422 |
| WaitlistEntryError | 12008 | WAITLIST_CHANGED | 409 |
| WaitlistEntryError | 12009 | INVALID_WAITLIST_RANGE | 400 |
| WaitlistEntryError | 12010 | WAITLIST_QUERY_LIMIT | 422 |
| AllocationPolicyError | 13001 | ALLOCATION_POLICY_NOT_FOUND | 404 |
| AllocationPolicyError | 13002 | INVALID_POLICY_CONFIG | 422 |
| AllocationPolicyError | 13003 | SLOT_NOT_FREE | 409 |
| AllocationPolicyError | 13004 | ALLOCATION_POLICY_EXISTS | 409 |
| AllocationPolicyError | 13005 | NO_ACTIVE_ALLOCATION_POLICY | 409 |
| AllocationPolicyError | 13006 | INVALID_ALLOCATION_QUERY | 400 |
| AllocationPolicyError | 13007 | ALLOCATION_RUN_NOT_FOUND | 404 |
| AllocationPolicyError | 13008 | ALLOCATION_REPLAY_UNSUPPORTED | 409 |
| AllocationPolicyError | 13009 | ALLOCATION_OVERRIDE_CONFLICT | 409 |
| AllocationEventError | 13101 | ALLOCATION_EVENT_NOT_FOUND | 404 |
| NotificationError | 14001 | NOTIFICATION_NOT_FOUND | 404 |
| NotificationError | 14002 | INVALID_NOTIFICATION_CURSOR | 400 |
| NotificationError | 14003 | NOTIFICATION_STREAM_LIMIT | 429 |
| SyntheticDemandError | 15001 | INVALID_DEMAND_CONFIG | 422 |
| ExperimentError | 15101 | EXPERIMENT_NOT_FOUND | 404 |

## Bổ sung P11–P12

| Category | Code | Error | HTTP |
|---|---|---|---|
| AvailabilityExceptionError | 7104 | BLOCK_CAPACITY_NOT_ALLOWED | 422 |
| BookingParticipantError | 10003 | INVALID_GROUP_PARTICIPANTS | 422 |
| BookingParticipantError | 10004 | GROUP_OWNER_CANNOT_LEAVE | 422 |
| BookingParticipantError | 10005 | NOT_GROUP_BOOKING | 422 |
| RecurringBookingError | 11002 | INVALID_RECURRING_PATTERN | 422 |
| RecurringBookingError | 11003 | RECURRING_PATTERN_EXISTS | 409 |
| RecurringBookingError | 11004 | RECURRING_NO_OCCURRENCES | 422 |
| RecurringBookingError | 11005 | RECURRING_LIMIT_EXCEEDED | 422 |
| SyntheticDemandError | 15002 | SYNTHETIC_DEMAND_NOT_FOUND | 404 |
| SyntheticDemandError | 15003 | RESEARCH_WORK_LIMIT | 422 |
| ExperimentError | 15102 | EXPERIMENT_SNAPSHOT_UNSUPPORTED | 409 |
| AnalyticsError | 16001 | INVALID_REPORT_RANGE | 400 |
| AnalyticsError | 16002 | REPORT_LIMIT_EXCEEDED | 422 |

## V2 / V19 bổ sung

| Category | Code | Error | HTTP |
|---|---|---|---|
| BookingError |9012|BOOKING_TIME_CONFLICT|409|

V19 excl_booking_commitments_no_overlap tạo23P01 cho overlap của lecturer/student/member. V1 DatabaseConflictTranslator và V2 Infrastructure PostgresErrors đọc structured constraint name, không trả PostgreSQL message/SQLSTATE ra client. V2 Domain ErrorCode không chứa HttpStatus; Web map ErrorKind.CONFLICT→409. Quyền/session/state errors giữ contract, snapshot/membership thay đổi yêu cầu refresh/retry.
