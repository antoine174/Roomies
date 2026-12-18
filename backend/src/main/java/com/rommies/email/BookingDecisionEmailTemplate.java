package com.rommies.email;

import com.rommies.enums.BookingStatus;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class BookingDecisionEmailTemplate implements EmailTemplate<BookingDecisionEvent> {

    private final EmailTemplateRenderer renderer;

    public BookingDecisionEmailTemplate(EmailTemplateRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public EmailType type() {
        return EmailType.BOOKING_ACCEPTED;
    }

    public EmailType typeFor(BookingDecisionEvent event) {
        return event.status() == BookingStatus.ACCEPTED
                ? EmailType.BOOKING_ACCEPTED
                : EmailType.BOOKING_REJECTED;
    }

    @Override
    public EmailContent build(BookingDecisionEvent event) {
        boolean approved = event.status() == BookingStatus.ACCEPTED;
        String accent = approved ? "#15803d" : "#b91c1c";
        String badgeBg = approved ? "#dcfce7" : "#fee2e2";
        String badge = approved ? "Approved" : "Declined";
        String title = EmailFormats.orDefault(event.listingTitle(), "Listing #" + event.listId());
        String seekerName = EmailFormats.orDefault(event.seekerUsername(), "there");
        String listerName = EmailFormats.orDefault(event.listerUsername(), "the lister");
        String endDate = event.endDate() != null ? event.endDate().format(EmailFormats.DATE_FMT) : "—";

        SafeHtml note = renderer.renderFragment("fragments/notes-box.html", Map.of(
                "noteAccent", accent,
                "noteText", approved
                        ? "Your requested spot(s) are now reserved. Open Rommies to review your booking details."
                        : "Your request was not approved this time. You can browse other available listings on Rommies."
        ));

        SafeHtml card = renderer.renderFragment("fragments/item-card.html", Map.of(
                "title", title,
                "label1", "Decision", "value1", badge,
                "label2", "Guests / Spots", "value2", String.valueOf(event.peopleCount()),
                "label3", "End Date", "value3", endDate,
                "label4", "Renewable", "value4", event.renewable() ? "Yes" : "No",
                "extra", note
        ));

        String ctaUrl = renderer.validateHttpUrl(renderer.getAppUrl() + "/bookings");
        String subject = (approved ? "Booking Approved: " : "Booking Declined: ") + title;
        String html = renderer.render("layout.html", Map.of(
                "accentColor", accent,
                "badgeBg", badgeBg,
                "badgeColor", accent,
                "badge", badge,
                "heading", approved ? "Your booking request was approved!" : "Your booking request was declined",
                "intro", "Hi " + seekerName + ", " + listerName + " has "
                        + (approved ? "approved" : "declined") + " your booking request (#" + event.requestId() + ").",
                "content", card,
                "ctaUrl", ctaUrl,
                "ctaLabel", approved ? "View My Bookings" : "Browse Listings",
                "footerNote", "Booking Notification"
        ));
        return new EmailContent(subject, html);
    }
}
