package com.rommies.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class BookingNotificationService {

    private static final Logger log = LoggerFactory.getLogger(BookingNotificationService.class);

    private final BookingDecisionEmailTemplate decisionTemplate;
    private final BookingRequestEmailTemplate requestTemplate;
    private final EmailService emailService;

    public BookingNotificationService(
            BookingDecisionEmailTemplate decisionTemplate,
            BookingRequestEmailTemplate requestTemplate,
            EmailService emailService) {
        this.decisionTemplate = decisionTemplate;
        this.requestTemplate = requestTemplate;
        this.emailService = emailService;
    }

    @Async
    public void sendBookingDecisionEmail(BookingDecisionEvent event) {
        if (event == null || !EmailFormats.hasText(event.seekerEmail())) {
            log.warn("Skipping booking decision email: missing seeker email for request {}",
                    event == null ? null : event.requestId());
            return;
        }
        emailService.send(event.seekerEmail(), decisionTemplate.build(event), decisionTemplate.typeFor(event));
    }

    @Async
    public void sendBookingRequestEmail(BookingRequestEvent event) {
        if (event == null || !EmailFormats.hasText(event.listerEmail())) {
            log.warn("Skipping booking request email: missing lister email for request {}",
                    event == null ? null : event.requestId());
            return;
        }
        emailService.send(event.listerEmail(), requestTemplate.build(event), requestTemplate.typeFor(event));
    }
}
