package com.rommies.middleware;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ApiErrorResponse;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;
import com.rommies.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FirebaseAuthFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private final FirebaseIdentityProvider identityProvider;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String idToken = authHeader.substring(7);
        FirebaseToken decodedToken;
        try {
            decodedToken = identityProvider.verifyIdToken(idToken, false);
        } catch (FirebaseAuthException | IllegalArgumentException exception) {
            writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Authentication failed.");
            return;
        }

        Optional<User> userOptional = userRepository.findByFirebaseUid(decodedToken.getUid());
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (user.getAccountStatus() != AccountStatus.ACTIVE) {
                writeError(response, HttpStatus.FORBIDDEN, "ACCOUNT_BANNED", "Account is unavailable.");
                return;
            }
            if (!tokenVersionMatches(decodedToken, user.getTokenVersion())) {
                writeError(response, HttpStatus.UNAUTHORIZED, "TOKEN_VERSION_MISMATCH", "Authentication failed.");
                return;
            }
        }

        try {
            identityProvider.verifyIdToken(idToken, true);
        } catch (FirebaseAuthException exception) {
            if (userRepository.findByFirebaseUid(decodedToken.getUid())
                    .map(user -> user.getAccountStatus() != AccountStatus.ACTIVE)
                    .orElse(false)) {
                writeError(response, HttpStatus.FORBIDDEN, "ACCOUNT_BANNED", "Account is unavailable.");
            } else {
                writeError(response, HttpStatus.UNAUTHORIZED, "INVALID_TOKEN", "Authentication failed.");
            }
            return;
        }

        List<GrantedAuthority> authorities = userOptional
                .map(user -> authoritiesFor(user.getRole()))
                .orElseGet(List::of);
        AuthenticationDto principal = new AuthenticationDto(decodedToken.getEmail(), decodedToken.getUid());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private boolean tokenVersionMatches(FirebaseToken token, Integer storedTokenVersion) {
        if (storedTokenVersion == null) {
            return false;
        }
        Object claim = token.getClaims().get("token_version");
        if (claim == null) {
            return storedTokenVersion == 0;
        }
        if (!(claim instanceof Number number)) {
            return false;
        }
        long claimVersion = number.longValue();
        return claimVersion >= 0
                && claimVersion <= Integer.MAX_VALUE
                && number.doubleValue() == claimVersion
                && claimVersion == storedTokenVersion;
    }

    private List<GrantedAuthority> authoritiesFor(Role role) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(role.name()));
        if (role == Role.ADMIN) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        return authorities;
    }

    private void writeError(
            HttpServletResponse response,
            HttpStatus status,
            String code,
            String message
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), new ApiErrorResponse(code, message));
    }
}
