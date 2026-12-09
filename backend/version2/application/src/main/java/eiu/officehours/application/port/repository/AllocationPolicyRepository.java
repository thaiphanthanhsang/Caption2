package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.AllocationPolicy;

import java.util.*;

public interface AllocationPolicyRepository extends EntityStore<AllocationPolicy, UUID> {

    List<AllocationPolicy> findAllByOrderByNameAsc();

    Optional<AllocationPolicy> findByIsActiveTrue();

    boolean existsByName(String name);
}
