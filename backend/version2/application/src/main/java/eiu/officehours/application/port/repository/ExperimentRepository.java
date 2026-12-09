package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.Experiment;

import java.util.UUID;

public interface ExperimentRepository extends EntityStore<Experiment, UUID> {}
