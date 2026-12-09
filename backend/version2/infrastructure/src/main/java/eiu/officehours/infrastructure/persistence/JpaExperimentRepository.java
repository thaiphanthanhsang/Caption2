package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.Experiment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaExperimentRepository extends JpaRepository<Experiment, UUID> {}
