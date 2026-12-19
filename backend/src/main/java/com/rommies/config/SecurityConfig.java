package com.rommies.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.rommies.middleware.FirebaseAuthFilter;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableAsync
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
          .exceptionHandling(ex ->
            ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
          )
              .authorizeHttpRequests(auth -> auth
                    .requestMatchers(HttpMethod.POST, "/api/reports").authenticated()
                    .requestMatchers("/api/public/**", "/error", "/habits/**", "/users/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/listings/*/comments", "/api/listings/*/ratings").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/listings/*/ratings/me").authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/listings/*/comments").authenticated()
                    .requestMatchers(HttpMethod.PUT, "/api/listings/*/ratings").authenticated()
                    .requestMatchers(HttpMethod.GET, "/listings/mine", "/api/listings/mine").authenticated()   // <- new
                    .requestMatchers(HttpMethod.GET, "/listings/**", "/api/listings/**").permitAll()
                    .requestMatchers("/admin/**").hasAuthority("ADMIN")
                    .requestMatchers("/listings/**", "/api/listings/**").hasAuthority("LISTER")
                    .requestMatchers("/verification/**").hasAuthority("LISTER")
                    .anyRequest().authenticated()
                )
          .addFilterBefore(firebaseAuthFilter, UsernamePasswordAuthenticationFilter.class);
      return http.build();
    }
}