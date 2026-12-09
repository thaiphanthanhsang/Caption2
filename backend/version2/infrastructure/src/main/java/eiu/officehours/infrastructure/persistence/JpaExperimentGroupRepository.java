package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.ExperimentGroup;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaExperimentGroupRepository extends JpaRepository<ExperimentGroup, UUID> {}
