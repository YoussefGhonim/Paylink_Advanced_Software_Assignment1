package com.paylink.notifications.api;

import com.paylink.notifications.application.NotificationAdminService;
import com.paylink.notifications.application.NotificationView;
import com.paylink.notifications.application.ProviderState;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.payments.api.CurrentUserProvider;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Notification endpoints for admins and support (NotificationSecurityConfig). */
@RestController
public class NotificationController {

    private final NotificationAdminService adminService;
    private final CurrentUserProvider currentUserProvider;

    public NotificationController(NotificationAdminService adminService, CurrentUserProvider currentUserProvider) {
        this.adminService = adminService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/api/admin/notification-providers")
    public List<ProviderState> providers() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @PutMapping("/api/admin/notification-providers/{channel}")
    public ProviderState switchProvider(@PathVariable NotificationChannel channel,
                                        @RequestBody ProviderSwitchRequest request,
                                        Authentication authentication) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @GetMapping("/api/support/notifications/{paymentId}")
    public List<NotificationView> notificationsOfPayment(@PathVariable Long paymentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> notFound(IllegalArgumentException e) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
