package com.rommies.email;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class BookingRequestEmailTemplate implements EmailTemplate<BookingRequestEvent> {

    private final EmailTemplateRenderer renderer;

    public BookingRequestEmailTemplate(EmailTemplateRenderer renderer) {
        this.renderer = renderer;
    }

    @Override
    public EmailType type() {
        return EmailType.BOOKING_REQUESTED;
    }

    public EmailType typeFor(BookingRequestEvent event) {
        return event.updated() ? EmailType.BOOKING_UPDATED : EmailType.BOOKING_REQUESTED;
    }

    @Override
    public EmailContent build(BookingRequestEvent event) {
        boolean updated = event.updated();
        String accent = updated ? "#b45309" : "#1d4ed8";
        String badgeBg = updated ? "#fef3c7" : "#dbeafe";
        String badge = updated ? "Request Updated" : "New Request";
        String title = EmailFormats.orDefault(event.listingTitle(), "Listing #" + event.listId());
        String listerName = EmailFormats.orDefault(event.listerUsername(), "there");
        String seekerName = EmailFormats.orDefault(event.seekerUsername(), "A seeker");
        String endDate = event.endDate() != null ? event.endDate().format(EmailFormats.DATE_FMT) : "—";

        SafeHtml note = renderer.renderFragment("fragments/notes-box.html", Map.of(
                "noteAccent", accent,
                "noteText", updated
                        ? seekerName + " updated their pending booking request. Open your dashboard to review the new details."
                        : "This request is currently Pending. Open your dashboard to accept or decline it."
        ));

        SafeHtml card = renderer.renderFragment("fragments/item-card.html", Map.of(
                "title", title,
                "label1", "Requested By", "value1", seekerName,
                "label2", "Guests / Spots", "value2", String.valueOf(event.peopleCount()),
                "label3", "End Date", "value3", endDate,
                "label4", "Renewable", "value4", event.renewable() ? "Yes" : "No",
                "extra", note
        ));

        String ctaUrl = renderer.validateHttpUrl(renderer.getAppUrl() + "/bookings");
        String subject = (updated ? "Booking Request Updated: " : "New Booking Request: ") + title;
        String html = renderer.render("layout.html", Map.of(
                "accentColor", accent,
                "badgeBg", badgeBg,
                "badgeColor", accent,
                "badge", badge,
                "heading", updated ? "A booking request was updated" : "You have a new booking request",
                "intro", "Hi " + listerName + ", " + seekerName
                        + (updated ? " updated their booking request" : " submitted a new booking request")
                        + " (#" + event.requestId() + ") on your listing.",
                "content", card,
                "ctaUrl", ctaUrl,
                "ctaLabel", "Review Request",
                "footerNote", "Lister Notification"
        ));
        return new EmailContent(subject, html);
    }
}
