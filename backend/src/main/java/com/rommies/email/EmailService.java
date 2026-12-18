package com.rommies.email;

import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final int MAX_RETRIES = 3;

    private final JavaMailSender mailSender;
    private final String senderEmail;
    private final String senderName;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String senderEmail,
            @Value("${app.mail.sender-name:Rommies}") String senderName) {
        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
    }

    public void send(String to, EmailContent content, EmailType type) {
        if (!EmailFormats.hasText(senderEmail)) {
            log.warn("Mail sender username is not configured; skipping {} email.", type);
            return;
        }
        if (!isValidAddress(to)) {
            log.warn("Skipping {} email: invalid recipient '{}'", type, to);
            return;
        }

        String recipient = to.trim();
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                mailSender.send(buildMessage(recipient, content));
                log.info("Sent {} email to {}", type, recipient);
                return;
            } catch (MailSendException ex) {
                if (hasInvalidAddress(ex)) {
                    log.warn("Dropping {} email for rejected address {}", type, recipient);
                    return;
                }
                log.warn("Attempt {}/{} failed for {} email: {}", attempt, MAX_RETRIES, type, ex.getMessage());
            } catch (Exception ex) {
                log.warn("Attempt {}/{} failed for {} email: {}", attempt, MAX_RETRIES, type, ex.getMessage());
            }
            if (attempt < MAX_RETRIES) {
                sleepBackoff(attempt);
            }
        }
        log.error("Failed to deliver {} email to {} after {} attempts", type, recipient, MAX_RETRIES);
    }

    private MimeMessage buildMessage(String to, EmailContent content)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, StandardCharsets.UTF_8.name());
        helper.setFrom(senderEmail, senderName);
        helper.setTo(to);
        helper.setSubject(content.subject());
        helper.setText(content.html(), true);
        return mimeMessage;
    }

    private boolean isValidAddress(String address) {
        if (!EmailFormats.hasText(address)) {
            return false;
        }
        try {
            new InternetAddress(address.trim()).validate();
            return true;
        } catch (AddressException e) {
            return false;
        }
    }

    private boolean hasInvalidAddress(MailSendException ex) {
        for (Exception nested : ex.getMessageExceptions()) {
            if (nested instanceof SendFailedException sfe
                    && sfe.getInvalidAddresses() != null
                    && sfe.getInvalidAddresses().length > 0) {
                return true;
            }
        }
        return false;
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(1000L * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
