package com.rommies.email;

import com.rommies.enums.BookingStatus;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingEmailNotificationTest {

    private EmailTemplateRenderer renderer;
    private BookingDecisionEmailTemplate decisionTemplate;
    private BookingRequestEmailTemplate requestTemplate;

    @BeforeEach
    void setUp() {
        renderer = new EmailTemplateRenderer("http://localhost:5173");
        decisionTemplate = new BookingDecisionEmailTemplate(renderer);
        requestTemplate = new BookingRequestEmailTemplate(renderer);
    }

    @Test
    void decisionTemplate_rendersApprovedEmailAndEscapesUserInput() {
        BookingDecisionEvent event = new BookingDecisionEvent(
                42L, 10L, "Room <Smouha> & More", "seeker@rommies.com",
                "alice", "bob", 2, LocalDate.of(2027, 5, 1), true, BookingStatus.ACCEPTED);

        EmailContent content = decisionTemplate.build(event);

        assertThat(content.subject()).isEqualTo("Booking Approved: Room <Smouha> & More");
        assertThat(content.html()).contains("Approved");
        assertThat(content.html()).contains("Room &lt;Smouha&gt; &amp; More");
        assertThat(content.html()).contains("May 1, 2027");
        assertThat(content.html()).contains("http://localhost:5173/bookings");
        assertThat(decisionTemplate.typeFor(event)).isEqualTo(EmailType.BOOKING_ACCEPTED);
    }

    @Test
    void decisionTemplate_rendersDeclinedEmail() {
        BookingDecisionEvent event = new BookingDecisionEvent(
                43L, 10L, "Private Room", "seeker@rommies.com",
                "alice", "bob", 1, LocalDate.of(2027, 6, 15), false, BookingStatus.REJECTED);

        EmailContent content = decisionTemplate.build(event);

        assertThat(content.subject()).isEqualTo("Booking Declined: Private Room");
        assertThat(content.html()).contains("Declined");
        assertThat(content.html()).contains("Your booking request was declined");
        assertThat(decisionTemplate.typeFor(event)).isEqualTo(EmailType.BOOKING_REJECTED);
    }

    @Test
    void requestTemplate_rendersNewAndUpdatedRequestEmailsForLister() {
        BookingRequestEvent created = new BookingRequestEvent(
                50L, 10L, "Shared Room", "lister@rommies.com",
                "bob", "alice", 2, LocalDate.of(2027, 8, 1), true, false);
        BookingRequestEvent updated = new BookingRequestEvent(
                50L, 10L, "Shared Room", "lister@rommies.com",
                "bob", "alice", 3, LocalDate.of(2027, 9, 1), false, true);

        EmailContent createdEmail = requestTemplate.build(created);
        assertThat(createdEmail.subject()).isEqualTo("New Booking Request: Shared Room");
        assertThat(createdEmail.html()).contains("New Request", "alice", "Aug 1, 2027");
        assertThat(requestTemplate.typeFor(created)).isEqualTo(EmailType.BOOKING_REQUESTED);

        EmailContent updatedEmail = requestTemplate.build(updated);
        assertThat(updatedEmail.subject()).isEqualTo("Booking Request Updated: Shared Room");
        assertThat(updatedEmail.html()).contains("Request Updated", "Sep 1, 2027");
        assertThat(requestTemplate.typeFor(updated)).isEqualTo(EmailType.BOOKING_UPDATED);
    }

    @Test
    void renderer_throwsOnMissingPlaceholderAndRejectsInvalidUrl() {
        assertThatThrownBy(() -> renderer.render("fragments/notes-box.html", Map.of("noteAccent", "#000")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("noteText");

        assertThatThrownBy(() -> renderer.validateHttpUrl("javascript:alert(1)"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void notificationListener_sendsBothDecisionAndRequestEmails() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        EmailService emailService = new EmailService(mailSender, "sender@gmail.com", "Rommies");
        BookingNotificationService notificationService =
                new BookingNotificationService(decisionTemplate, requestTemplate, emailService);
        BookingNotificationListener listener = new BookingNotificationListener(notificationService);

        listener.onBookingDecision(new BookingDecisionEvent(
                42L, 10L, "Room in Smouha", "seeker@rommies.com",
                "alice", "bob", 1, LocalDate.of(2027, 5, 1), true, BookingStatus.ACCEPTED));
        listener.onBookingRequest(new BookingRequestEvent(
                50L, 10L, "Room in Smouha", "lister@rommies.com",
                "bob", "alice", 2, LocalDate.of(2027, 5, 1), true, false));

        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    void emailService_skipsInvalidRecipients() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailService emailService = new EmailService(mailSender, "sender@gmail.com", "Rommies");

        emailService.send("not-an-email", new EmailContent("Hi", "<p>Hi</p>"), EmailType.BOOKING_REQUESTED);

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
