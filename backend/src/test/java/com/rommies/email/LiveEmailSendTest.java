package com.rommies.email;

import com.rommies.enums.BookingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Manual live SMTP verification test.
 * Run with: ./mvnw test -Dtest=LiveEmailSendTest -DsendLiveMail=true
 */
@SpringBootTest
@EnabledIfSystemProperty(named = "sendLiveMail", matches = "true")
class LiveEmailSendTest {

    private static final String TEST_RECIPIENT = System.getProperty("testRecipient", "sobhyantoine@gmail.com");

    @Autowired
    private EmailService emailService;

    @Autowired
    private BookingRequestEmailTemplate requestTemplate;

    @Autowired
    private BookingDecisionEmailTemplate decisionTemplate;

    @Test
    void sendsAllBookingNotificationTemplatesToRealInbox() {
        BookingRequestEvent newRequest = new BookingRequestEvent(
                101L, 1L, "Shared room near Engineering Faculty",
                TEST_RECIPIENT, "sobhyantoine", "student_seeker",
                2, LocalDate.of(2027, 6, 1), true, false
        );

        BookingDecisionEvent accepted = new BookingDecisionEvent(
                101L, 1L, "Shared room near Engineering Faculty",
                TEST_RECIPIENT, "sobhyantoine", "philopater_lister",
                2, LocalDate.of(2027, 6, 1), true, BookingStatus.ACCEPTED
        );

        BookingDecisionEvent rejected = new BookingDecisionEvent(
                102L, 2L, "Private room in Smouha",
                TEST_RECIPIENT, "sobhyantoine", "philopater_lister",
                1, LocalDate.of(2027, 7, 15), false, BookingStatus.REJECTED
        );

        EmailContent reqContent = requestTemplate.build(newRequest);
        EmailContent accContent = decisionTemplate.build(accepted);
        EmailContent rejContent = decisionTemplate.build(rejected);

        assertThat(reqContent.html()).contains("New Request");
        assertThat(accContent.html()).contains("Approved");
        assertThat(rejContent.html()).contains("Declined");

        emailService.send(TEST_RECIPIENT, reqContent, requestTemplate.typeFor(newRequest));
        emailService.send(TEST_RECIPIENT, accContent, decisionTemplate.typeFor(accepted));
        emailService.send(TEST_RECIPIENT, rejContent, decisionTemplate.typeFor(rejected));
    }
}
