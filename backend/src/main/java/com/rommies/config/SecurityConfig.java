package com.rommies.config;

import com.rommies.middleware.FirebaseAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor 
public class SecurityConfig {
    private final FirebaseAuthFilter firebaseAuthFilter;

    @Bean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("LISTER > SEEKER");
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
      http.cors(Customizer.withDefaults())
          .csrf(AbstractHttpConfigurer::disable)
          .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
          )
          .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/public/**", "/error", "/habits/**", "/listings/**", "/users/**", "/bookings/**").permitAll()
            .anyRequest().authenticated()
          )
              .authorizeHttpRequests(auth -> auth
                  .requestMatchers("/api/public/**", "/error", "/habits/**", "/users/**").permitAll()
                  .requestMatchers(HttpMethod.GET, "/listings/**").permitAll()
                  .requestMatchers("/admin/**").hasAuthority("ADMIN")
                  .requestMatchers("/listings/**").hasAuthority("LISTER")
                  .anyRequest().authenticated()
              )
          .addFilterBefore(firebaseAuthFilter, UsernamePasswordAuthenticationFilter.class);
      return http.build();
    }
}