package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.AllocationPolicy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface JpaAllocationPolicyRepository extends JpaRepository<AllocationPolicy, UUID> {
    List<AllocationPolicy> findAllByOrderByNameAsc();

    Optional<AllocationPolicy> findByIsActiveTrue();

    boolean existsByName(String name);
}
