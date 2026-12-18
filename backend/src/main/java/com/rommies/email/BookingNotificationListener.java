package com.rommies.email;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BookingNotificationListener {

    private final BookingNotificationService notificationService;

    public BookingNotificationListener(BookingNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBookingDecision(BookingDecisionEvent event) {
        notificationService.sendBookingDecisionEmail(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBookingRequest(BookingRequestEvent event) {
        notificationService.sendBookingRequestEmail(event);
    }
}
