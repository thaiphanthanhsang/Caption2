package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.SyntheticDemandRun;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaSyntheticDemandRunRepository extends JpaRepository<SyntheticDemandRun, UUID> {}
