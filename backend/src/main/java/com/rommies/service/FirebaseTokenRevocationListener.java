package com.rommies.service;

import com.google.firebase.auth.FirebaseAuthException;
import com.rommies.middleware.FirebaseIdentityProvider;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class FirebaseTokenRevocationListener {

    private static final Logger log = LoggerFactory.getLogger(FirebaseTokenRevocationListener.class);
    private static final int MAX_ATTEMPTS = 3;

    private final FirebaseIdentityProvider identityProvider;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void revokeTokensAfterBan(AccountBannedEvent event) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                identityProvider.revokeRefreshTokens(event.firebaseUid());
                return;
            } catch (FirebaseAuthException | IllegalStateException exception) {
                if (attempt == MAX_ATTEMPTS) {
                    log.error("Firebase refresh-token revocation failed after {} attempts", MAX_ATTEMPTS, exception);
                    return;
                }
                log.warn("Firebase refresh-token revocation attempt {} failed; retrying", attempt, exception);
                try {
                    Thread.sleep(100L * attempt);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    log.error("Interrupted while retrying Firebase token revocation", interruptedException);
                    return;
                }
            }
        }
    }
}
