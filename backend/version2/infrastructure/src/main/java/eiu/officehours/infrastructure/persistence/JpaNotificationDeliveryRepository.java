package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.NotificationDelivery;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaNotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, UUID> {}
