package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.NotificationDelivery;

import java.util.UUID;

public interface NotificationDeliveryRepository extends EntityStore<NotificationDelivery, UUID> {}
