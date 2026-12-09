package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.AllocationEvent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaAllocationEventRepository extends JpaRepository<AllocationEvent, UUID> {}
