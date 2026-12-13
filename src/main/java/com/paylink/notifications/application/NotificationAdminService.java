package com.paylink.notifications.application;

import com.paylink.audit.application.AuditService;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.infrastructure.FakeMessageSender;
import com.paylink.notifications.infrastructure.NotificationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin and support actions: switch a fake provider down or up (to demo hard case 5)
 * and look at the messages of a payment. Switching a provider is audited (FR-25).
 */
@Service
public class NotificationAdminService {

    /** Providers have no table row, so the audit log uses 0 as their entity id. */
    private static final long NO_ROW = 0L;

    private final List<FakeMessageSender> providers;
    private final NotificationRepository repository;
    private final AuditService auditService;

    public NotificationAdminService(List<FakeMessageSender> providers, NotificationRepository repository,
                                    AuditService auditService) {
        this.providers = providers;
        this.repository = repository;
        this.auditService = auditService;
    }

    public List<ProviderState> providers() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public ProviderState switchProvider(Long adminId, NotificationChannel channel, boolean down) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<NotificationView> notificationsOfPayment(Long paymentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    private static String json(NotificationChannel channel, boolean down) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
