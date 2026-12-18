package com.rommies.service;

import com.google.firebase.auth.FirebaseAuthException;
import com.rommies.middleware.FirebaseIdentityProvider;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class FirebaseTokenRevocationListenerTest {

    @Test
    void retriesFirebaseRefreshTokenRevocationAfterFailure() throws Exception {
        FirebaseIdentityProvider identityProvider = mock(FirebaseIdentityProvider.class);
        FirebaseAuthException firstFailure = mock(FirebaseAuthException.class);
        doThrow(firstFailure).doNothing().when(identityProvider).revokeRefreshTokens("banned-uid");
        FirebaseTokenRevocationListener listener = new FirebaseTokenRevocationListener(identityProvider);

        listener.revokeTokensAfterBan(new AccountBannedEvent("banned-uid"));

        verify(identityProvider, times(2)).revokeRefreshTokens("banned-uid");
    }

    @Test
    void doesNotRetryAfterSuccessfulRevocation() throws Exception {
        FirebaseIdentityProvider identityProvider = mock(FirebaseIdentityProvider.class);
        doNothing().when(identityProvider).revokeRefreshTokens("banned-uid");
        FirebaseTokenRevocationListener listener = new FirebaseTokenRevocationListener(identityProvider);

        listener.revokeTokensAfterBan(new AccountBannedEvent("banned-uid"));

        verify(identityProvider, times(1)).revokeRefreshTokens("banned-uid");
    }
}
