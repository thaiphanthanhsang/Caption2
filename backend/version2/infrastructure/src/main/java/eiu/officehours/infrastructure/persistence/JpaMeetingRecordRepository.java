package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.MeetingRecord;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface JpaMeetingRecordRepository extends JpaRepository<MeetingRecord, UUID> {
    Optional<MeetingRecord> findByBookingId(UUID bookingId);
}
