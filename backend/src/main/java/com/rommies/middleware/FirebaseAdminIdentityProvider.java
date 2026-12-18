package com.rommies.middleware;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.stereotype.Component;

@Component
public class FirebaseAdminIdentityProvider implements FirebaseIdentityProvider {

    @Override
    public FirebaseToken verifyIdToken(String token, boolean checkRevoked) throws FirebaseAuthException {
        return FirebaseAuth.getInstance().verifyIdToken(token, checkRevoked);
    }

    @Override
    public void revokeRefreshTokens(String uid) throws FirebaseAuthException {
        FirebaseAuth.getInstance().revokeRefreshTokens(uid);
    }
}
