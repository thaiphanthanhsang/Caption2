package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.Booking;
import eiu.officehours.domain.model.Slot;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaBookingRepository extends JpaRepository<Booking, UUID> {
    @Query(
            """
            select booking.student.id,booking.slot,booking.status from Booking booking
            where booking.student.id in :ids and booking.status in :statuses
             and booking.slot.startAt<:to and booking.slot.endAt>:from
            """)
    List<Object[]> findStudentBatchState(
            @Param("ids") List<UUID> ids,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses,
            @Param("from") Instant from,
            @Param("to") Instant to);

    @org.springframework.data.jpa.repository.Lock(
            jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from Booking booking where booking.id=:id")
    java.util.Optional<Booking> findLockedById(@Param("id") UUID id);

    @org.springframework.data.jpa.repository.EntityGraph(
            attributePaths = {"slot", "slot.lecturer", "student", "semester"})
    @Query("select booking from Booking booking where booking.id=:id")
    java.util.Optional<Booking> findDetailById(@Param("id") UUID id);

    @org.springframework.data.jpa.repository.Lock(
            jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select booking from Booking booking where booking.slot.id=:slotId and"
                    + " booking.status=:status order by booking.id")
    List<Booking> findPendingForUpdate(
            @Param("slotId") UUID slotId,
            @Param("status") eiu.officehours.domain.enums.BookingStatus status);

    boolean existsBySlotIdAndStatus(UUID slotId, eiu.officehours.domain.enums.BookingStatus status);

    @Query(
            """
            select count(booking)>0 from Booking booking where booking.slot.id=:slotId
             and booking.status in :statuses and (booking.student.id=:studentId or exists
               (select participant.id from BookingParticipant participant where participant.booking=booking and participant.student.id=:studentId))
            """)
    boolean hasActiveRequest(
            @Param("studentId") UUID studentId,
            @Param("slotId") UUID slotId,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses);

    @org.springframework.data.jpa.repository.EntityGraph(
            attributePaths = {"slot", "slot.lecturer", "student", "semester"})
    @Query(
            """
            select booking from Booking booking where
             (:scope='ADMIN' or (:scope='LECTURER' and booking.lecturerId=:actorId)
              or (:scope='STUDENT' and (booking.student.id=:actorId or exists
                (select member.id from BookingParticipant member where member.booking=booking and member.student.id=:actorId))))
             and (:status is null or cast(booking.status as string)=:status)
             and (:semesterId is null or booking.semester.id=:semesterId)
             and (:lecturerId is null or booking.lecturerId=:lecturerId)
             and (:studentId is null or booking.student.id=:studentId or exists
                (select member.id from BookingParticipant member where member.booking=booking and member.student.id=:studentId))
             and (:hasDates=false or (booking.slot.startAt>=:from and booking.slot.endAt<=:to))
             and (:keyword is null or lower(booking.student.fullName) like :keyword escape '\\'
                  or lower(booking.slot.lecturer.fullName) like :keyword escape '\\' or lower(booking.topic) like :keyword escape '\\')
            """)
    org.springframework.data.domain.Page<Booking> searchBookings(
            @Param("scope") String scope,
            @Param("actorId") UUID actorId,
            @Param("status") String status,
            @Param("semesterId") UUID semesterId,
            @Param("lecturerId") UUID lecturerId,
            @Param("studentId") UUID studentId,
            @Param("hasDates") boolean hasDates,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("keyword") String keyword,
            org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"slot"})
    @Query(
            """
            select booking from Booking booking where booking.lecturerId in :lecturerIds
              and booking.status=:status and booking.slot.startAt<:to and booking.slot.endAt>:from
            """)
    List<Booking> findLecturerCommitments(
            @Param("lecturerIds") List<UUID> lecturerIds,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("status") eiu.officehours.domain.enums.BookingStatus status);

    @Query(
            """
            select distinct booking.slot.id from Booking booking
            where booking.status in :statuses and booking.slot.startAt<:to and booking.slot.endAt>:from
              and (booking.student.id=:studentId or exists(select participant.id from BookingParticipant participant
                   where participant.booking=booking and participant.student.id=:studentId))
            """)
    List<UUID> findStudentRequestSlotIds(
            @Param("studentId") UUID studentId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses);

    // Bind enum bằng tham số. Literal enum trong JPQL có thể sinh cast sai tên
    // kiểu PostgreSQL (BookingStatus thay vì booking_status) ở phiên bản Hibernate hiện tại.
    @Query(
            """
            select distinct booking.slot from Booking booking
            where booking.status in :statuses
              and (booking.student.id=:ownerId or booking.lecturerId=:ownerId
                or exists(select participant.id from BookingParticipant participant
                          where participant.booking=booking and participant.student.id=:ownerId))
              and booking.slot.startAt<:to and booking.slot.endAt>:from
            """)
    List<Slot> findScheduleCommitments(
            @Param("ownerId") UUID ownerId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses);

    @Query(
            """
            select count(booking)>0 from Booking booking
            where booking.lecturerId=:lecturerId and booking.status in :statuses
              and booking.slot.startAt<:to and booking.slot.endAt>:from
            """)
    boolean hasLecturerCommitment(
            @Param("lecturerId") UUID lecturerId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses);
}
