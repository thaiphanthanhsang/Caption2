package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.MeetingRecord;

import java.util.*;

public interface MeetingRecordRepository extends EntityStore<MeetingRecord, UUID> {

    Optional<MeetingRecord> findByBookingId(UUID bookingId);
}
