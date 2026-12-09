package eiu.officehours.infrastructure.persistence;

import java.util.*;

/** SQL catalog: only Infrastructure knows PostgreSQL syntax. */
public final class QueryCatalog {
    private QueryCatalog() {}

    public static String sql(String operation) {
        return switch (operation) {
            case "AllocationAuditService.inputs.1" ->
                    """
                    with access as (
                     select b.student_id,b.id,b.lecturer_id,b.status,coalesce(b.confirmed_at,b.created_at) granted_at,upper(b.time_range) end_at
                      from bookings b where b.student_id in (:ids) and b.status in ('CONFIRMED','COMPLETED','NO_SHOW')
                     union
                     select p.student_id,b.id,b.lecturer_id,b.status,coalesce(b.confirmed_at,b.created_at) granted_at,upper(b.time_range) end_at
                      from booking_participants p join bookings b on b.id=p.booking_id
                      where p.student_id in (:ids) and b.status in ('CONFIRMED','COMPLETED','NO_SHOW')
                    ) select student_id,
                     max(end_at) filter(where status='COMPLETED' and end_at<=:now and lecturer_id=:lecturer) last_this,
                     max(end_at) filter(where status='COMPLETED' and end_at<=:now) last_any,
                     count(*) filter(where granted_at>=:cutoff and granted_at<=:now) recent
                     from access group by student_id
                    """;
            case "AllocationAuditService.inputs.2" ->
                    "select student_id,count(*) total from waitlist_entries where student_id in"
                        + " (:ids) and status='OFFERED' and offer_expires_at>:now and"
                        + " offered_at>=:cutoff group by student_id";
            case "AllocationAuditService.insertRun.1" ->
                    """
                    insert into allocation_runs(id,slot_id,actor_id,trigger_type,policy_id,policy_name,policy_version,policy_config,engine_version,random_seed,allocated_at,slot_snapshot,candidate_snapshot,result_snapshot,winner_entry_id,offer_version,outcome)
                     values (?,?,?,?,?,?,?,?::jsonb,?,?,?,?::jsonb,?::jsonb,?::jsonb,?,?,?)
                    """;
            case "AllocationAuditService.offerRun.1" ->
                    "select id from allocation_runs where winner_entry_id=? and offer_version=?"
                            + " and outcome='OFFERED' order by allocated_at desc,id desc limit 1";
            case "AllocationAuditService.overrideRetry.1" ->
                    "select exists(select 1 from allocation_events where waitlist_entry_id=?"
                            + " and decision='OVERRIDDEN' and overridden_by=? and"
                            + " override_reason=?)";
            case "AllocationAuditService.run.1" -> "select * from allocation_runs where id=?";
            case "AllocationAuditService.list.1" ->
                    "select count(*) from allocation_events e join waitlist_entries w on"
                            + " w.id=e.waitlist_entry_id"
                            + (" where (cast(:slot as uuid) is null or w.slot_id=cast(:slot as"
                                   + " uuid)) and (cast(:policy as uuid) is null or"
                                   + " e.policy_id=cast(:policy as uuid)) and (cast(:decision as"
                                   + " text) is null or e.decision=cast(:decision as"
                                   + " allocation_decision)) and (cast(:from as timestamptz) is"
                                   + " null or e.allocated_at>=cast(:from as timestamptz)) and"
                                   + " (cast(:to as timestamptz) is null or"
                                   + " e.allocated_at<=cast(:to as timestamptz))");
            case "AllocationAuditService.list.2" ->
                    ("""
                    select e.*,w.slot_id,w.student_id,u.full_name current_student,a.full_name admin_name,
                     s.start_at,s.end_at,p.name current_policy,r.policy_name snapshot_policy,r.slot_snapshot
                    from allocation_events e join waitlist_entries w on w.id=e.waitlist_entry_id
                     join users u on u.id=w.student_id join slots s on s.id=w.slot_id
                     left join allocation_policies p on p.id=e.policy_id left join users a on a.id=e.overridden_by
                     left join allocation_runs r on r.id=e.run_id
                    """)
                            + (" where (cast(:slot as uuid) is null or w.slot_id=cast(:slot as"
                                   + " uuid)) and (cast(:policy as uuid) is null or"
                                   + " e.policy_id=cast(:policy as uuid)) and (cast(:decision as"
                                   + " text) is null or e.decision=cast(:decision as"
                                   + " allocation_decision)) and (cast(:from as timestamptz) is"
                                   + " null or e.allocated_at>=cast(:from as timestamptz)) and"
                                   + " (cast(:to as timestamptz) is null or"
                                   + " e.allocated_at<=cast(:to as timestamptz))")
                            + " order by e.allocated_at desc,e.id desc limit :size offset :offset";
            case "AllocationAuditService.detail.1" ->
                    ("""
                    select e.*,w.slot_id,w.student_id,u.full_name current_student,a.full_name admin_name,
                     s.start_at,s.end_at,p.name current_policy,r.policy_name snapshot_policy,r.slot_snapshot
                    from allocation_events e join waitlist_entries w on w.id=e.waitlist_entry_id
                     join users u on u.id=w.student_id join slots s on s.id=w.slot_id
                     left join allocation_policies p on p.id=e.policy_id left join users a on a.id=e.overridden_by
                     left join allocation_runs r on r.id=e.run_id
                    """)
                            + " where e.id=?";
            case "AllocationPolicyService.lockAdmin.1" -> "select pg_advisory_xact_lock(704002026)";
            case "AllocationPolicyService.lockAdmin.2" -> "select pg_advisory_xact_lock(704002031)";
            case "AllocationPolicyService.lockActive.1" ->
                    "select pg_advisory_xact_lock_shared(704002031)";
            case "AnalyticsService.advisorLoad.1" ->
                    """
                    select u.id,u.full_name,u.department,count(b.id) bookings,
                     count(b.id) filter(where b.status='PENDING') pending,count(b.id) filter(where b.status='CONFIRMED') confirmed,
                     count(b.id) filter(where b.status='COMPLETED') completed,count(b.id) filter(where b.status='NO_SHOW') no_show,
                     coalesce(sum(extract(epoch from (s.end_at-s.start_at))/3600) filter(where b.status in ('CONFIRMED','COMPLETED','NO_SHOW')),0) hours,
                     coalesce(sum(1+(select count(*) from booking_participants p where p.booking_id=b.id and p.student_id<>b.student_id)) filter(where b.status in ('CONFIRMED','COMPLETED','NO_SHOW')),0) accesses
                    from users u left join slots s on s.lecturer_id=u.id and s.start_at>=:from and s.start_at<:to
                     left join bookings b on b.slot_id=s.id
                    where u.role='LECTURER' and (:department='' or u.department=:department)
                    group by u.id,u.full_name,u.department order by u.full_name,u.id limit 1001
                    """;
            case "AnalyticsService.population.1" ->
                    "select id from users where role='STUDENT' and created_at<:to order"
                            + " by id limit 10001";
            case "AnalyticsService.equity.1" ->
                    """
                    with grants as (
                     select b.id,b.student_id,b.lecturer_id from bookings b join slots s on s.id=b.slot_id join users u on u.id=b.lecturer_id
                      where
                    """
                            + (" s.start_at>=:from and s.start_at<:to and (:department='' or"
                                   + " u.department=:department) ")
                            + """
                               and b.status in ('CONFIRMED','COMPLETED','NO_SHOW')
                               and (:includeOverrides=true or not exists(select 1 from allocation_events e join waitlist_entries w on w.id=e.waitlist_entry_id where e.decision='OVERRIDDEN' and w.fulfilled_booking_id=b.id))
                             union
                             select b.id,p.student_id,b.lecturer_id from bookings b join booking_participants p on p.booking_id=b.id join slots s on s.id=b.slot_id join users u on u.id=b.lecturer_id
                              where
                            """
                            + (" s.start_at>=:from and s.start_at<:to and (:department='' or"
                                   + " u.department=:department) ")
                            + """
                               and b.status in ('CONFIRMED','COMPLETED','NO_SHOW')
                               and (:includeOverrides=true or not exists(select 1 from allocation_events e join waitlist_entries w on w.id=e.waitlist_entry_id where e.decision='OVERRIDDEN' and w.fulfilled_booking_id=b.id))
                            ) select student_id,lecturer_id from grants
                            """;
            case "AnalyticsService.comparison.1" ->
                    "select name,is_active from allocation_policies order by name";
            case "AnalyticsService.comparison.2" ->
                    """
                    select r.policy_name,r.slot_id,r.winner_entry_id,r.offer_version,ended.action,ended.occurred_at,b.id booking_id,b.status::text booking_status,w.student_id,s.lecturer_id,
                     selected.input_snapshot->>'requestedAt' requested_at
                    from allocation_runs r join slots s on s.id=r.slot_id join users u on u.id=s.lecturer_id
                     left join waitlist_entries w on w.id=r.winner_entry_id
                     left join allocation_events selected on selected.run_id=r.id and selected.decision='SELECTED'
                     left join lateral(select e.sequence_no from waitlist_events e where e.waitlist_entry_id=r.winner_entry_id and e.action='OFFERED' and e.offer_version=r.offer_version order by e.sequence_no desc limit 1) issued on true
                     left join lateral(select e.action,e.occurred_at,e.booking_id from waitlist_events e where e.waitlist_entry_id=r.winner_entry_id and e.from_status='OFFERED' and e.sequence_no>issued.sequence_no order by e.sequence_no limit 1) ended on true
                     left join bookings b on b.id=ended.booking_id
                    where r.outcome<>'OVERRIDDEN' and r.allocated_at>=:from and r.allocated_at<:to and (:department='' or u.department=:department)
                    """;
            case "AnalyticsService.comparison.3" ->
                    "select p.booking_id,p.student_id,b.lecturer_id from"
                            + " booking_participants p join bookings b on b.id=p.booking_id"
                            + " where p.booking_id in (:ids)";
            case "AnalyticsService.dashboard.1" ->
                    "select count(*) total,count(*) filter(where b.status='PENDING')"
                            + " pending,count(*) filter(where b.status='CONFIRMED')"
                            + " confirmed,count(*) filter(where b.status='COMPLETED')"
                            + " completed from bookings b join slots s on s.id=b.slot_id"
                            + " where s.start_at>=:from and s.start_at<:to and "
                            + ("(:role='ADMIN' or (:role='LECTURER' and b.lecturer_id=:actor) or"
                                   + " (:role='STUDENT' and (b.student_id=:actor or exists(select 1"
                                   + " from booking_participants p where p.booking_id=b.id and"
                                   + " p.student_id=:actor))))");
            case "AnalyticsService.dashboard.2" ->
                    "select count(*) from users where is_active=true";
            case "AnalyticsService.dashboard.3" ->
                    "select count(*) from waitlist_entries e join slots s on"
                            + " s.id=e.slot_id where s.start_at>:now and"
                            + " (e.status='WAITING' or (e.status='OFFERED' and"
                            + " e.offer_expires_at>:now)) and (:role='ADMIN' or"
                            + " (:role='LECTURER' and s.lecturer_id=:actor) or"
                            + " (:role='STUDENT' and e.student_id=:actor))";
            case "AnalyticsService.dashboard.4" ->
                    "select count(*) from notifications where user_id=? and read_at is null";
            case "AnalyticsService.dashboard.5" ->
                    "select count(*) total,count(*) filter(where exists(select 1"
                            + " from bookings b where b.slot_id=s.id and b.status in"
                            + " ('CONFIRMED','COMPLETED','NO_SHOW'))) filled from slots"
                            + " s where s.start_at>=:from and s.start_at<:to and"
                            + " (:role='ADMIN' or s.lecturer_id=:actor) and"
                            + " (s.published=true or exists(select 1 from bookings b"
                            + " where b.slot_id=s.id and b.status in"
                            + " ('CONFIRMED','COMPLETED','NO_SHOW')))";
            case "AvailabilityService.lockLecturer.1" -> "select pg_advisory_xact_lock(704002026)";
            case "BookingService.resolveEmails.1" ->
                    "select id,lower(email) email from users where lower(email) in (:emails)"
                            + " and role='STUDENT' and is_active=true";
            case "BookingService.identity.1" ->
                    "select slot_id,student_id,lecturer_id from bookings where id=?";
            case "BookingService.slotLecturer.1" -> "select lecturer_id from slots where id=?";
            case "BookingService.lockUsers.1" -> "select pg_advisory_xact_lock(704002026)";
            case "BookingService.lockUsers.2" ->
                    "select id from users where id=? for no key update";
            case "BookingService.lockSlots.1" ->
                    "select id from slots where id in (:ids) order by start_at,id";
            case "NotificationDeliveryStateService.claim.1" ->
                    "update notification_deliveries set"
                        + " status='DEAD',claim_token=null,lease_until=null,last_failure='LEASE_EXHAUSTED'"
                        + " where status='PROCESSING' and lease_until<=? and attempts>=?";
            case "NotificationDeliveryStateService.claim.2" ->
                    """
                    select id from notification_deliveries where attempts<? and
                     ((status in ('PENDING','RETRY') and next_attempt_at<=?) or (status='PROCESSING' and lease_until<=?))
                    order by next_attempt_at,created_at,id for update skip locked limit 1
                    """;
            case "NotificationDeliveryStateService.finish.1" ->
                    "update notification_deliveries set"
                        + " status=?,last_failure=?,sent_at=?,claim_token=null,lease_until=null"
                        + " where id=? and status='PROCESSING' and claim_token=? and lease_until>?";
            case "NotificationDeliveryStateService.fail.1" ->
                    "update notification_deliveries set"
                        + " status=?,last_failure=?,next_attempt_at=?,claim_token=null,lease_until=null"
                        + " where id=? and status='PROCESSING' and claim_token=? and lease_until>?";
            case "NotificationQueueService.passwordReset.1" ->
                    "insert into password_reset_tokens(id,user_id,token_hash,expires_at,created_at)"
                            + " values (?,?,?,?,?)";
            case "NotificationReminderService.candidates.1" ->
                    """
                    select b.id from bookings b join slots s on s.id=b.slot_id where b.status='CONFIRMED'
                     and s.start_at>? and s.start_at<=? and exists(select 1 from users u where u.is_active=true
                      and (u.id=b.student_id or u.id=b.lecturer_id or exists(select 1 from booking_participants p where p.booking_id=b.id and p.student_id=u.id))
                      and not exists(select 1 from notifications n where n.dedup_key='reminder:'||b.id::text||':'||u.id::text||':'||?))
                    order by s.start_at,b.id limit ?
                    """;
            case "NotificationReminderService.generate.1" ->
                    "select slot_id from bookings where id=?";
            case "NotificationReminderService.generate.2" ->
                    "select student_id from bookings where id=? union select lecturer_id from"
                            + " bookings where id=? union select student_id from"
                            + " booking_participants where booking_id=?";
            case "NotificationReminderService.generate.3" ->
                    "select id from users where id=? for no key update";
            case "NotificationService.publish.1" -> "select pg_advisory_xact_lock(704002030)";
            case "NotificationService.publish.2" ->
                    "insert into notifications(id,user_id,type,payload,created_at,dedup_key)"
                            + " values (?,?,?,?::jsonb,?,?) on conflict(dedup_key) do nothing"
                            + " returning id";
            case "NotificationService.read.1" ->
                    "update notifications set read_at=coalesce(read_at,?) where id=? and"
                            + " user_id=?";
            case "NotificationService.readAll.1" ->
                    "update notifications set read_at=? where user_id=? and read_at is null";
            case "RecurringBookingService.create.1" ->
                    "select request_hash,response_snapshot::text from recurring_idempotency"
                            + " where actor_id=? and request_key=?";
            case "RecurringBookingService.create.2" ->
                    "select exists(select 1 from recurring_bookings where student_id=? and"
                            + " lecturer_id=? and semester_id=? and day_of_week=? and"
                            + " start_time=?::time and end_time=?::time and is_cancelled=false)";
            case "RecurringBookingService.create.3" ->
                    "insert into"
                        + " recurring_idempotency(actor_id,request_key,request_hash,response_snapshot,created_at)"
                        + " values (?,?,?,?::jsonb,?)";
            case "RecurringBookingService.cancel.1" ->
                    "select student_id,lecturer_id from recurring_bookings where id=?";
            case "RecurringBookingService.cancel.2" ->
                    "select p.student_id from booking_participants p join bookings b on"
                            + " b.id=p.booking_id join slots s on s.id=b.slot_id where"
                            + " b.recurring_booking_id=? and s.start_at>? and b.status in"
                            + " ('PENDING','CONFIRMED')";
            case "RecurringBookingService.cancel.3" ->
                    "select b.slot_id from bookings b join slots s on s.id=b.slot_id where"
                            + " b.recurring_booking_id=? and s.start_at>? and b.status in"
                            + " ('PENDING','CONFIRMED') order by s.start_at,s.id";
            case "RecurringBookingService.cancel.4" ->
                    "select b.id from bookings b join slots s on s.id=b.slot_id where"
                            + " b.recurring_booking_id=? and s.start_at>? and b.status in"
                            + " ('PENDING','CONFIRMED') order by s.start_at,s.id,b.id for update of"
                            + " b";
            case "RecurringBookingService.cancel.5" ->
                    "select student_id from booking_participants where booking_id=?";
            case "RecurringBookingService.occurrences.1" ->
                    "select b.recurring_booking_id,b.id,b.status::text"
                            + " status,s.start_at,s.end_at from bookings b join slots s on"
                            + " s.id=b.slot_id where b.recurring_booking_id in (:ids) order by"
                            + " s.start_at,b.id";
            case "RecurringBookingService.lockUsers.1" -> "select pg_advisory_xact_lock(704002026)";
            case "RecurringBookingService.lockUsers.2" ->
                    "select id from users where id=? for no key update";
            case "ResearchService.lockAdmin.1" -> "select pg_advisory_xact_lock(704002026)";
            case "ResearchService.listDemand.1" -> "select count(*) from synthetic_demand_runs";
            case "ResearchService.listDemand.2" ->
                    "select"
                        + " id,seed,popularity_skew,arrival_pattern,num_students,num_lecturers,generated_at,dataset_hash,model_version,event_count,candidate_count"
                        + " from synthetic_demand_runs order by generated_at desc,id desc limit ?"
                        + " offset ?";
            case "ResearchService.create.1" -> "select pg_advisory_xact_lock_shared(704002031)";
            case "ResearchService.list.1" -> "select count(*) from experiment_groups";
            case "ResearchService.list.2" ->
                    "select id from experiment_groups order by run_at desc,id desc limit ?"
                            + " offset ?";
            case "ResearchService.readGroups.1" ->
                    "select"
                        + " g.id,g.demand_run_id,g.seed,g.run_at,g.engine_version,g.policy_snapshots::text"
                        + " snapshots,g.metrics_definition::text definitions,d.dataset_hash from"
                        + " experiment_groups g join synthetic_demand_runs d on"
                        + " d.id=g.demand_run_id where g.id in (:ids)";
            case "ResearchService.readGroups.2" ->
                    "select"
                        + " e.id,e.experiment_group_id,e.policy_order,(e.result_snapshot->'metrics')::text"
                        + " metrics,jsonb_array_length(coalesce(e.result_snapshot->'attempts','[]'))"
                        + " attempts from experiments e where e.experiment_group_id in (:ids) order"
                        + " by e.policy_order";
            case "ResearchService.rawResults.1" ->
                    "select result_snapshot::text from experiments where experiment_group_id=?"
                        + " order by policy_order";
            case "ScheduleService.lockOwner.1" -> "select pg_advisory_xact_lock(704002026)";
            case "SemesterService.lockForScheduling.1" ->
                    "select pg_advisory_xact_lock_shared(704002027)";
            case "SemesterService.lockSemesterChanges.1" ->
                    "select pg_advisory_xact_lock(704002026)";
            case "SemesterService.lockSemesterChanges.2" ->
                    "select pg_advisory_xact_lock(704002027)";
            case "UserService.lockAdminChanges.1" -> "select pg_advisory_xact_lock(704002026)";
            case "WaitlistService.join.1" ->
                    "select count(*) from waitlist_entries e join users u on u.id=e.student_id"
                            + " where e.slot_id=? and e.status in ('WAITING','OFFERED') and"
                            + " u.is_active=true";
            case "WaitlistService.aggregate.1" ->
                    """
                    select s.id from slots s left join availability_rules r on r.id=s.rule_id
                     where s.lecturer_id=? and s.end_at>? and s.start_at>=? and s.end_at<=?
                      and (?::uuid is null or r.id is null or r.semester_id=?::uuid)
                      and exists(select 1 from waitlist_entries e where e.slot_id=s.id and e.status in ('WAITING','OFFERED'))
                     order by s.start_at,s.id limit 1001
                    """;
            case "WaitlistService.issue.1" ->
                    """
                    select e.student_id from waitlist_entries e join users u on u.id=e.student_id
                     where e.slot_id=? and (e.status='OFFERED' or (e.status='WAITING' and u.is_active=true))
                     order by e.requested_at,e.id limit ?
                    """;
            case "WaitlistService.override.1" ->
                    "select student_id from waitlist_entries where slot_id=? and"
                            + " status='OFFERED'";
            case "WaitlistService.override.2" ->
                    "select exists(select 1 from bookings where slot_id=? and"
                            + " status='CONFIRMED')";
            case "WaitlistService.expiryCandidates.1" ->
                    "select id from waitlist_entries where status='OFFERED' and"
                        + " (offer_expires_at<=? or offer_expires_at is null) order by"
                        + " offer_expires_at nulls first,id limit ?";
            case "WaitlistService.offerCandidates.1" ->
                    """
                    select s.id from slots s join users u on u.id=s.lecturer_id where s.status='OPEN' and s.published=true
                     and u.is_active=true and s.start_at>? and exists(select 1 from waitlist_entries e join users student on student.id=e.student_id where e.slot_id=s.id and e.status='WAITING' and student.is_active=true)
                     and not exists(select 1 from waitlist_entries e where e.slot_id=s.id and e.status='OFFERED')
                     and (s.waitlist_checked_at is null or s.waitlist_checked_at<=?)
                     order by s.waitlist_checked_at nulls first,s.start_at,s.id limit ?
                    """;
            case "WaitlistService.identity.1" ->
                    "select e.slot_id,e.student_id,s.lecturer_id from waitlist_entries e join"
                            + " slots s on s.id=e.slot_id where e.id=?";
            case "WaitlistService.slotLecturer.1" -> "select lecturer_id from slots where id=?";
            case "WaitlistService.lockUsers.1" -> "select pg_advisory_xact_lock(704002026)";
            case "WaitlistService.lockUsers.2" ->
                    "select id from users where id=? for no key update";
            default -> throw new IllegalArgumentException("Unknown data operation: " + operation);
        };
    }
}
