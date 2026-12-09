package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.LecturerProfile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaLecturerProfileRepository extends JpaRepository<LecturerProfile, UUID> {}
