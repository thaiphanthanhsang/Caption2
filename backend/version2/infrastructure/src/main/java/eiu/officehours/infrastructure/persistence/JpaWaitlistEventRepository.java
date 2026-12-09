package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.WaitlistEvent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaWaitlistEventRepository extends JpaRepository<WaitlistEvent, UUID> {}
