package com.paylink.notifications.application;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationRetryJobTest {

    @Test
    void runRetriesTheWaitingMessages() {
        NotificationService service = mock(NotificationService.class);

        new NotificationRetryJob(service).run();

        verify(service).retryPending();
    }
}
