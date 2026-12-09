package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.WaitlistEvent;

import java.util.UUID;

public interface WaitlistEventRepository extends EntityStore<WaitlistEvent, UUID> {}
