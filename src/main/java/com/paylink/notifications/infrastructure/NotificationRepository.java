package com.paylink.notifications.infrastructure;

import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByPaymentIdAndTemplateCode(Long paymentId, String templateCode);

    List<Notification> findByStatusOrderByIdAsc(NotificationStatus status);

    List<Notification> findByPaymentIdOrderByIdAsc(Long paymentId);
}
