package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.LecturerProfile;

import java.util.UUID;

public interface LecturerProfileRepository extends EntityStore<LecturerProfile, UUID> {}
