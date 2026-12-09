package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.AllocationEvent;

import java.util.UUID;

public interface AllocationEventRepository extends EntityStore<AllocationEvent, UUID> {}
