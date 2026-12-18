package com.rommies.middleware;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

public interface FirebaseIdentityProvider {
    FirebaseToken verifyIdToken(String token, boolean checkRevoked) throws FirebaseAuthException;

    void revokeRefreshTokens(String uid) throws FirebaseAuthException;
}
