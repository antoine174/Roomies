package com.rommies.middleware;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.rommies.dto.AuthenticationDto;
import com.rommies.enums.Role;
import com.rommies.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FirebaseAuthFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private static final List<String> SENSITIVE_PATH_PREFIXES = List.of(
        "/admin",
        "/users/delete"
    );

    private boolean isSensitiveEndpoint(HttpServletRequest request) {
        String path = request.getRequestURI();
        return SENSITIVE_PATH_PREFIXES.stream().anyMatch(path::startsWith);
    }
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

        try {
            boolean checkRevoked = isSensitiveEndpoint(request);
            FirebaseToken decodedToken = FirebaseAuth.getInstance().verifyIdToken(idToken, checkRevoked);
            AuthenticationDto principal = new AuthenticationDto(
                decodedToken.getEmail(),
                decodedToken.getUid()
            );
            String uid = decodedToken.getUid();
            List<GrantedAuthority> authorities = userRepository.findByFirebaseUid(uid)
                .<List<GrantedAuthority>>map(user -> {
                    List<GrantedAuthority> userAuthorities = new ArrayList<>();
                    userAuthorities.add(new SimpleGrantedAuthority(user.getRole().name()));
                    if (user.getRole() == Role.ADMIN) {
                        userAuthorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
                    }
                    return userAuthorities;
                })
                .orElse(List.of());

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);

        } catch (Exception e) { 
    e.printStackTrace();
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    response.getWriter().write("Firebase error: " + e.getMessage());
    return;
}
        filterChain.doFilter(request, response);
    }
}